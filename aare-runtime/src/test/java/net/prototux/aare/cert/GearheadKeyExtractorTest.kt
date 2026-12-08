package net.prototux.aare.cert

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class GearheadKeyExtractorTest {

    @Test
    fun deriveKeyMaterial_isDeterministicAndProduces32ByteKeyAnd16ByteIv() {
        val salt = ByteArray(256) { (it * 13 + 7).toByte() }
        val cert1 = "-----BEGIN CERTIFICATE-----\nTEST_CERT_1\n-----END CERTIFICATE-----\n".toByteArray()
        val cert2 = "-----BEGIN CERTIFICATE-----\nTEST_CERT_2\n-----END CERTIFICATE-----\n".toByteArray()

        val (keyA, ivA) = GearheadKeyExtractor.deriveKeyMaterial(salt, cert1, cert2)
        val (keyB, ivB) = GearheadKeyExtractor.deriveKeyMaterial(salt, cert1, cert2)

        assertEquals(32, keyA.size)
        assertEquals(16, ivA.size)
        assertArrayEquals(keyA, keyB)
        assertArrayEquals(ivA, ivB)
    }
}
