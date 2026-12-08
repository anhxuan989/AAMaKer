package net.prototux.aare.host

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Immutable, pre-resolved snapshot of all installed Car OS & launchable phone apps.
 * Shared across Phone Settings (`AppsCard`, `SplitShortcutsSection`, `DefaultNavAppField`,
 * `MessageSettings`, `AssistantCard`) and `CarRuntime` so opening app lists or split-shortcut
 * pickers is instantaneous (0ms on warm cache, parallel + disk-cached on cold start).
 */
data class AppCatalogSnapshot(
    val carApps: List<CarAppInfo>,
    val projectedNavApps: List<PhoneApp>,
    val messagingApps: List<PhoneApp>,
    val mediaApps: List<PhoneApp>,
    val launchablePhoneApps: List<PhoneApp>,
    val unsupportedApps: List<UnsupportedCarApp>,
)

object AppListCache {
    private const val CACHE_DIR_NAME = "aare_app_list_cache_v1"
    private const val ICON_SIZE_PX = 128
    private val CALENDAR_DYNAMIC_PKGS = setOf(
        "com.google.android.calendar",
        "com.samsung.android.calendar",
    )

    private data class CacheKey(
        val generation: Int,
        val localeTag: String,
        val dayKey: Int,
    )

    private data class LabelEntry(
        val updateTime: Long,
        val label: String,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val receiverRegistered = AtomicBoolean(false)
    private val generation = AtomicInteger(0)
    private val lock = Any()

    @Volatile
    private var cachedKey: CacheKey? = null

    @Volatile
    private var cachedSnapshot: AppCatalogSnapshot? = null

    private var inFlightKey: CacheKey? = null
    private var inFlightDeferred: Deferred<AppCatalogSnapshot>? = null

    private val memoryLabels = ConcurrentHashMap<String, LabelEntry>()
    private var loadedLabelLocale: String? = null

    /**
     * Synchronously returns the cached [AppCatalogSnapshot] if it matches the current package
     * generation, locale, and calendar day — allowing Compose screens to render on frame 0
     * with zero loading spinner.
     */
    fun peek(context: Context): AppCatalogSnapshot? {
        val appCtx = context.applicationContext ?: context
        ensurePackageReceiver(appCtx)
        val key = currentKey(appCtx)
        return if (cachedKey == key) cachedSnapshot else null
    }

    /**
     * Pre-warms the app catalog in the background if not already cached.
     */
    fun warmUp(context: Context) {
        val appCtx = context.applicationContext ?: context
        if (peek(appCtx) != null) return
        scope.launch {
            runCatching { getOrLoad(appCtx) }
        }
    }

    /**
     * Marks the in-memory snapshot stale (e.g. after package install/remove/change or date change).
     */
    fun invalidate(context: Context? = null, warmUpAfter: Boolean = false) {
        generation.incrementAndGet()
        synchronized(lock) {
            cachedKey = null
            cachedSnapshot = null
            inFlightKey = null
            inFlightDeferred = null
        }
        if (warmUpAfter && context != null) {
            warmUp(context)
        }
    }

    /**
     * Returns the cached [AppCatalogSnapshot] immediately if fresh, or coalesces concurrent
     * callers onto a single parallelized + disk-assisted background scan.
     */
    suspend fun getOrLoad(context: Context, forceRefresh: Boolean = false): AppCatalogSnapshot {
        val appCtx = context.applicationContext ?: context
        ensurePackageReceiver(appCtx)
        if (forceRefresh) {
            generation.incrementAndGet()
        }
        val key = currentKey(appCtx)
        if (!forceRefresh && cachedKey == key) {
            cachedSnapshot?.let { return it }
        }

        val deferred: Deferred<AppCatalogSnapshot> = synchronized(lock) {
            if (!forceRefresh && cachedKey == key) {
                cachedSnapshot?.let { snap ->
                    return@synchronized kotlinx.coroutines.CompletableDeferred(snap)
                }
            }
            val existing = inFlightDeferred
            if (!forceRefresh && existing != null && inFlightKey == key && existing.isActive) {
                existing
            } else {
                val created = scope.async {
                    loadSnapshotInternal(appCtx, key)
                }
                inFlightKey = key
                inFlightDeferred = created
                created
            }
        }

        return deferred.await()
    }

    private fun currentKey(context: Context): CacheKey {
        val locale = if (Build.VERSION.SDK_INT >= 24) {
            context.resources.configuration.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.getDefault()
        } else {
            @Suppress("DEPRECATION")
            context.resources.configuration.locale ?: Locale.getDefault()
        }
        val cal = Calendar.getInstance()
        val dayKey = cal.get(Calendar.YEAR) * 400 + cal.get(Calendar.DAY_OF_YEAR)
        return CacheKey(
            generation = generation.get(),
            localeTag = locale.toLanguageTag(),
            dayKey = dayKey,
        )
    }

    private fun ensurePackageReceiver(appCtx: Context) {
        if (!receiverRegistered.compareAndSet(false, true)) return
        runCatching {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: Intent) {
                    invalidate(ctx, warmUpAfter = true)
                }
            }
            val pkgFilter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            appCtx.registerReceiver(receiver, pkgFilter)

            val sysFilter = IntentFilter().apply {
                addAction(Intent.ACTION_LOCALE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            appCtx.registerReceiver(receiver, sysFilter)
        }
    }

    private suspend fun loadSnapshotInternal(appCtx: Context, key: CacheKey): AppCatalogSnapshot =
        withContext(Dispatchers.IO) {
            val cacheDir = File(appCtx.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
            ensureLabelsLoaded(cacheDir, key.localeTag)
            val labelsDirty = AtomicBoolean(false)

            val snapshot = coroutineScope {
                val launchableJob = async(Dispatchers.Default) {
                    loadLaunchablePhoneAppsFast(appCtx, cacheDir, key.dayKey, labelsDirty)
                }
                val carAndAaJob = async(Dispatchers.IO) {
                    val car = CarAppCatalog.query(appCtx, ICON_SIZE_PX)
                    val carPkgs = car.mapTo(HashSet()) { it.packageName }
                    val projected = AndroidAutoApps.projectedNavApps(appCtx, ICON_SIZE_PX)
                        .filter { it.packageName !in carPkgs }
                    val navPkgs = carPkgs + projected.map { it.packageName }
                    val messagingAll = AndroidAutoApps.messagingApps(appCtx, ICON_SIZE_PX)
                    val messagingOnly = AndroidAutoApps.messagingOnly(messagingAll)
                    val media = AndroidAutoApps.mediaApps(appCtx, ICON_SIZE_PX)
                        .filter { it.packageName !in navPkgs && it.packageName !in messagingOnly }
                    val unsupported = AndroidAutoApps.unsupported(appCtx, navPkgs)
                    Quad(car, projected, messagingAll, media to unsupported)
                }

                val launchable = launchableJob.await()
                val (car, projected, messagingAll, mediaAndUnsupported) = carAndAaJob.await()
                AppCatalogSnapshot(
                    carApps = car,
                    projectedNavApps = projected,
                    messagingApps = messagingAll,
                    mediaApps = mediaAndUnsupported.first,
                    launchablePhoneApps = launchable,
                    unsupportedApps = mediaAndUnsupported.second,
                )
            }

            if (labelsDirty.get()) {
                scope.launch {
                    runCatching {
                        persistLabels(cacheDir, key.localeTag)
                        pruneStaleIcons(cacheDir, snapshot.launchablePhoneApps.mapTo(HashSet()) { it.packageName })
                    }
                }
            }

            synchronized(lock) {
                if (key.generation == generation.get()) {
                    cachedKey = key
                    cachedSnapshot = snapshot
                }
                if (inFlightKey == key) {
                    inFlightDeferred = null
                }
            }
            snapshot
        }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private suspend fun loadLaunchablePhoneAppsFast(
        context: Context,
        cacheDir: File,
        dayKey: Int,
        labelsDirty: AtomicBoolean,
    ): List<PhoneApp> = coroutineScope {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        val gearhead = "com.google.android.projection.gearhead"
        val seen = HashSet<String>(resolved.size)
        val uniqueItems = resolved.filter { ri ->
            val pkg = ri.activityInfo?.packageName
            pkg != null && pkg != context.packageName && pkg != gearhead && seen.add(pkg)
        }
        if (uniqueItems.isEmpty()) return@coroutineScope emptyList()

        val parallelism = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
        val chunkSize = ((uniqueItems.size + parallelism - 1) / parallelism).coerceAtLeast(1)

        uniqueItems.chunked(chunkSize).map { chunk ->
            async(Dispatchers.Default) {
                val localOut = ArrayList<PhoneApp>(chunk.size)
                for (ri in chunk) {
                    val ai = ri.activityInfo ?: continue
                    val pkg = ai.packageName ?: continue
                    val appInfo = ai.applicationInfo ?: runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
                    if (!appInfo.enabled) continue

                    val updateTime = packageLastUpdateTime(pm, pkg, appInfo.sourceDir)
                    val labelKey = "$pkg/${ai.name}"
                    val cachedLabel = memoryLabels[labelKey]?.takeIf { it.updateTime == updateTime }?.label
                    val label = if (cachedLabel != null && cachedLabel.isNotBlank()) {
                        cachedLabel
                    } else {
                        val loaded = runCatching { ri.loadLabel(pm).toString() }
                            .getOrNull()
                            ?.takeIf { it.isNotBlank() }
                            ?: runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkg)
                        memoryLabels[labelKey] = LabelEntry(updateTime, loaded)
                        labelsDirty.set(true)
                        loaded
                    }

                    val iconTag = if (pkg in CALENDAR_DYNAMIC_PKGS) "${updateTime}_d$dayKey" else updateTime.toString()
                    val iconFile = iconCacheFile(cacheDir, pkg, iconTag)
                    val cachedBmp = if (iconFile.isFile) {
                        runCatching { BitmapFactory.decodeFile(iconFile.absolutePath) }.getOrNull()
                    } else {
                        null
                    }
                    val icon = cachedBmp ?: run {
                        val fresh = dynamicCalendarIcon(context, pkg, ICON_SIZE_PX)
                            ?: runCatching { ri.loadIcon(pm).toBitmap(ICON_SIZE_PX, ICON_SIZE_PX) }.getOrNull()
                            ?: runCatching { pm.getApplicationIcon(appInfo).toBitmap(ICON_SIZE_PX, ICON_SIZE_PX) }.getOrNull()
                        if (fresh != null) {
                            saveIconToDisk(cacheDir, iconFile, fresh)
                        }
                        fresh
                    }

                    localOut += PhoneApp(
                        packageName = pkg,
                        label = label,
                        icon = icon,
                        category = appInfo.category,
                    )
                }
                localOut
            }
        }.awaitAll().flatten().sortedBy { it.label.lowercase() }
    }

    private fun packageLastUpdateTime(pm: PackageManager, pkg: String, sourceDir: String?): Long {
        runCatching {
            val pi = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            if (pi.lastUpdateTime > 0L) return pi.lastUpdateTime
        }
        return sourceDir?.let { runCatching { File(it).lastModified() }.getOrDefault(0L) } ?: 0L
    }

    private fun iconCacheFile(cacheDir: File, pkg: String, tag: String): File {
        val safePkg = pkg.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(cacheDir, "ic_${safePkg}_$tag.png")
    }

    private fun saveIconToDisk(cacheDir: File, target: File, bmp: Bitmap) {
        runCatching {
            val tmp = File(cacheDir, "${target.name}.tmp")
            tmp.outputStream().buffered().use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (!tmp.renameTo(target)) {
                tmp.delete()
            }
        }
    }

    private fun pruneStaleIcons(cacheDir: File, activePackages: Set<String>) {
        val activePrefixes = activePackages.mapTo(HashSet()) { pkg ->
            "ic_${pkg.replace(Regex("[^A-Za-z0-9._-]"), "_")}_"
        }
        val files = cacheDir.listFiles() ?: return
        // Group icon files per prefix and keep only the newest file for each installed package
        val byPrefix = HashMap<String, MutableList<File>>()
        for (f in files) {
            if (!f.name.startsWith("ic_") || !f.name.endsWith(".png")) continue
            val matchedPrefix = activePrefixes.firstOrNull { f.name.startsWith(it) }
            if (matchedPrefix == null) {
                f.delete()
            } else {
                byPrefix.getOrPut(matchedPrefix) { ArrayList(2) }.add(f)
            }
        }
        for (group in byPrefix.values) {
            if (group.size > 1) {
                group.sortByDescending { it.lastModified() }
                for (i in 1 until group.size) {
                    group[i].delete()
                }
            }
        }
    }

    private fun ensureLabelsLoaded(cacheDir: File, localeTag: String) {
        synchronized(memoryLabels) {
            if (loadedLabelLocale == localeTag) return
            memoryLabels.clear()
            loadedLabelLocale = localeTag
            val safeLocale = localeTag.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val file = File(cacheDir, "labels_$safeLocale.tsv")
            if (!file.isFile) return
            runCatching {
                file.forEachLine(Charsets.UTF_8) { line ->
                    val parts = line.split('\t')
                    if (parts.size >= 3) {
                        val k = URLDecoder.decode(parts[0], Charsets.UTF_8.name())
                        val ts = parts[1].toLongOrNull() ?: return@forEachLine
                        val lbl = URLDecoder.decode(parts[2], Charsets.UTF_8.name())
                        if (k.isNotEmpty() && lbl.isNotEmpty()) {
                            memoryLabels[k] = LabelEntry(ts, lbl)
                        }
                    }
                }
            }
        }
    }

    private fun persistLabels(cacheDir: File, localeTag: String) {
        val snapshot = synchronized(memoryLabels) {
            if (loadedLabelLocale != localeTag) return
            HashMap(memoryLabels)
        }
        val safeLocale = localeTag.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(cacheDir, "labels_$safeLocale.tsv")
        val tmp = File(cacheDir, "labels_$safeLocale.tsv.tmp")
        runCatching {
            tmp.bufferedWriter(Charsets.UTF_8).use { w ->
                for ((k, v) in snapshot) {
                    w.write(URLEncoder.encode(k, Charsets.UTF_8.name()))
                    w.write("\t")
                    w.write(v.updateTime.toString())
                    w.write("\t")
                    w.write(URLEncoder.encode(v.label, Charsets.UTF_8.name()))
                    w.newLine()
                }
            }
            if (!tmp.renameTo(target)) {
                tmp.delete()
            }
        }
    }
}
