package net.prototux.aare.cert

import android.content.Context
import android.content.pm.PackageManager
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.util.zip.ZipInputStream
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure Kotlin port of AARE's `extract_key.py`: extracts the embedded CarService certificate chain
 * and RSA-2048 private key directly on-device from an installed Android Auto package
 * (`com.google.android.projection.gearhead`) or an external `.apk` / `.apkm` / `.apks` / `.xapk` bundle.
 */
object GearheadKeyExtractor {

    const val GEARHEAD_PACKAGE = "com.google.android.projection.gearhead"

    private val PEM_BEGIN = "-----BEGIN CERTIFICATE-----".toByteArray(Charsets.US_ASCII)
    private val PEM_END = "-----END CERTIFICATE-----".toByteArray(Charsets.US_ASCII)

    private val GAL_CA_PEM_FALLBACK = (
        "-----BEGIN CERTIFICATE-----\n" +
            "MIIDiTCCAnGgAwIBAgIJAMFO56WkVE1CMA0GCSqGSIb3DQEBBQUAMFsxCzAJBgNV\n" +
            "BAYTAlVTMRMwEQYDVQQIDApDYWxpZm9ybmlhMRYwFAYDVQQHDA1Nb3VudGFpbiBW\n" +
            "aWV3MR8wHQYDVQQKDBZHb29nbGUgQXV0b21vdGl2ZSBMaW5rMB4XDTE0MDYwNjE4\n" +
            "MjgxOVoXDTQ0MDYwNTE4MjgxOVowWzELMAkGA1UEBhMCVVMxEzARBgNVBAgMCkNh\n" +
            "bGlmb3JuaWExFjAUBgNVBAcMDU1vdW50YWluIFZpZXcxHzAdBgNVBAoMFkdvb2ds\n" +
            "ZSBBdXRvbW90aXZlIExpbmswggEiMA0GCSqGSIb3DQEBAQUAA4IBDwAwggEKAoIB\n" +
            "AQDUH+iIbwwVb74NdI5eBv/ACFmh4ml/NOW7gUVWdYX50n8uQQsHHLCNIhk5VV2H\n" +
            "hanvAZ/XXHPuVAPadE2HpnNqePKF/RDo4eJo/+rOief8gBYq/Z+OQTZeLdNm+GoI\n" +
            "HBrEjU4Ms8IdLuFW0jF8LlIRgekjLHpc7duUl3QpwBlmAWQK40T/SZjprlmhyqfJ\n" +
            "g1rxFdnGbrSibmCsTmb3m6WZyZUyrcwmd7t6q3pHbMABO+o02asPG/YPj/SJo4+i\n" +
            "fb5/Nk56f3hH9pBiPKQXJnVUdVLKMXSRgydDBsGSBol4C0JL77MNDrMR5jdafJ4j\n" +
            "mWmsa2+mnzoAv9AxEL9T0LiNAgMBAAGjUDBOMB0GA1UdDgQWBBS5dqvv8DPQiwrM\n" +
            "fgn8xKR91k7wgjAfBgNVHSMEGDAWgBS5dqvv8DPQiwrMfgn8xKR91k7wgjAMBgNV\n" +
            "HRMEBTADAQH/MA0GCSqGSIb3DQEBBQUAA4IBAQDKcnBsrbB0Jbz2VGJKP2lwYB6P\n" +
            "dCTCCpQu7dVp61UQOX+zWfd2hnNMnLs/r1xPO+eyN0vmw7sD05phaIhbXVauKWZi\n" +
            "9WqWHTaR+9s6CTyBOc1Mye0DMj+4vHt+WLmf0lYjkYUVYvR1EImX8ktXzkVmOqn+\n" +
            "e30siqlZ8pQpsOgegIKfJ+pNQM8c3eXVv3KFMUgjZW33SziZL8IMsLvSO+1LtH37\n" +
            "KqbTEMP6XUwVuZopgGvaHU74eT/WSRGlL7vX4OL5/UXXP4qsGH2Zp7uQlErv4H9j\n" +
            "kMs37UL1vGb4M8RM7Eyu9/RulepSmqZUF+3i+3eby8iGq/3OWk9wgJf7AXnx\n" +
            "-----END CERTIFICATE-----\n"
        ).toByteArray(Charsets.UTF_8)

    data class ExtractedIdentity(
        val sourceVersion: String,
        val certChainPem: String,
        val privateKeyPem: String,
        val notAfterMillis: Long
    )

    /**
     * Extracts the CarService certificate chain + private key from the installed Google Android Auto
     * package (`com.google.android.projection.gearhead`), even when the package is disabled for the user.
     */
    fun extractFromInstalledGearhead(context: Context): ExtractedIdentity {
        val pm = context.packageManager
        val pkgInfo = try {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(
                GEARHEAD_PACKAGE,
                PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES
            )
        } catch (e: Exception) {
            throw IllegalStateException("Google Android Auto ($GEARHEAD_PACKAGE) is not installed on this device", e)
        }

        val appInfo = pkgInfo.applicationInfo
            ?: throw IllegalStateException("Cannot read ApplicationInfo for $GEARHEAD_PACKAGE")

        val apkFiles = buildList {
            appInfo.sourceDir?.let { add(File(it)) }
            appInfo.splitSourceDirs?.forEach { add(File(it)) }
        }.filter { it.isFile && it.canRead() }

        if (apkFiles.isEmpty()) {
            throw IllegalStateException("No readable APK files found for $GEARHEAD_PACKAGE")
        }

        val versionLabel = pkgInfo.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: "installed"
        return extractFromFiles(apkFiles, versionLabel)
    }

    /**
     * Extracts the CarService certificate chain + private key from an external APK or bundle file
     * (`.apk`, `.apkm`, `.apks`, `.xapk`, `.zip`, or `classes.dex`).
     */
    fun extractFromExternalFile(file: File, labelHint: String? = null): ExtractedIdentity {
        require(file.isFile && file.canRead()) { "Cannot read input file: ${file.name}" }
        val versionLabel = labelHint?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension.take(32)
        return extractFromFiles(listOf(file), versionLabel)
    }

    private data class DexCert(
        val dexLabel: String,
        val pemBytes: ByteArray,
        val cert: X509Certificate,
        val subjectText: String,
        val isGalCa: Boolean
    )

    private data class BytePayload(
        val offset: Int,
        val size: Int,
        val data: ByteArray
    )

    private data class CandidatePair(
        val dexLabel: String,
        val salt: ByteArray,
        val enc: ByteArray
    )

    private fun extractFromFiles(files: List<File>, versionLabel: String): ExtractedIdentity {
        val dexBlobs = ArrayList<Pair<String, ByteArray>>()
        for (f in files) {
            loadDexBlobsFromFile(f, maxDepth = 3, out = dexBlobs)
        }
        require(dexBlobs.isNotEmpty()) { "No classes*.dex found in input package" }

        val foundCerts = ArrayList<DexCert>()
        val seenPem = HashSet<String>()
        val cf = CertificateFactory.getInstance("X.509")

        for ((label, dex) in dexBlobs) {
            for (pem in findCertStrings(dex)) {
                val pemStr = String(pem, Charsets.US_ASCII)
                if (!seenPem.add(pemStr)) continue
                val cert = parsePemCert(cf, pem) ?: continue
                val subj = cert.subjectX500Principal.name
                val isGal = subj.contains("Google Automotive Link", ignoreCase = true) &&
                    !subj.contains("CarService", ignoreCase = true)
                foundCerts.add(DexCert(label, pem, cert, subj, isGal))
            }
        }

        val galCerts = foundCerts.filter { it.isGalCa }
        val carCerts = foundCerts.filter { !it.isGalCa }
        require(carCerts.isNotEmpty()) {
            "No CarService certificate found in DEX strings — is this a valid Android Auto APK?"
        }

        val galPemBytes = galCerts.firstOrNull()?.pemBytes ?: GAL_CA_PEM_FALLBACK
        val galX509 = galCerts.firstOrNull()?.cert ?: parsePemCert(cf, galPemBytes)

        val adjacentPairs = ArrayList<CandidatePair>()
        val allSalts = ArrayList<ByteArray>()
        val allCiphers = ArrayList<ByteArray>()

        for ((label, dex) in dexBlobs) {
            val arrays = findByteArrays(dex)
            val byOffset = HashMap<Int, BytePayload>(arrays.size * 2)
            for (a in arrays) {
                byOffset[a.offset] = a
                if (a.size == 256) allSalts.add(a.data)
                if (a.size >= 512 && a.size % 16 == 0) allCiphers.add(a.data)
            }
            for (a in arrays) {
                for (delta in intArrayOf(8 + a.size, 8 + a.size + 2)) {
                    val nxt = byOffset[a.offset + delta]
                    if (nxt != null && nxt.size >= 512 && nxt.size % 16 == 0) {
                        adjacentPairs.add(CandidatePair(label, a.data, nxt.data))
                    }
                }
            }
        }

        // 1. Fast path: adjacent array-payload pairs in <clinit>
        for (pair in adjacentPairs) {
            for (car in carCerts) {
                val derKey = tryExtractKeyDer(pair.salt, pair.enc, car.pemBytes, galPemBytes, car.cert)
                if (derKey != null) {
                    return buildExtractedIdentity(versionLabel, car.cert, galX509, derKey)
                }
            }
        }

        // 2. Fallback: cross-product of 256B salts x block-aligned ciphertexts
        for (salt in allSalts) {
            for (enc in allCiphers) {
                for (car in carCerts) {
                    val derKey = tryExtractKeyDer(salt, enc, car.pemBytes, galPemBytes, car.cert)
                    if (derKey != null) {
                        return buildExtractedIdentity(versionLabel, car.cert, galX509, derKey)
                    }
                }
            }
        }

        throw IllegalStateException("Failed to derive matching CarService RSA private key from DEX payloads")
    }

    private fun buildExtractedIdentity(
        versionLabel: String,
        leafCert: X509Certificate,
        galCaCert: X509Certificate?,
        privateKeyDer: ByteArray
    ): ExtractedIdentity {
        val chainCerts = if (galCaCert != null) listOf(leafCert, galCaCert) else listOf(leafCert)
        val chainPem = chainCerts.joinToString("") { CertificateStore.pem("CERTIFICATE", it.encoded) }
        val keyPem = CertificateStore.pem("PRIVATE KEY", privateKeyDer)
        return ExtractedIdentity(
            sourceVersion = versionLabel,
            certChainPem = chainPem,
            privateKeyPem = keyPem,
            notAfterMillis = leafCert.notAfter.time
        )
    }

    private fun tryExtractKeyDer(
        salt: ByteArray,
        enc: ByteArray,
        certA: ByteArray,
        certB: ByteArray,
        expectedLeaf: X509Certificate
    ): ByteArray? {
        if (salt.isEmpty() || enc.size < 64 || enc.size % 16 != 0) return null
        val orders = arrayOf(certA to certB, certB to certA)
        for ((first, second) in orders) {
            val (aesKey, iv) = deriveKeyMaterial(salt, first, second)
            val plain = decryptAesCbcPkcs7(aesKey, iv, enc) ?: continue
            if (plain.size < 55) continue
            val mid = plain.copyOfRange(28, plain.size - 26)
            val der = try {
                Base64.decode(mid, Base64.DEFAULT)
            } catch (_: Throwable) {
                null
            } ?: continue

            if (verifyMatchingRsaKey(der, expectedLeaf)) {
                return der
            }
        }
        return null
    }

    private fun verifyMatchingRsaKey(pkcs8Der: ByteArray, cert: X509Certificate): Boolean {
        return try {
            val privKey = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(pkcs8Der))
            val rsaPub = cert.publicKey as? RSAPublicKey
            if (privKey is RSAPrivateCrtKey && rsaPub != null) {
                val n = privKey.modulus
                val p = privKey.primeP
                val q = privKey.primeQ
                if (p.multiply(q) != n || n != rsaPub.modulus) return false
            }
            val probe = "AAMaKer-AARE".toByteArray(Charsets.UTF_8)
            val sig = Signature.getInstance("SHA256withRSA").apply {
                initSign(privKey)
                update(probe)
            }.sign()
            Signature.getInstance("SHA256withRSA").apply {
                initVerify(cert.publicKey)
                update(probe)
            }.verify(sig)
        } catch (_: Throwable) {
            false
        }
    }

    private fun decryptAesCbcPkcs7(key: ByteArray, iv: ByteArray, ciphertext: ByteArray): ByteArray? {
        return try {
            // Fast tail-block padding check first to avoid full decryption on wrong candidates
            val ecb = Cipher.getInstance("AES/ECB/NoPadding")
            val secretKey = SecretKeySpec(key, "AES")
            ecb.init(Cipher.DECRYPT_MODE, secretKey)
            val lastDec = ecb.doFinal(ciphertext, ciphertext.size - 16, 16)
            val pad = (lastDec[15].toInt() xor ciphertext[ciphertext.size - 17].toInt()) and 0xFF
            if (pad !in 1..16) return null

            val cbc = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cbc.init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv))
            cbc.doFinal(ciphertext)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Exact port of Gearhead's KDF (`uga.bl` / `ivq` / `jep`):
     * `buf = zeros(48); tweak(cert1); tweak(cert2); repeat(7) { tweakSelf(buf) }`
     */
    internal fun deriveKeyMaterial(salt: ByteArray, cert1: ByteArray, cert2: ByteArray): Pair<ByteArray, ByteArray> {
        val n = salt.size
        val tables = Array(48) { j ->
            val saltByte = salt[j % n].toInt() and 0xFF
            IntArray(256) { v ->
                ((((v ushr 7) or (v + v)) + 33) xor saltByte) and 0xFF
            }
        }
        val buf = IntArray(48)

        fun tweakExternal(src: ByteArray) {
            for (b in src) {
                val ub = b.toInt() and 0xFF
                for (j in 0 until 48) {
                    buf[j] = tables[j][buf[j]] xor ub
                }
            }
        }

        fun tweakSelf() {
            for (i in 0 until 48) {
                for (j in 0 until 48) {
                    // Must re-read buf[i] inside inner loop (when j == i it mutates in place!)
                    buf[j] = tables[j][buf[j]] xor (buf[i] and 0xFF)
                }
            }
        }

        tweakExternal(cert1)
        tweakExternal(cert2)
        repeat(7) { tweakSelf() }

        val key = ByteArray(32) { buf[it].toByte() }
        val iv = ByteArray(16) { buf[32 + it].toByte() }
        return key to iv
    }

    private fun parsePemCert(cf: CertificateFactory, pemBytes: ByteArray): X509Certificate? {
        return runCatching {
            cf.generateCertificate(ByteArrayInputStream(pemBytes)) as X509Certificate
        }.getOrNull()
    }

    private fun loadDexBlobsFromFile(file: File, maxDepth: Int, out: MutableList<Pair<String, ByteArray>>) {
        if (file.name.endsWith(".dex", ignoreCase = true)) {
            out.add(file.name to file.readBytes())
            return
        }
        runCatching {
            file.inputStream().buffered().use { fis ->
                loadDexBlobsFromZipStream(fis, file.name, maxDepth, out)
            }
        }
    }

    private fun loadDexBlobsFromZipStream(
        stream: java.io.InputStream,
        prefix: String,
        depth: Int,
        out: MutableList<Pair<String, ByteArray>>
    ) {
        val zipIn = ZipInputStream(stream)
        while (true) {
            val entry = runCatching { zipIn.nextEntry }.getOrNull() ?: break
            if (entry.isDirectory) continue
            val name = entry.name
            val baseName = name.substringAfterLast('/')
            if (isClassesDexName(baseName)) {
                val bytes = readCurrentZipEntry(zipIn)
                if (bytes.size > 64 && isDexMagic(bytes)) {
                    out.add("$prefix/$name" to bytes)
                }
            } else if (depth > 0 && isNestedContainerName(baseName)) {
                val nestedBytes = readCurrentZipEntry(zipIn)
                runCatching {
                    loadDexBlobsFromZipStream(
                        ByteArrayInputStream(nestedBytes),
                        "$prefix/$name",
                        depth - 1,
                        out
                    )
                }
            }
        }
    }

    private fun readCurrentZipEntry(zipIn: ZipInputStream): ByteArray {
        val bos = ByteArrayOutputStream(64 * 1024)
        val buf = ByteArray(16 * 1024)
        while (true) {
            val r = zipIn.read(buf)
            if (r <= 0) break
            bos.write(buf, 0, r)
        }
        return bos.toByteArray()
    }

    private fun isClassesDexName(baseName: String): Boolean {
        if (!baseName.startsWith("classes") || !baseName.endsWith(".dex")) return false
        val mid = baseName.substring("classes".length, baseName.length - ".dex".length)
        return mid.isEmpty() || mid.all { it.isDigit() }
    }

    private fun isNestedContainerName(baseName: String): Boolean {
        val lower = baseName.lowercase()
        return lower.endsWith(".apk") ||
            lower.endsWith(".apks") ||
            lower.endsWith(".apkm") ||
            lower.endsWith(".xapk") ||
            lower.endsWith(".zip") ||
            lower.endsWith(".jar")
    }

    private fun isDexMagic(data: ByteArray): Boolean {
        if (data.size < 4) return false
        return (data[0] == 'd'.code.toByte() && data[1] == 'e'.code.toByte() && data[2] == 'x'.code.toByte() && data[3] == '\n'.code.toByte()) ||
            (data[0] == 'c'.code.toByte() && data[1] == 'd'.code.toByte() && data[2] == 'e'.code.toByte() && data[3] == 'x'.code.toByte())
    }

    private fun findCertStrings(dex: ByteArray): List<ByteArray> {
        val results = ArrayList<ByteArray>()
        var idx = 0
        while (idx <= dex.size - PEM_BEGIN.size) {
            val start = indexOfBytes(dex, PEM_BEGIN, idx)
            if (start < 0) break
            val end = indexOfBytes(dex, PEM_END, start + PEM_BEGIN.size)
            if (end < 0) break
            var nul = end + PEM_END.size
            while (nul < dex.size && dex[nul].toInt() != 0) {
                nul++
            }
            if (nul < dex.size && nul - start < 8192) {
                results.add(dex.copyOfRange(start, nul))
            }
            idx = end + PEM_END.size
        }
        return results
    }

    private fun findByteArrays(dex: ByteArray, minSize: Int = 64, maxSize: Int = 1 shl 20): List<BytePayload> {
        val out = ArrayList<BytePayload>()
        val bb = ByteBuffer.wrap(dex).order(ByteOrder.LITTLE_ENDIAN)
        var off = 0
        val limit = dex.size - 8
        while (off <= limit) {
            // Dalvik array-payload: u16 ident = 0x0300 (00 03), u16 element_width = 1 (01 00), u32 size
            if (dex[off] == 0.toByte() &&
                dex[off + 1] == 3.toByte() &&
                dex[off + 2] == 1.toByte() &&
                dex[off + 3] == 0.toByte()
            ) {
                val size = bb.getInt(off + 4)
                if (size in minSize..maxSize && off + 8 + size <= dex.size) {
                    out.add(BytePayload(off, size, dex.copyOfRange(off + 8, off + 8 + size)))
                }
            }
            off += 2 // 2-byte aligned Dalvik code units
        }
        return out
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int): Int {
        val first = needle[0]
        val max = haystack.size - needle.size
        var i = fromIndex
        while (i <= max) {
            if (haystack[i] == first) {
                var match = true
                for (j in 1 until needle.size) {
                    if (haystack[i + j] != needle[j]) {
                        match = false
                        break
                    }
                }
                if (match) return i
            }
            i++
        }
        return -1
    }
}
