package net.prototux.aare.ui.car

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

/**
 * Persisted one-tap split-screen app pair shortcut for CAR OS.
 *
 * [primaryKey] and [secondaryKey] store either an exact [CarAppEntry.id] (such as
 * `standalone:com.google.android.apps.maps`) or a package name.
 */
data class SplitPairShortcut(
    val id: String,
    val primaryKey: String,
    val secondaryKey: String,
    val customLabel: String = "",
    val ratio: Float = 0.5f,
) {
    val entryId: String get() = "$ENTRY_PREFIX$id"

    companion object {
        const val ENTRY_PREFIX = "split_pair:"
        const val SAMPLE_MAPS_YOUTUBE_ID = "sample_maps_youtube_phone"
        const val SAMPLE_PRIMARY_KEY = "standalone:com.google.android.apps.maps"
        const val SAMPLE_SECONDARY_KEY = "standalone:com.google.android.youtube"

        fun newCustomId(): String = UUID.randomUUID().toString().replace("-", "").take(12)

        fun defaultSampleMapsYoutube(): SplitPairShortcut = SplitPairShortcut(
            id = SAMPLE_MAPS_YOUTUBE_ID,
            primaryKey = SAMPLE_PRIMARY_KEY,
            secondaryKey = SAMPLE_SECONDARY_KEY,
            customLabel = "",
            ratio = 0.5f,
        )

        private fun enc(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
        private fun dec(value: String): String = URLDecoder.decode(value, Charsets.UTF_8.name())

        fun encodeList(shortcuts: List<SplitPairShortcut>): String {
            val lines = ArrayList<String>(shortcuts.size)
            val seenIds = HashSet<String>()
            for (s in shortcuts) {
                val id = s.id.trim()
                val p = s.primaryKey.trim()
                val sec = s.secondaryKey.trim()
                if (id.isEmpty() || p.isEmpty() || sec.isEmpty() || p == sec || !seenIds.add(id)) continue
                val clampedRatio = s.ratio.takeIf { it.isFinite() }?.coerceIn(0.22f, 0.78f) ?: 0.5f
                lines += listOf(
                    enc(id),
                    enc(p),
                    enc(sec),
                    clampedRatio.toString(),
                    enc(s.customLabel.trim()),
                ).joinToString("\t")
            }
            return if (lines.isEmpty()) "[]" else lines.joinToString("\n")
        }

        fun decodeList(raw: String?): List<SplitPairShortcut> {
            if (raw == null) return listOf(defaultSampleMapsYoutube())
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
            return runCatching {
                val out = ArrayList<SplitPairShortcut>()
                val seenIds = HashSet<String>()
                for (line in trimmed.split('\n')) {
                    if (line.isBlank()) continue
                    val parts = line.split('\t')
                    if (parts.size < 4) continue
                    val id = dec(parts[0]).trim()
                    val p = dec(parts[1]).trim()
                    val s = dec(parts[2]).trim()
                    if (id.isEmpty() || p.isEmpty() || s.isEmpty() || p == s || !seenIds.add(id)) continue
                    val ratio = parts[3].toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0.22f, 0.78f) ?: 0.5f
                    val label = if (parts.size >= 5) dec(parts[4]).trim() else ""
                    out += SplitPairShortcut(
                        id = id,
                        primaryKey = p,
                        secondaryKey = s,
                        customLabel = label,
                        ratio = ratio,
                    )
                }
                out
            }.getOrElse { listOf(defaultSampleMapsYoutube()) }
        }
    }
}

/**
 * Resolves a stored shortcut app key ([key]) against the currently available [apps]:
 * - Matches an exact [CarAppEntry.id] first (e.g. `standalone:com.google.android.apps.maps`).
 * - If `standalone:<pkg>` was requested, falls back to any non-EXIT, non-SPLIT_PAIR entry of `<pkg>` only if needed;
 *   Wait: when a shortcut explicitly specifies `standalone:<pkg>` (phone mode), only match `standalone:<pkg>` so
 *   `Google Maps (phone)` never silently turns into `(AA)` mode unless `standalone:<pkg>` doesn't exist and a bare
 *   package key was stored.
 */
internal fun resolveSplitEndpoint(key: String, apps: List<CarAppEntry>): CarAppEntry? {
    val clean = key.trim()
    if (clean.isEmpty()) return null
    apps.firstOrNull { it.id == clean && it.kind != CarAppKind.SPLIT_PAIR && it.kind != CarAppKind.EXIT }?.let { return it }
    if (clean == SplitPairShortcut.SAMPLE_SECONDARY_KEY) {
        YOUTUBE_PHONE_FALLBACK_IDS.firstNotNullOfOrNull { altId ->
            apps.firstOrNull { it.id == altId && it.kind == CarAppKind.STANDALONE }
        }?.let { return it }
    }
    if (':' !in clean) {
        apps.firstOrNull { it.packageName == clean && it.kind == CarAppKind.STANDALONE }?.let { return it }
        apps.firstOrNull { it.packageName == clean && it.kind != CarAppKind.SPLIT_PAIR && it.kind != CarAppKind.EXIT }?.let { return it }
    }
    return null
}

private val YOUTUBE_PHONE_FALLBACK_IDS = listOf(
    "standalone:app.revanced.android.youtube",
    "standalone:app.rvx.android.youtube",
)

/** Human-friendly fallback title when a shortcut's target package is not currently installed. */
internal fun fallbackSplitEndpointLabel(key: String): String {
    val pkg = key.substringAfter(':')
    return when (pkg) {
        "com.google.android.apps.maps" -> "Google Maps"
        "com.google.android.youtube",
        "app.revanced.android.youtube",
        "app.rvx.android.youtube" -> "YouTube"
        else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}

/**
 * Checks whether two active pane app IDs match the same pair as [shortcut] (in either normal or swapped pane order).
 */
internal fun SplitPairShortcut.matchesActivePair(
    firstAppId: String?,
    secondAppId: String?,
    apps: List<CarAppEntry>,
): Boolean {
    if (firstAppId == null || secondAppId == null) return false
    val p = resolveSplitEndpoint(primaryKey, apps)?.id ?: primaryKey
    val s = resolveSplitEndpoint(secondaryKey, apps)?.id ?: secondaryKey
    return (firstAppId == p && secondAppId == s) || (firstAppId == s && secondAppId == p)
}

/**
 * Represents an item displayed on the Car OS navigation Dock / Taskbar / BottomBar:
 * - [Single]: a standard single app icon (or a saved [CarAppKind.SPLIT_PAIR] shortcut when not overridden by a live split).
 * - [SplitPair]: a merged dual-icon button representing two apps currently running together in split-screen mode!
 */
internal sealed interface DockDisplayItem {
    val key: String

    data class Single(val app: CarAppEntry) : DockDisplayItem {
        override val key: String get() = app.id
    }

    data class SplitPair(
        val first: CarAppEntry,
        val second: CarAppEntry,
        /** True when the split-screen workspace is currently foregrounded on screen. */
        val selected: Boolean,
    ) : DockDisplayItem {
        override val key: String get() = "active_split:${first.id}|${second.id}"
    }
}

/**
 * Remembers the active split-screen pair across temporary visits to Home (Dashboard) or App Grid (Launcher)
 * until the driver explicitly opens another single app or closes split-screen:
 * - When `state.screen` is `CarScreen.App(primary)` and `state.secondaryAppId != null`, returns the live `(left, right)` pair
 *   respecting [CarUiState.splitReversed].
 * - When `state.rememberedSplitPrimaryId` and `state.rememberedSplitSecondaryId` are set (e.g. driver tapped Home while split
 *   was running so they can glance at Dashboard and tap the merged Dock button to jump right back to their split!), returns that pair.
 */
internal fun resolveActiveSplitPair(state: CarUiState): Pair<CarAppEntry, CarAppEntry>? {
    if (!state.splitScreenSetting) return null
    val livePrimaryId = (state.screen as? CarScreen.App)?.appId
    val liveSecondaryId = state.secondaryAppId
    if (livePrimaryId != null && liveSecondaryId != null && livePrimaryId != liveSecondaryId) {
        val p = state.app(livePrimaryId)
        val s = state.app(liveSecondaryId)
        if (p != null && s != null) {
            return if (state.splitReversed) s to p else p to s
        }
    }
    val remP = state.rememberedSplitPrimaryId
    val remS = state.rememberedSplitSecondaryId
    if (remP != null && remS != null && remP != remS) {
        val p = state.app(remP)
        val s = state.app(remS)
        if (p != null && s != null) {
            return if (state.rememberedSplitReversed) s to p else p to s
        }
    }
    return null
}

/**
 * Collapses the two apps of an active split-screen pair into a **single merged Dock button** ([DockDisplayItem.SplitPair])
 * at the position where the first of the two apps appears in [rawApps] (or at the front if neither was in [rawApps]),
 * while deduplicating both individual apps AND any saved [CarAppKind.SPLIT_PAIR] shortcut for the exact same pair so the
 * Dock stays clean and minimalist (Project Rule #2).
 */
internal fun buildMergedDockItems(
    rawApps: List<CarAppEntry>,
    activePair: Pair<CarAppEntry, CarAppEntry>?,
    isSplitForeground: Boolean,
): List<DockDisplayItem> {
    if (activePair == null) {
        return rawApps.map { DockDisplayItem.Single(it) }
    }
    val (first, second) = activePair
    val pairIds = setOf(first.id, second.id)
    val out = ArrayList<DockDisplayItem>(rawApps.size + 1)
    var insertedPair = false

    for (app in rawApps) {
        if (app.kind == CarAppKind.SPLIT_PAIR) {
            val sp = app.splitPrimaryId
            val ss = app.splitSecondaryId
            if ((sp == first.id && ss == second.id) || (sp == second.id && ss == first.id)) {
                if (!insertedPair) {
                    out += DockDisplayItem.SplitPair(first, second, selected = isSplitForeground)
                    insertedPair = true
                }
                continue
            }
        }
        if (app.id in pairIds) {
            if (!insertedPair) {
                out += DockDisplayItem.SplitPair(first, second, selected = isSplitForeground)
                insertedPair = true
            }
            continue
        }
        out += DockDisplayItem.Single(app)
    }

    if (!insertedPair) {
        out.add(0, DockDisplayItem.SplitPair(first, second, selected = isSplitForeground))
    }
    return out
}

/**
 * Renders a crisp composite icon Bitmap combining [firstIcon] (top-left) and [secondIcon] (bottom-right)
 * with a subtle dark separator ring and a tiny split-divider badge so [CarAppEntry] shortcuts of kind
 * [CarAppKind.SPLIT_PAIR] render naturally across every Launcher grid, Dock, and Phone Settings row.
 */
internal fun composeSplitPairBitmap(
    firstIcon: Bitmap?,
    secondIcon: Bitmap?,
    firstLabel: String,
    secondLabel: String,
    sizePx: Int = 128,
): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 36, 48)
        style = Paint.Style.FILL
    }
    val bgRadius = sizePx * 0.24f
    canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), bgRadius, bgRadius, bgPaint)

    // Subtle vertical center split line hint in background
    val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(60, 255, 255, 255)
        strokeWidth = (sizePx * 0.02f).coerceAtLeast(1.5f)
    }
    canvas.drawLine(sizePx / 2f, sizePx * 0.14f, sizePx / 2f, sizePx * 0.86f, seamPaint)

    val subSize = (sizePx * 0.56f).toInt().coerceAtLeast(24)
    val pad = sizePx * 0.07f
    val r1 = RectF(pad, pad, pad + subSize, pad + subSize)
    val r2 = RectF(sizePx - pad - subSize, sizePx - pad - subSize, sizePx - pad, sizePx - pad)

    drawSubAppTile(canvas, firstIcon, firstLabel, r1, strokeColor = Color.rgb(30, 36, 48))
    drawSubAppTile(canvas, secondIcon, secondLabel, r2, strokeColor = Color.rgb(30, 36, 48))
    return bmp
}

private fun drawSubAppTile(
    canvas: Canvas,
    icon: Bitmap?,
    label: String,
    rect: RectF,
    strokeColor: Int,
) {
    val corner = rect.width() * 0.24f
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.FILL
    }
    val expand = (rect.width() * 0.06f).coerceAtLeast(2f)
    val outer = RectF(rect.left - expand, rect.top - expand, rect.right + expand, rect.bottom + expand)
    canvas.drawRoundRect(outer, corner + expand * 0.5f, corner + expand * 0.5f, borderPaint)

    if (icon != null) {
        val save = canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(icon, null, rect, paint)
        canvas.restoreToCount(save)
    } else {
        val fallbackBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(59, 130, 246)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, corner, corner, fallbackBg)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = rect.height() * 0.52f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val initial = label.trim().take(1).uppercase().ifEmpty { "?" }
        val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(initial, rect.centerX(), textY, textPaint)
    }
}
