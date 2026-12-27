package net.prototux.aare.ui.car

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HorizontalSplit
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.paint
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import net.prototux.aare.ui.theme.OverMap
import net.prototux.aare.R
import net.prototux.aare.car.CarData
import net.prototux.aare.host.templates.CarKeyboard
import net.prototux.aare.host.templates.CarTextField
import net.prototux.aare.host.templates.KeyboardMode
import net.prototux.aare.host.templates.KeyboardSink
import kotlin.math.roundToInt
import net.prototux.aare.notify.PhoneGuidance
import net.prototux.aare.ui.theme.carBackdrop
import net.prototux.aare.ui.theme.CarTheme
import net.prototux.aare.ui.theme.LocalCarDimens
import net.prototux.aare.ui.theme.LocalCarTheme
import net.prototux.aare.ui.theme.SegmentFont
import net.prototux.aare.ui.theme.appIconFilter

/**
 * Root of the car screen: a rail on the driver's side and the content area.
 *
 * [appContent] renders an app full screen (templates or the media browser); [navMap] renders a
 * navigation app's map surface, both on the dashboard card and behind its templates.
 */
@Composable
fun CarShell(
    state: CarUiState,
    actions: CarActions,
    appContent: @Composable (CarAppEntry, Modifier) -> Unit,
    navMap: @Composable (CarAppEntry, Modifier) -> Unit,
    /** Drawn over the content area (Dashboard, Apps, Split-Screen) without covering the pinned Dock/Rail! */
    floatingBubbleContent: @Composable (Modifier) -> Unit = {},
    /** Drawn over everything but notices: the voice assistant's bar. */
    overlay: @Composable (Modifier) -> Unit = {},
    /** Insets the UI into the head unit's visible area (the codec frame minus its margins). */
    modifier: Modifier = Modifier,
) {
    when (state.layout) {
        CarLayout.DOCK -> { DockShell(state, actions, appContent, navMap, floatingBubbleContent, overlay, modifier.rotaryWrap()); return }
        CarLayout.CLASSIC -> { ClassicShell(state, actions, appContent, navMap, floatingBubbleContent, overlay, modifier.rotaryWrap()); return }
        CarLayout.TASKBAR -> Unit
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize().carBackdrop()) {
        BoxWithConstraints(Modifier.fillMaxSize().then(modifier).rotaryWrap()) {
            val portrait = maxHeight > maxWidth
            // The visible area, not LocalConfiguration: that is the whole codec frame, margins included.
            val area = DpSize(maxWidth, maxHeight)
            // A layout may hide the rail on the dashboard, only where keys stand in for it: a screen
            // without touch (known as the car connects), or a knob seen turning on a touch screen.
            if (railHiddenForLayout(state.layoutHidesRail, CarFocusVisibility.touchscreen, CarFocusVisibility.rotary)) {
                Box(Modifier.fillMaxSize()) {
                    ContentArea(state, actions, appContent, navMap, Modifier.fillMaxSize())
                    floatingBubbleContent(Modifier.fillMaxSize())
                }
            } else if (state.barHideable) {
                // The bar hidden behind its button (a setting): the content takes the whole screen.
                Box(Modifier.fillMaxSize()) {
                    ContentArea(state, actions, appContent, navMap, Modifier.fillMaxSize())
                    floatingBubbleContent(Modifier.fillMaxSize())
                }
                val bottom = portrait || state.railBottom
                val side = when { bottom -> Alignment.BottomCenter; state.railOnRight -> Alignment.CenterEnd; else -> Alignment.CenterStart }
                HiddenBar(state, actions, area, barButtonDefaultX(bottom, state.railOnRight), side) {
                    Rail(state, actions, horizontal = bottom, area)
                }
            } else if (portrait || state.railBottom) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        ContentArea(state, actions, appContent, navMap, Modifier.fillMaxSize())
                        floatingBubbleContent(Modifier.fillMaxSize())
                    }
                    Rail(state, actions, horizontal = true, area)
                }
            } else {
                Row(Modifier.fillMaxSize()) {
                    if (!state.railOnRight) Rail(state, actions, horizontal = false, area)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        ContentArea(state, actions, appContent, navMap, Modifier.fillMaxSize())
                        floatingBubbleContent(Modifier.fillMaxSize())
                    }
                    if (state.railOnRight) Rail(state, actions, horizontal = false, area)
                }
            }
            OverMap { DashLayoutPicker(state, actions) }
            overlay(Modifier.align(Alignment.BottomCenter))
            OverMap { NoticeOverlay(state, actions, Modifier.align(Alignment.TopCenter)) }
            CallOverlay(state, actions, Modifier.align(Alignment.TopCenter))
        }
    }
}

/** The screen's content: the dashboard (or, with [launcherHome], the app grid as the home screen), the app grid or an app. */
@Composable
internal fun ContentArea(
    state: CarUiState,
    actions: CarActions,
    appContent: @Composable (CarAppEntry, Modifier) -> Unit,
    navMap: @Composable (CarAppEntry, Modifier) -> Unit,
    modifier: Modifier,
    launcherHome: Boolean = false,
) {
    val gutter = LocalCarDimens.current.gutter
    // Give rotary / D-pad head units a starting point: focus lands on the first focusable of each
    // screen when it opens, so the highlight is visible without a touch. Harmless on touch units.
    // Asked again on an input mode change: in touch mode the request fails, so the first knob
    // detent (which leaves touch mode) asks again. Not when the content still holds focus (a tap
    // between two knob turns), or focus would jump back to the first item.
    val focusEntry = remember { FocusRequester() }
    var contentFocused by remember { mutableStateOf(false) }
    val inputMode = LocalInputModeManager.current.inputMode
    LaunchedEffect(state.screen) { runCatching { focusEntry.requestFocus() } }
    LaunchedEffect(inputMode) { if (!contentFocused) runCatching { focusEntry.requestFocus() } }
    val screenKind = when (state.screen) {
        CarScreen.Dashboard -> 0
        CarScreen.Launcher -> 1
        is CarScreen.App -> 2
    }
    LaunchedEffect(contentFocused, state.screen, state.layoutPickerOpen) {
        if (contentFocused || !CarFocusVisibility.rotary || state.layoutPickerOpen) return@LaunchedEffect
        delay(FOCUS_LOST_GRACE_MS)
        if (RotaryAreas.focused() == null) {
            val ok = runCatching { focusEntry.requestFocus(); true }.getOrDefault(false)
            android.util.Log.d("AareFocus", "screen ${state.screen}: focus fell off the screen, back into the content (ok=$ok)")
        }
    }
    AnimatedContent(
        targetState = screenKind,
        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
        modifier = modifier.fillMaxHeight().onFocusChanged { contentFocused = it.hasFocus }
            .focusRequester(focusEntry).rotaryArea(),
        label = "screen",
    ) { kind ->
        when (kind) {
            0 -> if (launcherHome) Launcher(state, actions, Modifier.fillMaxSize()) else Box(Modifier.fillMaxSize()) {
                Wallpaper(state, Modifier.fillMaxSize())
                Dashboard(state, actions, navMap, Modifier.fillMaxSize(), gutter)
            }
            1 -> Launcher(state, actions, Modifier.fillMaxSize())
            else -> AppWorkspace(
                state = state,
                actions = actions,
                appContent = appContent,
                fallback = {
                    if (launcherHome) Launcher(state, actions, Modifier.fillMaxSize())
                    else Dashboard(state, actions, navMap, Modifier.fillMaxSize(), gutter)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// ---------------------------------------------------------------- split screen

/**
 * Hosts either a single full-screen app or two apps running side-by-side (or top-and-bottom in
 * portrait).
 *
 * Uses a direct [Layout] (without `SubcomposeLayout` or `movableContentOf`) so `primary` always
 * remains at child slot 0 in the Compose tree: opening the 2nd-app picker, launching a 2nd app,
 * swapping left/right panes, or closing split-screen never reparents an `AndroidView` `LayoutNode`
 * and never restarts the running app.
 */
@Composable
internal fun AppWorkspace(
    state: CarUiState,
    actions: CarActions,
    appContent: @Composable (CarAppEntry, Modifier) -> Unit,
    fallback: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screen = state.screen as? CarScreen.App
    val primary = screen?.let { state.app(it.appId) }
    if (primary == null) {
        fallback()
        return
    }
    val secondary = state.app(state.secondaryAppId)?.takeIf { it.id != primary.id && state.splitScreenSetting }
    val picking = state.pickingSplitApp && state.splitScreenSetting

    val density = LocalDensity.current
    var containerSizePx by remember { mutableStateOf(IntSize(1280, 720)) }
    val portrait = containerSizePx.height > containerSizePx.width
    val totalSpan = with(density) {
        (if (portrait) containerSizePx.height else containerSizePx.width).toDp()
    }
    val showSplit = (secondary != null || picking) && splitScreenFits(totalSpan)
    LaunchedEffect(showSplit) {
        if (!showSplit && state.splitResizing) state.splitResizing = false
    }
    val reversed = showSplit && !picking && secondary != null && state.splitReversed
    val resizing = showSplit && state.splitResizing

    val restRatio = state.splitRatio.coerceIn(0.22f, 0.78f)
    var dragRatio by remember(totalSpan, portrait) { mutableStateOf<Float?>(null) }
    val handleRatio = dragRatio?.let { clampDragRatio(totalSpan, it) } ?: restRatio

    Layout(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.width > 0 && sz.height > 0 && sz != containerSizePx) {
                    containerSizePx = sz
                }
            },
        content = {
            // Child 0: Primary app (always stays at slot 0 so its SurfaceView / VirtualDisplay never reparents)
            key(primary.id) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .focusGroup()
                        .onFocusChanged { if (showSplit && it.hasFocus) actions.focusPane(CarPane.PRIMARY) }
                        .onTouched { if (showSplit) actions.focusPane(CarPane.PRIMARY) },
                ) {
                    CompositionLocalProvider(LocalInSplitPane provides showSplit) {
                        appContent(primary, Modifier.fillMaxSize())
                    }
                    if (reversed && hasCloseButton(primary.kind)) {
                        SplitCloseButton(Modifier.align(Alignment.TopEnd)) {
                            actions.commitSplitRatio(1f)
                        }
                    }
                }
            }

            if (showSplit) {
                // Child 1: Secondary app or inline 2nd-app picker
                val secondKey = if (picking) "__split_picker__" else (secondary?.id ?: "__empty__")
                key(secondKey) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .focusGroup()
                            .onFocusChanged { if (it.hasFocus) actions.focusPane(CarPane.SECONDARY) }
                            .onTouched { actions.focusPane(CarPane.SECONDARY) },
                    ) {
                        if (picking) {
                            SplitAppPicker(
                                primary = primary,
                                state = state,
                                actions = actions,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else if (secondary != null) {
                            CompositionLocalProvider(LocalInSplitPane provides true) {
                                appContent(secondary, Modifier.fillMaxSize())
                            }
                            if (!reversed && hasCloseButton(secondary.kind)) {
                                SplitCloseButton(Modifier.align(Alignment.TopEnd)) {
                                    actions.closeSplit()
                                }
                            }
                        }
                    }
                }

                // Child 2: Compact translucent center handle pill over the seam (Project Rule #2)
                // — 1 tap activates Resize Mode, or drag directly in one motion!
                val latestRestRatio by androidx.compose.runtime.rememberUpdatedState(restRatio)
                val latestTotalSpanPx = with(density) { (totalSpan - SPLIT_DIVIDER_WIDTH).coerceAtLeast(1.dp).toPx() }
                var directDragRaw by remember { mutableStateOf<Float?>(null) }
                Box(
                    Modifier
                        .fillMaxSize()
                        .carAdjustable(RoundedCornerShape(percent = 50)) { step ->
                            actions.commitSplitRatio(stepSplitRatio(restRatio, step))
                        }
                        .draggable(
                            orientation = if (portrait) Orientation.Vertical else Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                val base = directDragRaw ?: latestRestRatio
                                val next = (base + delta / latestTotalSpanPx).coerceIn(0f, 1f)
                                directDragRaw = next
                                dragRatio = next
                            },
                            onDragStarted = {
                                directDragRaw = latestRestRatio
                                dragRatio = latestRestRatio
                                state.splitResizing = true
                            },
                            onDragStopped = {
                                val finalRaw = directDragRaw ?: latestRestRatio
                                directDragRaw = null
                                dragRatio = null
                                actions.commitSplitRatio(finalRaw)
                                state.splitResizing = false
                            },
                        )
                        .carClickable(RoundedCornerShape(percent = 50)) {
                            state.splitResizing = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val capsuleShape = RoundedCornerShape(percent = 50)
                    val capsuleColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                        alpha = if (resizing) 0.90f else 0.62f,
                    )
                    val capsuleBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    val pillColor = if (resizing) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                    }
                    if (!portrait) {
                        Box(
                            Modifier
                                .width(12.dp)
                                .height(56.dp)
                                .clip(capsuleShape)
                                .background(capsuleColor)
                                .border(1.dp, capsuleBorder, capsuleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .width(4.dp)
                                    .height(36.dp)
                                    .clip(capsuleShape)
                                    .background(pillColor),
                            )
                        }
                    } else {
                        Box(
                            Modifier
                                .width(56.dp)
                                .height(12.dp)
                                .clip(capsuleShape)
                                .background(capsuleColor)
                                .border(1.dp, capsuleBorder, capsuleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(capsuleShape)
                                    .background(pillColor),
                            )
                        }
                    }
                }

                // Child 3: Full-workspace Resize Mode overlay (active after 1 tap on divider; tap outside to exit!)
                if (resizing) {
                    val leftId = if (reversed) secondary?.id else primary.id
                    val rightId = if (reversed) primary.id else secondary?.id
                    val canSaveShortcut = leftId != null && rightId != null && leftId != rightId
                    val canSwap = secondary != null && !picking && canOpenBeside(primary.kind)
                    val isPairSaved = canSaveShortcut && state.splitShortcuts.any {
                        it.matchesActivePair(leftId, rightId, state.apps)
                    }
                    SplitResizeOverlay(
                        portrait = portrait,
                        restRatio = restRatio,
                        dragRatio = dragRatio,
                        handleRatio = handleRatio,
                        canSwap = canSwap,
                        onSwapPanes = actions::swapSplitPanes,
                        canSaveShortcut = canSaveShortcut,
                        isPairSaved = isPairSaved,
                        onToggleSaveShortcut = actions::toggleCurrentSplitPairShortcut,
                        onDragRatioChange = { dragRatio = it },
                        onCommitRatio = { raw ->
                            actions.commitSplitRatio(raw)
                            dragRatio = null
                            state.splitResizing = false
                        },
                        onExitResize = {
                            dragRatio = null
                            state.splitResizing = false
                        },
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val w = constraints.maxWidth.coerceAtLeast(1)
        val h = constraints.maxHeight.coerceAtLeast(1)
        val isPortrait = h > w
        val spanDp = (if (isPortrait) h else w).toDp()
        if (!showSplit || measurables.size < 3 || !splitScreenFits(spanDp)) {
            val p0 = measurables[0].measure(Constraints.fixed(w, h))
            layout(w, h) {
                p0.placeRelative(0, 0)
            }
        } else {
            val totalPx = if (isPortrait) h else w
            val divPx = SPLIT_DIVIDER_WIDTH.roundToPx().coerceIn(4, (totalPx / 8).coerceAtLeast(4))
            val usablePx = (totalPx - divPx).coerceAtLeast(2)
            val firstSpan = (usablePx * restRatio).toInt().coerceIn(1, usablePx - 1)
            val secondSpan = (usablePx - firstSpan).coerceAtLeast(1)

            val primarySpan = if (reversed) secondSpan else firstSpan
            val secondarySpan = if (reversed) firstSpan else secondSpan

            val pPrimary = measurables[0].measure(
                if (isPortrait) Constraints.fixed(w, primarySpan) else Constraints.fixed(primarySpan, h),
            )
            val pSecondary = measurables[1].measure(
                if (isPortrait) Constraints.fixed(w, secondarySpan) else Constraints.fixed(secondarySpan, h),
            )
            val hitThicknessPx = SPLIT_DIVIDER_TOUCH_THICKNESS.roundToPx().coerceAtMost(totalPx)
            val hitLengthPx = SPLIT_DIVIDER_TOUCH_LENGTH.roundToPx().coerceAtMost(if (isPortrait) w else h)
            val pDivider = measurables[2].measure(
                if (isPortrait) Constraints.fixed(hitLengthPx, hitThicknessPx) else Constraints.fixed(hitThicknessPx, hitLengthPx),
            )
            val pResizeOverlay = if (measurables.size >= 4) {
                measurables[3].measure(Constraints.fixed(w, h))
            } else {
                null
            }
            val handlePos = (usablePx * handleRatio).toInt().coerceIn(0, usablePx)
            val seamCenter = handlePos + divPx / 2

            layout(w, h) {
                if (!isPortrait) {
                    if (!reversed) {
                        pPrimary.placeRelative(0, 0)
                        pSecondary.placeRelative(firstSpan + divPx, 0)
                    } else {
                        pSecondary.placeRelative(0, 0)
                        pPrimary.placeRelative(firstSpan + divPx, 0)
                    }
                    val divX = (seamCenter - hitThicknessPx / 2).coerceIn(0, (w - hitThicknessPx).coerceAtLeast(0))
                    val divY = ((h - hitLengthPx) / 2).coerceAtLeast(0)
                    pDivider.placeRelative(divX, divY)
                } else {
                    if (!reversed) {
                        pPrimary.placeRelative(0, 0)
                        pSecondary.placeRelative(0, firstSpan + divPx)
                    } else {
                        pSecondary.placeRelative(0, 0)
                        pPrimary.placeRelative(0, firstSpan + divPx)
                    }
                    val divX = ((w - hitLengthPx) / 2).coerceAtLeast(0)
                    val divY = (seamCenter - hitThicknessPx / 2).coerceIn(0, (h - hitThicknessPx).coerceAtLeast(0))
                    pDivider.placeRelative(divX, divY)
                }
                pResizeOverlay?.placeRelative(0, 0)
            }
        }
    }
}

/**
 * Interactive resize overlay shown once the driver taps the split divider:
 * - Intercepts touches over both panes so `SurfaceView`s never steal the drag gesture.
 * - Dragging within the generous grab zone (`±64.dp` around the divider) glides the divider 1:1
 *   without touch-slop lag and commits the exact size on finger release while staying in resize mode.
 * - Tapping anywhere outside the grab zone immediately exits resize mode.
 */
@Composable
private fun SplitResizeOverlay(
    portrait: Boolean,
    restRatio: Float,
    dragRatio: Float?,
    handleRatio: Float,
    canSwap: Boolean = false,
    onSwapPanes: () -> Unit = {},
    canSaveShortcut: Boolean = false,
    isPairSaved: Boolean = false,
    onToggleSaveShortcut: () -> Unit = {},
    onDragRatioChange: (Float?) -> Unit,
    onCommitRatio: (Float) -> Unit,
    onExitResize: () -> Unit,
) {
    val density = LocalDensity.current
    val latestRestRatio by androidx.compose.runtime.rememberUpdatedState(restRatio)
    val latestHandleRatio by androidx.compose.runtime.rememberUpdatedState(handleRatio)
    val latestOnDrag by androidx.compose.runtime.rememberUpdatedState(onDragRatioChange)
    val latestOnCommit by androidx.compose.runtime.rememberUpdatedState(onCommitRatio)
    val latestOnExit by androidx.compose.runtime.rememberUpdatedState(onExitResize)

    val pctFirst = (handleRatio * 100f).toInt().coerceIn(0, 100)
    val pctSecond = (100 - pctFirst).coerceIn(0, 100)

    LaunchedEffect(dragRatio) {
        if (dragRatio == null) {
            kotlinx.coroutines.delay(3_500L)
            latestOnExit()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Layout(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (dragRatio != null) 0.34f else 0.20f))
                .pointerInput(portrait) {
                    val grabRadiusPx = with(density) { SPLIT_RESIZE_GRAB_RADIUS.toPx() }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val totalPx = (if (portrait) size.height else size.width).coerceAtLeast(1).toFloat()
                        val downAxis = if (portrait) down.position.y else down.position.x
                        val currentHandlePx = totalPx * latestHandleRatio

                        // Tapped outside the generous handle grab zone -> immediately exit Resize Mode!
                        if (kotlin.math.abs(downAxis - currentHandlePx) > grabRadiusPx) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                ev.changes.forEach { it.consume() }
                                if (ev.changes.none { it.pressed }) break
                            }
                            latestOnExit()
                            return@awaitEachGesture
                        }

                        // Finger landed inside the handle grab zone -> smooth 1:1 tracking with zero touch slop!
                        val grabOffsetPx = downAxis - (totalPx * latestRestRatio)
                        var lastRaw = latestRestRatio
                        latestOnDrag(lastRaw)

                        while (true) {
                            val ev = awaitPointerEvent()
                            val change = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                            if (change == null) {
                                latestOnCommit(lastRaw)
                                break
                            }
                            val posAxis = if (portrait) change.position.y else change.position.x
                            lastRaw = ((posAxis - grabOffsetPx) / totalPx).coerceIn(0f, 1f)
                            change.consume()
                            if (!change.pressed) {
                                latestOnCommit(lastRaw)
                                break
                            }
                            latestOnDrag(lastRaw)
                        }
                    }
                },
            content = {
                // Compact guide line + comfortable handle pill with chevrons & live ratio
                Box(contentAlignment = Alignment.Center) {
                    if (!portrait) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.94f))
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(percent = 50))
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = if (portrait) Icons.Rounded.ExpandLess else Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "$pctFirst:$pctSecond",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = if (portrait) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
        ) { measurables, constraints ->
            val w = constraints.maxWidth.coerceAtLeast(1)
            val h = constraints.maxHeight.coerceAtLeast(1)
            val pPill = measurables[0].measure(
                if (!portrait) Constraints(maxWidth = w, minHeight = h, maxHeight = h)
                else Constraints(minWidth = w, maxWidth = w, maxHeight = h),
            )
            layout(w, h) {
                if (!portrait) {
                    val centerX = (w * handleRatio).toInt()
                    val x = (centerX - pPill.width / 2).coerceIn(0, (w - pPill.width).coerceAtLeast(0))
                    pPill.placeRelative(x, 0)
                } else {
                    val centerY = (h * handleRatio).toInt()
                    val y = (centerY - pPill.height / 2).coerceIn(0, (h - pPill.height).coerceAtLeast(0))
                    pPill.placeRelative(0, y)
                }
            }
        }

        // Minimalist bottom action pills shown ONLY while in Resize Mode: Swap panes & Save/remove split shortcut!
        if ((canSwap || canSaveShortcut) && dragRatio == null) {
            val pillShape = RoundedCornerShape(percent = 50)
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (canSwap) {
                    Row(
                        Modifier
                            .clip(pillShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, pillShape)
                            .carClickable(pillShape, onClick = onSwapPanes)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (portrait) Icons.Rounded.SwapVert else Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.car_split_swap),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.car_split_swap),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                if (canSaveShortcut) {
                    Row(
                        Modifier
                            .clip(pillShape)
                            .background(
                                if (isPairSaved) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
                                else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                            )
                            .border(
                                1.dp,
                                if (isPairSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                pillShape,
                            )
                            .carClickable(pillShape, onClick = onToggleSaveShortcut)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isPairSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (isPairSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(if (isPairSaved) R.string.split_shortcut_saved_pill else R.string.split_shortcut_save_pill),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPairSaved) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitCloseButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    // Minimalist translucent edge close pill (Project Rule #2)
    Box(
        modifier
            .padding(6.dp)
            .size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.68f))
            .carClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.car_split_close),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Inline 2nd-app selector displayed right inside the secondary pane while the primary app stays
 * live and running on the other half of the screen, complete with a compact search box and
 * car keyboard.
 */
@Composable
private fun SplitAppPicker(
    primary: CarAppEntry,
    state: CarUiState,
    actions: CarActions,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var keyboardWanted by remember { mutableStateOf(false) }
    var pinEditMode by remember { mutableStateOf(false) }
    val keyboard = keyboardWanted && !state.drivingRestricted
    LaunchedEffect(state.drivingRestricted) { if (state.drivingRestricted) keyboardWanted = false }

    val baseCandidates = remember(state.launcherApps, primary.id) {
        state.launcherApps.filter { it.id != primary.id && canOpenBeside(it.kind) }
    }
    val candidates = remember(baseCandidates, query) {
        filterLauncherApps(baseCandidates, query)
    }

    Column(
        modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CarTextField(
                value = query,
                hint = stringResource(R.string.launcher_search_hint),
                editing = keyboard,
                onFocus = { if (!state.drivingRestricted) keyboardWanted = true },
                onClear = { query = "" },
                modifier = Modifier.weight(1f),
                leadingIcon = Icons.Rounded.Search,
                compact = true,
            )
            PinModeToggleButton(
                active = pinEditMode,
                size = 38.dp,
                iconSize = 18.dp,
                onClick = { pinEditMode = !pinEditMode },
            )
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .carClickable(CircleShape) { actions.toggleSplitPicker() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.car_split_close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (candidates.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.common_no_items),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            items(candidates, key = { it.id }) { app ->
                val pinActionLabel = stringResource(if (app.isPinned) R.string.app_unpin else R.string.app_pin_to_top)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .carClickable(
                            shape = MaterialTheme.shapes.medium,
                            onLongClick = { actions.togglePinApp(app) },
                            onLongClickLabel = pinActionLabel,
                        ) {
                            if (pinEditMode) actions.togglePinApp(app) else actions.openBeside(app)
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AppIcon(app, 54, showStandaloneBadge = !state.allPhoneAppsNativeUi)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (keyboard) {
            val sink = remember {
                object : KeyboardSink {
                    override fun type(text: String) { query += text }
                    override fun backspace() { if (query.isNotEmpty()) query = query.dropLast(1) }
                    override fun submit() {
                        if (candidates.size == 1) {
                            actions.openBeside(candidates.first())
                        } else {
                            keyboardWanted = false
                        }
                    }
                    override fun hide() { keyboardWanted = false }
                }
            }
            CarKeyboard(
                mode = KeyboardMode.Text,
                sink = sink,
                submitIcon = Icons.Rounded.Search,
                keyHeight = 36.dp,
            )
        }
    }
}

/** Calls [onTouch] for every finger put down here, before the content gets it and without taking it. */
internal fun Modifier.onTouched(onTouch: () -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) if (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.changedToDown() }) onTouch()
    }
}

// ---------------------------------------------------------------- rail

/**
 * The rail, laid out like Android Auto's taskbar: the voice button at the driver's end with the
 * menu button (the app grid on the home screen, home anywhere else) next to it, the apps in the
 * middle (navigation, media, phone, settings), the clock and the phone's status at the far end.
 */
@Composable
private fun Rail(state: CarUiState, actions: CarActions, horizontal: Boolean, area: DpSize) {
    // The "dark bar" setting: night colors for the rail even when the rest is in day colors.
    if (state.darkBar && !state.night) {
        // carBackdrop: a glass theme's rail is transparent, over its night backdrop here, not the day one.
        CarTheme(night = true) { Box(Modifier.carBackdrop()) { RailContent(state, actions, horizontal, area) } }
    } else {
        RailContent(state, actions, horizontal, area)
    }
}

/** What a side rail has room for besides the clock, bell, menu and mic, from [sideRailFit]. */
internal data class SideRailFit(val recentSlots: Int, val status: Boolean, val settings: Boolean, val phone: Boolean = true)

/**
 * Fits the side rail to its [height] inside the padding. Everything takes about 614 dp (clock and
 * bell 72, phone status and weather 54, the four apps 328, menu and mic 160), so on shorter screens
 * the phone status and weather go first, then Settings (the launcher has it), then Phone on 480 dp
 * screens (#269: it was cut off; calls still show their card, and the launcher and the steering
 * wheel's call button open it). Dropping items rather than shrinking them keeps every button a full
 * touch target.
 */
internal fun sideRailFit(height: Dp) = SideRailFit(
    // A recent app only on tall screens: what an 800 dp screen leaves inside the padding.
    recentSlots = if (height >= 768.dp) 1 else 0,
    status = height >= 614.dp,
    settings = height >= 560.dp,
    // Clock and bell 72, navigation, media and Phone 244, menu and mic 160.
    phone = height >= 476.dp,
)

@Composable
private fun RailContent(state: CarUiState, actions: CarActions, horizontal: Boolean, area: DpSize) {
    val d = LocalCarDimens.current
    val nav = state.app(state.activeNavAppId)
    val media = state.app(state.activeMediaAppId)
    val phone = state.apps.firstOrNull { it.kind == CarAppKind.PHONE }
    val settings = state.apps.firstOrNull { it.kind == CarAppKind.SETTINGS }
    fun on(app: CarAppEntry?) = app != null && (state.screen == CarScreen.App(app.id) || state.secondaryAppId == app.id)
    // Long-press a rail app to put it in the second pane beside whatever is already open, when
    // split screen is on and the app is one [canOpenBeside] allows there. The rail (not the
    // launcher) because it's the one place reachable without leaving the app that's already open.
    fun beside(app: CarAppEntry?): (() -> Unit)? {
        val primaryId = (state.screen as? CarScreen.App)?.appId
        if (app == null || primaryId == null || app.id == primaryId || !state.splitScreenSetting || !canOpenBeside(app.kind)) return null
        return { actions.openBeside(app) }
    }
    // Like Android Auto's taskbar: user-pinned apps first, then the apps used last, besides the fixed ones.
    val fixed = setOfNotNull(nav?.id, media?.id, phone?.id, settings?.id)
    val pinnedForRail = state.apps.filter { it.isPinned && it.id !in fixed && it.kind != CarAppKind.EXIT }
    val pinnedRailIds = pinnedForRail.mapTo(HashSet()) { it.id }
    val recent = state.recentAppIds.filter { it !in fixed && it !in pinnedRailIds }.mapNotNull(state::app)
    // A bottom bar on a portrait screen is short of width (76 dp per button): fewer apps and no
    // weather there, the launcher has them all. Landscape bars keep everything.
    val tightBar = horizontal && area.height > area.width && area.width < 800.dp
    val tighterBar = tightBar && area.width < 640.dp
    // The compact rail setting: smaller icons and tighter gaps, so it shows the same things in less
    // room. The touch target never shrinks: 76 dp is the car-safety floor (glance and tap while
    // driving), so only what is drawn inside it, the gaps and the rail's margin around it get smaller.
    val compact = state.compactRail
    val scale = if (compact) 0.78f else 1f
    val touch = d.touchTarget
    val iconSize = d.iconSize * scale
    val logoSize = 48.dp * scale
    val railSize = if (compact) minOf(d.railWidth, d.touchTarget + 4.dp) else d.railWidth
    val outerPadding = if (compact) 10.dp else 16.dp
    val appGap = (state.railSpacing ?: railGapDp(compact, horizontal)).dp
    val shortSideRail = !horizontal && area.height < 540.dp
    val ctrlBtnSize = if (shortSideRail) 44.dp else (touch * 0.68f).coerceIn(44.dp, 54.dp)
    val ctrlIconSize = (iconSize * 0.86f).coerceIn(22.dp, 30.dp)
    // The apps chosen on the phone (Settings.railApps), resolved against what's installed now; empty
    // (nothing chosen, or everything chosen is gone) falls back to the rail's built-in set below.
    val selfPackage = LocalContext.current.packageName
    val chosen = resolveRailApps(state.railApps, state.apps, selfPackage)
    val activeSplitPair = resolveActiveSplitPair(state)
    val isSplitForeground = state.screen is CarScreen.App && state.secondaryAppId != null
    val fallbackIcons = remember(nav?.id, media?.id, phone?.id, settings?.id) {
        buildMap<String, ImageVector> {
            nav?.id?.let { put(it, Icons.Rounded.Map) }
            media?.id?.let { put(it, Icons.Rounded.MusicNote) }
            phone?.id?.let { put(it, Icons.Rounded.Call) }
            settings?.id?.let { put(it, Icons.Rounded.Settings) }
        }
    }
    val apps: @Composable (Int, Boolean, Boolean) -> Unit = { recentSlots, withSettings, withPhone ->
        val rawRailApps = if (chosen.isNotEmpty()) {
            val chosenIds = chosen.mapTo(HashSet()) { it.id }
            chosen + state.recentAppIds.filter { it !in chosenIds }.mapNotNull(state::app).take(4)
        } else {
            buildList {
                nav?.let { add(it) }
                media?.let { add(it) }
                addAll(pinnedForRail)
                addAll(recent.take(maxOf(recentSlots, 6)))
                phone?.takeIf { withPhone }?.let { add(it) }
                settings?.takeIf { withSettings }?.let { add(it) }
            }
        }
        val mergedItems = buildMergedDockItems(rawRailApps, activeSplitPair, isSplitForeground)
        mergedItems.forEach { item ->
            when (item) {
                is DockDisplayItem.Single -> {
                    val app = item.app
                    val fallback = fallbackIcons[app.id] ?: Icons.Rounded.Apps
                    RailApp(app, fallback, on(app), touch, iconSize, logoSize, onLongClick = beside(app)) { actions.openApp(app) }
                }
                is DockDisplayItem.SplitPair -> {
                    RailSplitPairApp(
                        first = item.first,
                        second = item.second,
                        selected = item.selected,
                        size = touch,
                        logoSize = logoSize,
                        onLongClick = if (isSplitForeground) ({ actions.swapSplitPanes() }) else null,
                    ) {
                        if (isSplitForeground) actions.toggleSplitPicker()
                        else actions.openSplitPair(item.first, item.second)
                    }
                }
            }
        }
    }
    val inAppOrLauncher = state.screen != CarScreen.Dashboard
    val backButton: @Composable () -> Unit = {
        if (inAppOrLauncher) {
            RailButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back), false, ctrlBtnSize, ctrlIconSize) {
                actions.goBack()
            }
        }
    }
    val homeOrAppsBtn: @Composable () -> Unit = {
        val onHome = state.screen == CarScreen.Dashboard
        val longClickAction: (() -> Unit)? = when {
            state.screen is CarScreen.App -> ({ actions.openLauncher() })
            state.canPickDashLayout() -> ({ state.openLayoutPicker(actions) })
            else -> null
        }
        RailButton(
            icon = if (onHome) Icons.Rounded.Apps else Icons.Rounded.Home,
            label = stringResource(if (onHome) R.string.dash_menu_apps else R.string.dash_menu_home),
            selected = false,
            size = ctrlBtnSize,
            iconSize = ctrlIconSize,
            onLongClick = longClickAction,
            onLongClickLabel = if (state.screen is CarScreen.App) stringResource(R.string.dash_menu_apps) else null,
        ) {
            if (onHome) actions.openLauncher() else actions.goHome()
        }
    }
    val splitBtn: @Composable () -> Unit = {
        if (state.splitScreenSetting && state.screen is CarScreen.App) {
            val isPortrait = area.height > area.width
            val splitActive = state.secondaryAppId != null || state.pickingSplitApp
            RailButton(
                icon = if (isPortrait) Icons.Rounded.HorizontalSplit else Icons.Rounded.VerticalSplit,
                label = stringResource(R.string.setup_toggle_split_screen_title),
                selected = splitActive,
                size = ctrlBtnSize,
                iconSize = ctrlIconSize,
            ) {
                actions.toggleSplitPicker()
            }
        }
    }
    val mic: @Composable () -> Unit = { MicButton(state.listening, ctrlBtnSize, ctrlIconSize, stop = state.voiceButtonIsStop) { actions.assistant() } }
    val bell = { state.apps.firstOrNull { it.kind == CarAppKind.NOTIFICATIONS }?.let(actions::openApp) }
    val container = MaterialTheme.colorScheme.surfaceContainerLowest
    // One poll of the phone's status for the whole rail: its battery widget and network icons share it.
    val phoneStatus = rememberPhoneStatus()
    // What the head unit draws itself (its clock, signal or battery) is left out of the rail.
    val railWidgets = state.railWidgets.filter {
        when (it) { RailWidget.CLOCK -> state.chrome.clock; RailWidget.BATTERY -> state.chrome.battery; else -> true }
    }
    if (horizontal) {
        Row(
            Modifier.fillMaxWidth().height(railSize).background(container).padding(horizontal = outerPadding).rotaryArea(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val driverEnd: @Composable () -> Unit = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.driverOnRight) {
                        splitBtn(); backButton(); homeOrAppsBtn(); mic()
                    } else {
                        mic(); homeOrAppsBtn(); backButton(); splitBtn()
                    }
                }
            }
            // On a tight bar the weather gives up its spot first; the clock and battery stay.
            val widgets = if (tightBar) railWidgets - RailWidget.WEATHER else railWidgets
            val status: @Composable () -> Unit = { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                RailWidgets(widgets, state.weather.takeIf { state.weatherInBar }, phoneStatus, horizontal = true, spacing = 10.dp)
                if (state.chrome.phoneSignal) NetworkStatusIcons(phoneStatus)
                NotificationBell(state) { bell() }
            } }
            if (state.driverOnRight) status() else driverEnd()
            Row(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(appGap)) {
                    apps(if (tightBar) 2 else 6, !tighterBar, true)
                }
            }
            if (state.driverOnRight) driverEnd() else status()
        }
    } else {
        val fit = sideRailFit(area.height - 32.dp)
        Column(
            Modifier.fillMaxHeight().width(railSize).background(container).padding(vertical = outerPadding).rotaryArea(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Short on room: only the clock stays, the rest (and the network icons) give up their place.
            val widgets = if (fit.status) railWidgets else railWidgets.filter { it == RailWidget.CLOCK }
            RailWidgets(widgets, state.weather.takeIf { state.weatherInBar }, phoneStatus, horizontal = false, spacing = 4.dp)
            if (fit.status && state.screen == CarScreen.Dashboard) {
                Spacer(Modifier.height(2.dp))
                if (state.chrome.phoneSignal) NetworkStatusIcons(phoneStatus)
            }
            if (state.unseen > 0 || state.screen == CarScreen.Dashboard) {
                NotificationBell(state) { bell() }
            }
            // Scrollable app switcher strip: tap any app to switch immediately, long-press to split-screen!
            Box(Modifier.weight(1f).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(appGap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { apps(6, fit.settings, fit.phone) }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                splitBtn()
                backButton()
                homeOrAppsBtn()
                mic()
            }
        }
    }
}

@Composable
internal fun Clock() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000 - now % 1_000 + 5)
        }
    }
    // Hours and minutes only: "AM/PM" doesn't fit the rail, and the car shows the period anyway.
    val text = android.text.format.DateFormat.format(
        if (android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current)) "H:mm" else "h:mm", now,
    ).toString()
    if (LocalCarTheme.current.segmentClock) SegmentClock(text)
    else Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
}

/**
 * The time on a seven-segment display: the lit digits over the unlit "88:88", as on an old digital
 * dashboard. 22 sp keeps "88:88" (3.5 em) inside the 96 dp side bar.
 */
@Composable
private fun SegmentClock(time: String) {
    val style = MaterialTheme.typography.titleMedium.copy(fontFamily = SegmentFont, fontSize = 22.sp, letterSpacing = 0.sp)
    val lit = MaterialTheme.colorScheme.onSurface
    Box(contentAlignment = Alignment.CenterEnd) {
        Text("88:88", style = style.copy(shadow = null), color = lit.copy(alpha = 0.12f), maxLines = 1)
        // "!" is the font's digit-wide blank: "9:41" becomes "!9:41", over "88:88".
        Text(time.padStart(5, '!'), style = style, color = lit, maxLines = 1)
    }
}

@Composable
private fun RailButton(
    icon: ImageVector, label: String, selected: Boolean,
    size: Dp = LocalCarDimens.current.touchTarget, iconSize: Dp = LocalCarDimens.current.iconSize,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier.size(size).clip(MaterialTheme.shapes.medium).background(bg).carClickable(
            shape = MaterialTheme.shapes.medium,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun RailApp(
    app: CarAppEntry?, fallback: ImageVector, selected: Boolean,
    size: Dp = LocalCarDimens.current.touchTarget, iconSize: Dp = LocalCarDimens.current.iconSize, logoSize: Dp = 48.dp,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    if (app?.icon == null) {
        // No custom icon to show "open beside" on; a rare fallback (an app without one at all).
        RailButton(fallback, app?.label ?: "", selected, size, iconSize, onClick = onClick)
        return
    }
    val ring = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    Box(
        Modifier.size(size).clip(MaterialTheme.shapes.medium).background(ring).carClickable(MaterialTheme.shapes.medium,
            onLongClick = onLongClick, onLongClickLabel = stringResource(R.string.car_split_open_beside), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Image(app.icon.asImageBitmap(), app.label, Modifier.size(logoSize).clip(LocalCarTheme.current.appIcon), colorFilter = appIconFilter())
            if (app.showAndroidAutoBadge) {
                AndroidAutoCornerBadge(logoSize * 0.40f)
            } else if (app.kind == CarAppKind.SPLIT_PAIR) {
                SplitShortcutCornerBadge(logoSize * 0.40f)
            }
        }
    }
}

/**
 * Merged single Dock button representing two apps running together in split-screen mode:
 * - Displays both app icons diagonally inside a single standard touch target (`size`), with a subtle
 *   split badge at the bottom-left and an active highlight border when foregrounded.
 */
@Composable
internal fun MergedSplitPairGlyph(
    first: CarAppEntry,
    second: CarAppEntry,
    logoSize: Dp,
) {
    val subSize = (logoSize * 0.64f).coerceAtLeast(18.dp)
    val subShape = RoundedCornerShape((subSize * 0.24f).coerceAtLeast(4.dp))
    Box(Modifier.size(logoSize)) {
        // First pane app (top-start)
        Box(
            Modifier
                .align(Alignment.TopStart)
                .size(subSize)
                .clip(subShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .border(1.2.dp, MaterialTheme.colorScheme.surface, subShape),
            contentAlignment = Alignment.Center,
        ) {
            val icon1 = first.icon
            if (icon1 != null) {
                Image(icon1.asImageBitmap(), first.label, Modifier.fillMaxSize().clip(subShape), colorFilter = appIconFilter())
            } else {
                Text(first.label.take(1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        // Second pane app (bottom-end)
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(subSize)
                .clip(subShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest, subShape),
            contentAlignment = Alignment.Center,
        ) {
            val icon2 = second.icon
            if (icon2 != null) {
                Image(icon2.asImageBitmap(), second.label, Modifier.fillMaxSize().clip(subShape), colorFilter = appIconFilter())
            } else {
                Text(second.label.take(1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        SplitShortcutCornerBadge((logoSize * 0.36f).coerceAtLeast(12.dp), Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun RailSplitPairApp(
    first: CarAppEntry,
    second: CarAppEntry,
    selected: Boolean,
    size: Dp,
    logoSize: Dp,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val ring = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
    val borderMod = if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium) else Modifier
    Box(
        Modifier
            .size(size)
            .clip(MaterialTheme.shapes.medium)
            .background(ring)
            .then(borderMod)
            .carClickable(
                shape = MaterialTheme.shapes.medium,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.car_split_swap),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        MergedSplitPairGlyph(first = first, second = second, logoSize = (logoSize * 1.08f).coerceAtMost(size - 6.dp))
    }
}

@Composable
internal fun SplitShortcutCornerBadge(badgeSize: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .border((badgeSize * 0.08f).coerceAtLeast(1.dp), MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.VerticalSplit,
            contentDescription = stringResource(R.string.setup_toggle_split_screen_title),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(badgeSize * 0.64f),
        )
    }
}

@Composable
internal fun MicButton(
    listening: Boolean,
    size: Dp = LocalCarDimens.current.touchTarget, iconSize: Dp = LocalCarDimens.current.iconSize,
    /** The assistant is on and this button stops it (Settings.assistantStopStyle): red, with a stop icon. */
    stop: Boolean = false,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = when { stop -> scheme.error; listening -> scheme.primary; else -> scheme.surfaceContainerHigh }
    val fg = when { stop -> scheme.onError; listening -> scheme.onPrimary; else -> scheme.primary }
    Box(
        Modifier.size(size).clip(CircleShape).background(bg).carClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (stop) Icon(Icons.Rounded.Stop, contentDescription = stringResource(R.string.assistant_stop), tint = fg, modifier = Modifier.size(iconSize))
        else Icon(Icons.Rounded.Mic, contentDescription = stringResource(R.string.assistant_mic_label), tint = fg, modifier = Modifier.size(iconSize))
    }
}

// ---------------------------------------------------------------- dashboard

@Composable
internal fun Dashboard(
    state: CarUiState,
    actions: CarActions,
    navMap: @Composable (CarAppEntry, Modifier) -> Unit,
    modifier: Modifier,
    /** The space around the cards by default; a layout's own Border replaces it (see dashSpacing). */
    padding: Dp,
) {
    val gutter = LocalCarDimens.current.gutter
    // Whether the OBD2 adapter is reading (the car card), without redrawing the dashboard on every reading.
    val obdReading by remember { net.prototux.aare.obdapp.ObdApp.snapshot.map { it.readings != null }.distinctUntilChanged() }.collectAsState(false)
    val car by CarData.state.collectAsState()
    // The map and the music always have something to show (a "where to?", "nothing playing").
    val hasContent: (String) -> Boolean = { id ->
        when (id) {
            DashCard.MAP.id, DashCard.MEDIA.id -> true
            DashCard.CALENDAR.id -> state.nextEvents.isNotEmpty()
            DashCard.NOTIFICATION.id -> state.history.isNotEmpty()
            DashCard.WEATHER.id -> state.weather != null
            DashCard.HOME.id -> !state.home.isEmpty
            DashCard.CAR.id -> obdReading
            DashCard.TRIP.id -> state.guiding()
            DashCard.CLOCK.id, DashCard.PHONE.id -> true
            DashCard.SPEED.id -> car.speed != null
            DashCard.VEHICLE.id -> car.hasVehicleData()
            DashCard.QUEUE.id -> state.mediaQueue.isNotEmpty()
            DashCard.VISUALIZER.id -> state.nowPlaying?.playing == true && !state.drivingRestricted
            // One of the user's cards: while its file is there.
            else -> FaceCard.of(id)?.let { it.faceId in state.faces } == true
        }
    }
    // The user's cards are known while their file is there: a deleted one's place in a saved layout closes up.
    val known: (String) -> Boolean = { id -> DashCard.byId(id) != null || FaceCard.of(id)?.let { it.faceId in state.faces } == true }
    val ownCards = remember(state.faces) { state.faces.entries.associate { (id, spec) -> FaceCard(id).id to spec.name } }
    // The whole area, not padded by the caller: a layout's Border can be narrower than [padding], and
    // a card laid out past its parent's edge would be cut short and miss touches there.
    BoxWithConstraints(modifier) {
        val pad = padding.value
        val w = maxWidth.value - 2 * pad
        val h = maxHeight.value - 2 * pad
        val key = state.headUnitKey
        // The phone's layout editor draws at this size: the screen minus the rail and margins.
        if (key != null) LaunchedEffect(key, w.roundToInt(), h.roundToInt()) {
            val next = state.dashLayouts.rememberContentSize(key, w.roundToInt(), h.roundToInt())
            if (next !== state.dashLayouts) actions.saveDashLayouts(next.toJson())
        }
        // The layout editor (opened from the car's settings) lays its controls over the same cards.
        // Its spacing: the layout's own gap and margin (see dashSpacing), the cards' room inside that margin.
        val editSpacing = if (state.editingLayout && key != null) state.dashLayouts.forHeadUnit(key).activeLayout
            .let { dashSpacing(it?.gapDp, it?.marginDp, gutter.value) } else null
        val editor = if (editSpacing != null && key != null)
            rememberDashEditor(state, actions, key, editSpacing.width(w), editSpacing.height(h), editSpacing.gapDp, hasContent) else null
        // The layout made for this car in the layout editor, if any and it still fits, every card in
        // its place (one with nothing to show says so: the user put it there); otherwise
        // the automatic one: the screen's shape decides, the user's cards in order (Settings >
        // Dashboard), as many as there is room for, the first getting the big space.
        val automatic = defaultDashLayout(w, h, gutter.value, state.dashboardCards.map { it.id }, hasContent, mapBig = state.dashboardMapBig)
        val saved = if (editor != null || key == null || !state.dashboardCustom) null
            else state.dashLayouts.resolveLayout(key, w, h, gutter.value, DISPLAY_MIN_SIZES, state.dashboardCards.map { it.id }, hasContent, known,
                emptyPolicy = EmptyCardPolicy.PER_CARD, mapBig = state.dashboardMapBig)
        val resolved = editor?.tree ?: saved?.root ?: automatic
        val spacing = editSpacing ?: saved?.layoutId?.let { id -> state.dashLayouts.forHeadUnit(key!!).layouts.firstOrNull { it.id == id } }
            ?.let { dashSpacing(it.gapDp, it.marginDp, gutter.value) } ?: dashSpacing(null, null, gutter.value)
        val cw = spacing.width(w)
        val ch = spacing.height(h)
        // The corners and background of the layout shown (null: the theme's), which each card can override.
        val shownLayout = if (editor != null) editor.active
            else saved?.layoutId?.let { id -> state.dashLayouts.forHeadUnit(key!!).layouts.firstOrNull { it.id == id } }
        val layoutCorner = shownLayout?.cornerDp
        val layoutColor = shownLayout?.cardColorArgb
        val layoutImage = shownLayout?.cardImageId
        val themeRadius = LocalCarDimens.current.cardRadius
        // A card set to hide when empty that always shows a little (the phone, between calls) shrinks to a strip
        // instead. Not in the editor, which shows every card at its size.
        val minimized = if (editor != null) emptySet() else resolved.leaves()
            .filter { it.hideWhenEmpty && it.cardId in MINIMIZING_CARDS && state.call == null }.mapTo(HashSet()) { it.id }
        val tree = minimizeLeaves(resolved, minimized, cw, ch, spacing.gapDp)
        val ox = pad + spacing.inset
        val oy = pad + spacing.inset
        val geometry = remember(tree, cw, ch, spacing) { layoutGeometry(tree, cw, ch, spacing.gapDp) }
        val primaryMap = tree.leaves().firstOrNull { it.cardId == DashCard.MAP.id }?.id
        // A saved layout's cards fit their text and controls to any size (see LocalDashFit). The
        // automatic layout draws them exactly as before the editor, a small screen's strip compact.
        val fit = editor != null || tree != automatic
        val strip = !fit && dashboardLayout(w, h, gutter.value) == DashLayout.NARROW && geometry.leaves.size > 1
        // The automatic dashboard only, with the setting on: the cards with no room take turns in its last place.
        val turns = if (editor != null || tree != automatic || !state.dashTakeTurns) emptyList()
            else dashboardTurns(state.dashboardCards.map { it.id }, tree.leaves().map { it.cardId }, hasContent)
        val big = geometry.leaves.maxByOrNull { it.rect.width * it.rect.height }?.leaf?.id
        Box(Modifier.fillMaxSize().onFocusChanged { editor?.dashFocused = it.hasFocus }) {
            // All the cards side by side under one parent, keyed by card, the same with or without the
            // editor: moving or resizing one, or opening the editor, doesn't re-create it, so the map
            // card keeps the navigation app's surface.
            geometry.leaves.forEachIndexed { i, (leaf, rect) ->
                key(leaf.id) {
                    // The card's own padding shrinks it inside its slot.
                    val card = rect.padded(leaf.padDp)
                    val placed = DashRect(card.left + ox, card.top + oy, card.width, card.height)
                    Box(Modifier.snapTo(placed).editorDrag(editor, leaf.id)) {
                        val corner = resolveCardCorner(leaf.cornerDp, layoutCorner)
                        val takesColor = cardTakesColor(leaf.cardId)
                        val image = rememberCardImage(resolveCardImage(leaf.imageId, layoutImage)?.takeIf { takesColor })
                        val color = if (!takesColor) null else
                            resolveCardTint(leaf.colorArgb, layoutColor, ownImage = leaf.imageId?.let(::validCardImageId) == true, hasImage = image != null)
                        CompositionLocalProvider(
                            LocalDashEditing provides (editor != null),
                            LocalDashFit provides fit,
                            LocalCardShape provides cardShape(corner, themeRadius),
                            // A picture is shaded by the card's colour, or enough for its text to read.
                            LocalCardColor provides color,
                            LocalCardImage provides image,
                            LocalCardChannel provides leaf.channel,
                            LocalCardBars provides leaf.barColors,
                            LocalCardBorder provides leaf.borderArgb?.takeIf { leaf.borderDp > 0 }?.let { CardBorder(Color(it), leaf.borderDp.dp) },
                            LocalCardArt provides (if (leaf.showArt && cardTakesArt(leaf.cardId)) leaf.artOpacity / 100f else 0f),
                            LocalCardInset provides cardInsets(corner, card.width, card.height),
                            LocalOwnCards provides ownCards,
                        ) {
                            // A strip too low for the full card (a small screen's second card) gets the compact one.
                            val compact = if (fit) card.height < 140f else strip && leaf.id != big
                            if (turns.isNotEmpty() && leaf.cardId == turns.first()) CardStack(
                                turns, turns,
                                current = { state.dashTurnCard?.takeIf { it in turns } ?: turns.first() },
                                onCurrent = { state.dashTurnCard = it },
                                seconds = state.dashRotateSeconds, modifier = Modifier.fillMaxSize(),
                            ) { id, m -> DashSlot(id, primaryMap = false, state, actions, navMap, m, compact = compact) }
                            else if (hasContent(leaf.cardId)) DashSlot(leaf.cardId, leaf.id == primaryMap, state, actions, navMap, Modifier.fillMaxSize(), compact = compact)
                            // A calendar kept on screen with nothing today: the coming week's first event, else "No events".
                            else if (leaf.cardId == DashCard.CALENDAR.id && state.laterEvents.isNotEmpty())
                                Card(Modifier.fillMaxSize()) { CalendarAgendaCard(state.laterEvents, actions::navigateTo, Modifier.fillMaxSize()) }
                            else EmptyCard(leaf.cardId, Modifier.fillMaxSize())
                        }
                        if (editor != null) EditorVeil(editor, leaf, i, card, geometry)
                    }
                }
            }
            if (editor != null) CompositionLocalProvider(LocalOwnCards provides ownCards) { EditorOverlay(editor, geometry, ox, pad) }
        }
        if (state.pickingMediaApp) {
            MediaAppPickerModal(state = state, actions = actions, modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Lays a card out at [rect] (dp) on whole pixels: each edge is rounded once, so a card's right edge
 * is the next one's left edge. With offset and size rounded apart, two cards with no gap can leave
 * a pixel between them, or overlap by one.
 */
private fun Modifier.snapTo(rect: DashRect): Modifier = layout { measurable, _ ->
    val (l, w) = snapSpan(rect.left, rect.width, density)
    val (t, h) = snapSpan(rect.top, rect.height, density)
    val placeable = measurable.measure(Constraints.fixed(w.coerceAtLeast(0), h.coerceAtLeast(0)))
    layout(placeable.width, placeable.height) { placeable.placeRelative(l, t) } // mirrored in right-to-left, as offset was
}

/** A span of [lengthDp] from [startDp], in whole pixels: (start, length), each edge rounded once. */
internal fun snapSpan(startDp: Float, lengthDp: Float, density: Float): Pair<Int, Int> {
    val start = (startDp * density).roundToInt()
    return start to ((startDp + lengthDp) * density).roundToInt() - start
}

/** One dashboard card in its slot ([modifier] sizes it); [compact] for a thin strip. */
@Composable
private fun DashSlot(
    cardId: String,
    /** The first map card: it shows the navigation app (there is one map surface); another shows a plain tile. */
    primaryMap: Boolean,
    state: CarUiState,
    actions: CarActions,
    navMap: @Composable (CarAppEntry, Modifier) -> Unit,
    modifier: Modifier,
    compact: Boolean,
) {
    when (DashCard.byId(cardId)) {
        // One of the user's cards (nothing for an id from a later version).
        null -> FaceCard.of(cardId)?.let { state.faces[it.faceId] }?.let { spec ->
            val background = !slotHasBackground()
            Card(modifier) { FaceView(spec, state, Modifier.fillMaxSize(), background) }
        }
        DashCard.MAP -> if (primaryMap) NavCard(state, actions, navMap, modifier) else Card(modifier, onClick = { state.app(state.activeNavAppId)?.let(actions::openApp) }) {
            Box(Modifier.fillMaxSize().padding(cardPadding(16.dp)), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.dash_layout_map_elsewhere), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DashCard.MEDIA -> MediaCard(state, actions, compact = compact, modifier = modifier)
        DashCard.CALENDAR -> state.nextEvents.takeIf { it.isNotEmpty() }?.let { events -> Card(modifier) { CalendarAgendaCard(events, actions::navigateTo, Modifier.fillMaxSize()) } }
        DashCard.NOTIFICATION -> state.history.firstOrNull()?.let { latest ->
            Card(modifier, onClick = { state.apps.firstOrNull { it.kind == CarAppKind.NOTIFICATIONS }?.let(actions::openApp) }) {
                LatestNotification(latest, state.drivingRestricted)
            }
        }
        DashCard.WEATHER -> state.weather?.let { weather -> Card(modifier) { WeatherCard(weather) } }
        DashCard.HOME -> if (!state.home.isEmpty) Card(modifier) {
            HomeCard(state.home, actions, compact, onOpen = { state.apps.firstOrNull { it.kind == CarAppKind.HOME }?.let(actions::openApp) })
        }
        DashCard.CAR -> {
            val obd by net.prototux.aare.obdapp.ObdApp.snapshot.collectAsState()
            if (obd.readings != null) Card(modifier, onClick = { state.apps.firstOrNull { it.kind == CarAppKind.OBD }?.let(actions::openApp) }) {
                net.prototux.aare.ui.car.obd.ObdDashCard(obd, compact)
            }
        }
        DashCard.TRIP -> TripCard(state, actions, compact, modifier)
        DashCard.CLOCK -> ClockCard(state, modifier)
        DashCard.PHONE -> PhoneCard(state, actions, modifier)
        DashCard.SPEED -> SpeedCard(CarData.state.collectAsState().value, modifier)
        DashCard.VEHICLE -> VehicleCard(CarData.state.collectAsState().value, modifier)
        DashCard.QUEUE -> QueueCard(state, actions, modifier)
        DashCard.VISUALIZER -> VisualizerCard(state, actions, modifier)
    }
}

/** True inside the layout editor: the cards are shown but not used, so they aren't knob panes. */
internal val LocalDashEditing = staticCompositionLocalOf { false }

/**
 * True on a saved layout (and in the editor), where a card can be any size: its text shrinks to
 * fit and a narrow card tightens up. False on the automatic layout, which draws the cards exactly
 * as it always has.
 */
internal val LocalDashFit = staticCompositionLocalOf { false }

/**
 * A card with nothing to show now (no event, no notification): in the layout editor, so it can be
 * moved; and on a saved layout where every card is empty, so the dashboard isn't blank.
 */
@Composable
private fun EmptyCard(cardId: String, modifier: Modifier) = Card(modifier) {
    // Some cards say why they're empty; the rest say there's nothing now.
    val message = when (cardId) {
        DashCard.VEHICLE.id -> R.string.dash_vehicle_none
        DashCard.TRIP.id -> R.string.dash_trip_none
        DashCard.QUEUE.id -> R.string.dash_queue_empty
        DashCard.CAR.id -> R.string.dash_car_none
        DashCard.CALENDAR.id -> R.string.dash_no_events
        else -> R.string.common_nothing_to_show
    }
    Column(Modifier.fillMaxSize().padding(cardPadding(12.dp)), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        FitText(cardName(cardId), MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, minSize = 12.sp)
        FitText(stringResource(message), MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, minSize = 11.sp, maxLines = 3)
    }
}

/**
 * A dashboard card. On a car with a rotary knob, whenever focus enters the card's area (a tilt,
 * a turn on a turn-only knob, or focus returning to the dashboard) the card glows for
 * [CARD_GLOW_MS] (or until the next turn or tilt), then the focus ring on the focused item—or on
 * the card itself when it's a single clickable item—stays visible. Cards with nothing focusable
 * stay non-focusable, and touch or D-pad-only head units keep the plain focus ring with no glow.
 */
@Composable
internal fun Card(modifier: Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val r = LocalCarDimens.current.cardRadius
    // On the dashboard, the card's corners as set in its layout (the theme's unless changed).
    val shape = LocalCardShape.current ?: RoundedCornerShape(r)
    val border = LocalCarTheme.current.cardBorder
    // A background of its own (the layout editor's): the theme's surfaces and text follow it (cardScheme).
    val own = LocalCardColor.current
    val image = LocalCardImage.current
    val ownBorder = LocalCardBorder.current
    val picture = remember(image) { image?.let(::BitmapPainter) }
    val editing = LocalDashEditing.current
    var focusState by remember { mutableStateOf(CardFocusState()) }
    var expiredGlowId by remember { mutableIntStateOf(0) }
    LaunchedEffect(focusState.glowId, CarFocusVisibility.keyInput, editing) {
        val id = focusState.glowId
        if (id == 0 || focusState.landedOn < 0) return@LaunchedEffect
        if (!CarFocusVisibility.keyInput || editing) { expiredGlowId = id; return@LaunchedEffect }
        delay(CARD_GLOW_MS)
        expiredGlowId = id
    }
    val savedLayout = LocalDashFit.current
    val glowing by remember(editing, savedLayout) {
        derivedStateOf {
            cardShouldGlow(
                rotary = CarFocusVisibility.rotary,
                savedLayout = savedLayout,
                keyInput = CarFocusVisibility.keyInput,
                editing = editing,
                fresh = focusState.glowId != expiredGlowId,
                landedOn = focusState.landedOn,
                knobMoves = CarFocusVisibility.knobMoves,
            )
        }
    }
    val glow by animateFloatAsState(if (glowing) 1f else 0f, tween(if (glowing) 120 else 350), label = "cardGlow")
    val color = MaterialTheme.colorScheme.primary
    CompositionLocalProvider(LocalCardGlowing provides glowing) {
        Box(
            modifier
                .onFocusChanged {
                    focusState = nextCardFocusState(
                        current = focusState,
                        hasFocus = it.hasFocus,
                        knobMoves = CarFocusVisibility.knobMoves,
                        rotary = CarFocusVisibility.rotary,
                        wrapping = RotaryAreas.wrapping,
                        editing = editing,
                    )
                }
                // Its own knob area: turning stays on the card's buttons, a tilt goes to the next card.
                .rotaryArea()
                .clip(shape)
                .let { if (picture != null) it.paint(picture, sizeToIntrinsics = false, contentScale = ContentScale.Crop) else it }
                .background(own ?: MaterialTheme.colorScheme.surfaceContainer)
                .let { if (border > 0.dp && ownBorder == null) it.border(border, MaterialTheme.colorScheme.outline, shape) else it }
                .carClickable(shape, card = true, onClick = onClick)
                .drawWithContent {
                    drawContent()
                    // Its own line, over the content and under the focus ring (half the stroke is clipped off).
                    if (ownBorder != null) drawOutline(shape.createOutline(size, layoutDirection, this), ownBorder.color, style = Stroke(ownBorder.width.toPx() * 2))
                    if (glow > 0f) {
                        val outline = shape.createOutline(size, layoutDirection, this)
                        drawOutline(outline, color.copy(alpha = 0.14f * glow))
                        // Half of the stroke is clipped off: 4 dp inside the card's edge.
                        drawOutline(outline, color.copy(alpha = glow), style = Stroke(8.dp.toPx()))
                    }
                },
        ) {
            CompositionLocalProvider(LocalCardShape provides null, LocalCardOutline provides shape, LocalCardColor provides null, LocalCardImage provides null, LocalCardBorder provides null) {
                // One branch either way, so dragging the opacity doesn't re-create the card's content.
                val scheme = MaterialTheme.colorScheme
                val cardScheme = remember(scheme, own) { own?.let { cardScheme(scheme, it) } ?: scheme }
                MaterialTheme(colorScheme = cardScheme) {
                    CompositionLocalProvider(LocalContentColor provides cardScheme.onSurface) { content() }
                }
            }
        }
    }
}

internal const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

/**
 * Resolves the configured navigation app for the Home map card:
 * 1. Explicit user selection in Settings ([configuredNav]), matching exact entry id first, then package name.
 * 2. Default behavior when unset: **Google Maps** (`standalone:com.google.android.apps.maps` first so search & explore
 *    load right inside the Home box even when not navigating, falling back to any Google Maps entry).
 * 3. Fallback when Google Maps is not installed: [lastNav], else the first available navigation app.
 */
internal fun resolveConfiguredNavApp(
    navApps: List<CarAppEntry>,
    configuredNav: String?,
    lastNav: String? = null,
): CarAppEntry? {
    if (navApps.isEmpty()) return null
    if (!configuredNav.isNullOrBlank()) {
        navApps.firstOrNull { it.id == configuredNav }?.let { return it }
        navApps.firstOrNull { it.packageName == configuredNav }?.let { return it }
    }
    navApps.firstOrNull { it.packageName == GOOGLE_MAPS_PACKAGE && it.kind == CarAppKind.STANDALONE }?.let { return it }
    navApps.firstOrNull { it.packageName == GOOGLE_MAPS_PACKAGE }?.let { return it }
    if (!lastNav.isNullOrBlank()) {
        navApps.firstOrNull { it.id == lastNav }?.let { return it }
        navApps.firstOrNull { it.packageName == lastNav }?.let { return it }
    }
    return navApps.firstOrNull { it.kind == CarAppKind.NAVIGATION || it.kind == CarAppKind.CAR_DRIVING_NAV }
        ?: navApps.firstOrNull()
}

/**
 * Resolves the standalone or projected navigation app (e.g. Google Maps) currently running live
 * turn-by-turn navigation on the phone.
 */
internal fun resolveLiveDashboardNavApp(state: CarUiState): CarAppEntry? {
    val activePkg = state.phoneGuidance?.packageName ?: state.activeStandaloneNavPkg ?: return null
    if (state.apps.any { it.kind == CarAppKind.NAVIGATION && it.packageName == activePkg }) return null
    val activeSelected = state.app(state.activeNavAppId)
    if (activeSelected != null &&
        activeSelected.packageName == activePkg &&
        (activeSelected.kind == CarAppKind.STANDALONE || activeSelected.kind == CarAppKind.CAR_DRIVING_NAV)
    ) {
        return activeSelected
    }
    return state.apps.firstOrNull { it.packageName == activePkg && it.kind == CarAppKind.STANDALONE }
        ?: state.apps.firstOrNull { it.packageName == activePkg && it.kind == CarAppKind.CAR_DRIVING_NAV }
}

/**
 * Resolves which navigation app's live map should be loaded directly inside the Home [NavCard]
 * (both while idle / not navigating and during active turn-by-turn navigation).
 */
internal fun resolveDashboardMapApp(state: CarUiState): CarAppEntry? {
    val floatingPkg = state.activeFloatingBubblePkg
    state.app(state.activeNavAppId)?.takeIf { it.isNavigation && it.packageName != floatingPkg }?.let { return it }
    resolveLiveDashboardNavApp(state)?.takeIf { it.packageName != floatingPkg }?.let { return it }
    val candidates = state.apps.filter { it.isNavigation && it.packageName != floatingPkg }
    if (candidates.isNotEmpty()) {
        return resolveConfiguredNavApp(candidates, configuredNav = null)
    }
    return resolveConfiguredNavApp(state.apps.filter { it.isNavigation }, configuredNav = null)
}

/**
 * Minimalist wrapper for embedding a live standalone navigation map inside Dashboard [NavCard]
 * with a small, translucent corner button to expand full screen (Project Rule #2).
 */
@Composable
internal fun DashboardLiveNavBox(
    onExpandFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier) {
        content()
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f))
                .carClickable(CircleShape, onClick = onExpandFullScreen),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = stringResource(R.string.nav_expand_fullscreen),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun NavCard(state: CarUiState, actions: CarActions, navMap: @Composable (CarAppEntry, Modifier) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val nav = resolveDashboardMapApp(state)
    val guidance = state.phoneGuidance
    val isStandaloneOrDrivingNav = nav != null && (nav.kind == CarAppKind.STANDALONE || nav.kind == CarAppKind.CAR_DRIVING_NAV)
    val canHostStandalone = net.prototux.aare.launch.AppLauncher.available(context)
    Card(modifier) {
        if (nav != null && (!isStandaloneOrDrivingNav || canHostStandalone)) {
            navMap(nav, Modifier.fillMaxSize())
        } else if (guidance != null) {
            GuidanceCard(guidance)
        } else if (nav != null) {
            StandaloneNavCard(nav, state, actions, showStandaloneBadge = !state.allPhoneAppsNativeUi)
        } else {
            val navApps = state.apps.filter { it.isNavigation }
            Column(Modifier.fillMaxSize().padding(cardPadding(28.dp)), verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.Map, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(16.dp))
                Text(if (navApps.isEmpty()) stringResource(R.string.nav_dashboard_no_app_title) else stringResource(R.string.nav_dashboard_where_to), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (navApps.isEmpty()) stringResource(R.string.nav_dashboard_install_hint) else stringResource(R.string.nav_dashboard_choose_app),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    navApps.take(4).forEach { app -> AppChip(app, showStandaloneBadge = !state.allPhoneAppsNativeUi) { actions.openApp(app) } }
                }
            }
        }
    }
}

@Composable
private fun StandaloneNavCard(
    nav: CarAppEntry,
    state: CarUiState,
    actions: CarActions,
    showStandaloneBadge: Boolean = false,
) {
    val siblingNavApps = remember(state.apps, nav.id) {
        listOf(nav) + state.apps.filter { it.isNavigation && it.id != nav.id }.take(2)
    }
    Column(
        Modifier
            .fillMaxSize()
            .carClickable(RoundedCornerShape(LocalCarDimens.current.cardRadius)) { actions.openApp(nav) }
            .padding(cardPadding(28.dp)),
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.Map, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.nav_dashboard_where_to), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.nav_dashboard_standalone_hint, nav.label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            siblingNavApps.forEach { app ->
                AppChip(app, showStandaloneBadge = showStandaloneBadge) { actions.openApp(app) }
            }
        }
    }
}

/** Directions from a navigation app running on the phone (Google Maps, Waze…), from its notification. */
@Composable
private fun GuidanceCard(g: PhoneGuidance) {
    Column(Modifier.fillMaxSize().padding(cardPadding(28.dp)), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            g.arrow?.let { arrow ->
                Image(arrow.asImageBitmap(), null, Modifier.size(112.dp),
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface, BlendMode.SrcIn))
                Spacer(Modifier.width(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(g.primary, style = MaterialTheme.typography.displaySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (g.secondary.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(g.secondary, style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (g.detail.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(g.detail, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.nav_guidance_on_phone, g.appLabel), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AppChip(app: CarAppEntry, showStandaloneBadge: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.height(64.dp).clip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.secondaryContainer)
            .carClickable(MaterialTheme.shapes.extraLarge, onClick = onClick).padding(start = 10.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app, 44, showStandaloneBadge = showStandaloneBadge)
        Spacer(Modifier.width(12.dp))
        Text(app.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
internal fun AndroidAutoCornerBadge(badgeSize: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .border((badgeSize * 0.08f).coerceAtLeast(1.dp), MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.DirectionsCar,
            contentDescription = stringResource(R.string.app_badge_android_auto),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(badgeSize * 0.64f),
        )
    }
}

@Composable
internal fun PinnedCornerBadge(badgeSize: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f))
            .border((badgeSize * 0.08f).coerceAtLeast(1.dp), MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.PushPin,
            contentDescription = stringResource(R.string.app_pinned_badge),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(badgeSize * 0.62f),
        )
    }
}

@Composable
internal fun CreateSplitShortcutButton(
    active: Boolean,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (active) scheme.primary else scheme.surfaceContainerHigh
    val fg = if (active) scheme.onPrimary else scheme.onSurfaceVariant
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .carClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.VerticalSplit,
            contentDescription = stringResource(R.string.split_shortcut_create_title),
            tint = fg,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * In-car 2-step modal allowing the driver to create a 1-tap split-screen shortcut from any 2 apps
 * (phone apps or Android Auto apps), or remove existing shortcuts cleanly.
 */
@Composable
internal fun CreateSplitShortcutModal(
    state: CarUiState,
    actions: CarActions,
    modifier: Modifier = Modifier,
) {
    var firstApp by remember { mutableStateOf<CarAppEntry?>(null) }
    var openImmediately by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var keyboardWanted by remember { mutableStateOf(false) }
    val keyboard = keyboardWanted && !state.drivingRestricted
    LaunchedEffect(state.drivingRestricted) { if (state.drivingRestricted) keyboardWanted = false }

    val existingShortcuts = remember(state.launcherApps) {
        state.launcherApps.filter { it.kind == CarAppKind.SPLIT_PAIR }
    }
    val singleApps = remember(state.launcherApps, firstApp) {
        state.launcherApps.filter { app ->
            app.kind != CarAppKind.EXIT &&
                app.kind != CarAppKind.SPLIT_PAIR &&
                canOpenBeside(app.kind) &&
                (firstApp == null || app.id != firstApp?.id)
        }
    }
    val candidates = remember(singleApps, query) { filterLauncherApps(singleApps, query) }

    Box(
        modifier
            .background(Color.Black.copy(alpha = 0.54f))
            .carClickable(RoundedCornerShape(0.dp)) { actions.toggleCreateSplitShortcutModal() }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(LocalCarDimens.current.cardRadius))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(LocalCarDimens.current.cardRadius))
                .carClickable(RoundedCornerShape(LocalCarDimens.current.cardRadius)) { /* consume taps inside modal */ }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Row 1: Fixed-height aligned header bar (Back/Icon + Single-line Title + Open-Now pill + Close)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (firstApp != null) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .carClickable(CircleShape) {
                                firstApp = null
                                query = ""
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerticalSplit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (firstApp == null) R.string.split_shortcut_pick_first
                        else R.string.split_shortcut_pick_second,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                // Toggle whether tapping the 2nd app opens the pair immediately after saving
                val openToggleShape = CircleShape
                Row(
                    Modifier
                        .height(36.dp)
                        .clip(openToggleShape)
                        .background(
                            if (openImmediately) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                        .carClickable(openToggleShape) { openImmediately = !openImmediately }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (openImmediately) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (openImmediately) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.split_shortcut_open_now_toggle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp),
                    )
                }

                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .carClickable(CircleShape) { actions.toggleCreateSplitShortcutModal() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Row 2: Dedicated Search + Selected 1st App Bar (never squashes search field or wraps text)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                firstApp?.let { chosen1 ->
                    Row(
                        Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .carClickable(CircleShape) { firstApp = null }
                            .padding(start = 8.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppIcon(chosen1, 24, showStandaloneBadge = !state.allPhoneAppsNativeUi, showPinnedBadge = false)
                        Text(
                            text = chosen1.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 140.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.common_clear),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                CarTextField(
                    value = query,
                    hint = stringResource(R.string.launcher_search_hint),
                    editing = keyboard,
                    onFocus = { if (!state.drivingRestricted) keyboardWanted = true },
                    onClear = { query = "" },
                    modifier = Modifier.weight(1f),
                    leadingIcon = Icons.Rounded.Search,
                    compact = true,
                )
            }

            // Existing saved shortcuts quick strip (tap to launch immediately, tap × to delete)
            if (firstApp == null && existingShortcuts.isNotEmpty() && !keyboard) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().height(42.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    existingShortcuts.forEach { sc ->
                        Row(
                            Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .carClickable(CircleShape) {
                                    actions.toggleCreateSplitShortcutModal()
                                    actions.openApp(sc)
                                }
                                .padding(start = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AppIcon(sc, 26, showStandaloneBadge = false, showPinnedBadge = false)
                            Text(
                                text = sc.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 170.dp),
                            )
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .carClickable(CircleShape) { actions.deleteSplitShortcut(sc) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.common_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (keyboard) {
                Spacer(Modifier.height(6.dp))
                val sink = remember {
                    object : KeyboardSink {
                        override fun type(text: String) { query += text }
                        override fun backspace() { if (query.isNotEmpty()) query = query.dropLast(1) }
                        override fun submit() { keyboardWanted = false }
                        override fun hide() { keyboardWanted = false }
                    }
                }
                CarKeyboard(KeyboardMode.Text, sink, Icons.Rounded.Search, keyHeight = 36.dp)
            }

            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (candidates.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.common_no_items),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
                items(candidates, key = { it.id }) { app ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .carClickable(MaterialTheme.shapes.medium) {
                                val chosen1 = firstApp
                                if (chosen1 == null) {
                                    firstApp = app
                                    query = ""
                                } else {
                                    actions.createSplitShortcut(chosen1, app, openNow = openImmediately)
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AppIcon(app, 52, showStandaloneBadge = !state.allPhoneAppsNativeUi, showPinnedBadge = false)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PinModeToggleButton(
    active: Boolean,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (active) scheme.primary else scheme.surfaceContainerHigh
    val fg = if (active) scheme.onPrimary else scheme.onSurfaceVariant
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .carClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.PushPin,
            contentDescription = stringResource(R.string.app_pin_mode_toggle),
            tint = fg,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun AppIcon(app: CarAppEntry, sizeDp: Int, showStandaloneBadge: Boolean = true, showPinnedBadge: Boolean = true) {
    Box {
        if (app.icon != null) {
            Image(app.icon.asImageBitmap(), app.label, Modifier.size(sizeDp.dp).clip(LocalCarTheme.current.appIcon), colorFilter = appIconFilter())
        } else {
            Box(Modifier.size(sizeDp.dp).clip(LocalCarTheme.current.appIcon).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Text(app.label.take(1), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        if (showPinnedBadge && app.isPinned) {
            PinnedCornerBadge((sizeDp * 0.30f).dp.coerceAtLeast(14.dp), Modifier.align(Alignment.TopStart))
        }
        if (app.showAndroidAutoBadge) {
            AndroidAutoCornerBadge((sizeDp * 0.36f).dp, Modifier.align(Alignment.BottomEnd))
        } else if (app.kind == CarAppKind.SPLIT_PAIR) {
            SplitShortcutCornerBadge((sizeDp * 0.36f).dp, Modifier.align(Alignment.BottomEnd))
        } else if (showStandaloneBadge && app.kind == CarAppKind.STANDALONE) {
            Box(
                Modifier.align(Alignment.BottomEnd).size((sizeDp * 0.36f).dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary)
                    .border((sizeDp * 0.03f).dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Smartphone, stringResource(R.string.standalone_not_native),
                    tint = MaterialTheme.colorScheme.onTertiary, modifier = Modifier.size((sizeDp * 0.22f).dp))
            }
        }
    }
}

private val MEDIA_HINT_KEYWORDS = listOf(
    "music", "spotify", "youtube", "zing", "mp3", "nhaccuatui", "soundcloud",
    "tidal", "deezer", "pandora", "vlc", "podcast", "audible", "radio", "tunein",
    "bilibili", "tiktok", "netflix", "plex", "jellyfin", "symfonium", "poweramp",
    "musicolet", "aimp", "foobar", "newpipe", "revanced", "pipepipe", "metrolist",
    "simpmusic", "vimusic", "riplay", "outertune", "harmony", "audio", "player",
)

private val NON_MEDIA_BUILTIN_KINDS = setOf(
    CarAppKind.EXIT,
    CarAppKind.SPLIT_PAIR,
    CarAppKind.SETTINGS,
    CarAppKind.NOTIFICATIONS,
    CarAppKind.PHONE,
    CarAppKind.PHONE_SCREEN,
    CarAppKind.CAR_DATA,
    CarAppKind.VIDEOS,
    CarAppKind.OBD,
    CarAppKind.HOME,
    CarAppKind.NAVIGATION,
    CarAppKind.CAR_DRIVING_NAV,
    CarAppKind.MESSAGING,
)

internal fun resolveDisplayedMediaState(state: CarUiState): Pair<CarAppEntry?, NowPlaying?> {
    val np = state.nowPlaying
    val active = state.app(state.activeMediaAppId)
    if (np != null && np.playing) {
        val playingApp = active?.takeIf { it.packageName == state.app(np.appId)?.packageName }
            ?: state.app(np.appId)
            ?: active
        return playingApp to np
    }
    if (active != null) {
        val npPkg = state.app(np?.appId)?.packageName
        val matchingNp = np?.takeIf { npPkg == null || npPkg == active.packageName }
        return active to matchingNp
    }
    return state.app(np?.appId) to np
}

internal fun resolveMediaPickerApps(apps: List<CarAppEntry>): List<CarAppEntry> {
    val mediaPackages = apps.filter { it.kind == CarAppKind.MEDIA }.mapTo(HashSet()) { it.packageName }
    return apps
        .filter { it.kind !in NON_MEDIA_BUILTIN_KINDS && !(it.kind == CarAppKind.STANDALONE && it.isNavigation) }
        .sortedWith(
            compareBy<CarAppEntry> { app ->
                val isMediaLike = app.kind == CarAppKind.MEDIA ||
                    app.packageName in mediaPackages ||
                    MEDIA_HINT_KEYWORDS.any { kw ->
                        app.packageName.contains(kw, ignoreCase = true) || app.label.contains(kw, ignoreCase = true)
                    }
                if (isMediaLike) 0 else 1
            },
        )
}

/** What the host draws behind the dashboard's media card (the visualizer), or null for nothing. */
val LocalMediaCardBackdrop = staticCompositionLocalOf<(@Composable (modifier: Modifier) -> Unit)?> { null }

@Composable
private fun MediaCard(state: CarUiState, actions: CarActions, compact: Boolean, modifier: Modifier) {
    val (media, np) = resolveDisplayedMediaState(state)
    Card(modifier, onClick = { media?.let(actions::openApp) ?: actions.toggleMediaAppPicker() }) { BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = LocalDashFit.current && !compact && maxWidth < 280.dp
        val pad = cardPad(if (narrow) 14.dp else 24.dp)
        val touch = LocalCarDimens.current.touchTarget
        val skips = !LocalDashFit.current || mediaSkipsFit(maxWidth - pad * 2, touch)
        if (np?.art != null && !compact) {
            Image(np.art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.35f)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.surfaceContainer))))
        }
        // Behind the text and buttons: the lower half of a full card, the whole of a compact one.
        LocalMediaCardBackdrop.current?.let { backdrop ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                backdrop(if (compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth().fillMaxHeight(0.5f))
            }
        }
        val content: @Composable () -> Unit = {
            if (np != null) {
                CardText(np.title, MaterialTheme.typography.titleMedium, minSize = 12.sp)
                CardText(np.subtitle, MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, minSize = 11.sp)
            } else {
                CardText(media?.label ?: stringResource(R.string.media_fallback_label), MaterialTheme.typography.titleMedium, minSize = 12.sp, ellipsis = false)
                CardText(stringResource(R.string.media_nothing_playing), MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, minSize = 11.sp, ellipsis = false)
            }
        }
        if (compact) {
            Row(Modifier.fillMaxSize().padding(cardPadding(14.dp, 0.dp)), verticalAlignment = Alignment.CenterVertically) {
                Art(np, 76)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { content() }
                Spacer(Modifier.width(6.dp))
                MediaAppSwitcherPill(
                    media = media,
                    compactOnlyIcon = true,
                    showStandaloneBadge = !state.allPhoneAppsNativeUi,
                    onClick = actions::toggleMediaAppPicker,
                )
                Spacer(Modifier.width(4.dp))
                MediaButtons(np, actions)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(pad)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Art(np, if (narrow) 56 else 72)
                    Spacer(Modifier.weight(1f))
                    MediaAppSwitcherPill(
                        media = media,
                        compactOnlyIcon = narrow,
                        showStandaloneBadge = !state.allPhoneAppsNativeUi,
                        onClick = actions::toggleMediaAppPicker,
                    )
                }
                Spacer(Modifier.weight(1f))
                content()
                Spacer(Modifier.height(if (narrow) 8.dp else 12.dp))
                if (np != null && np.durationMs > 0) {
                    var now by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
                    LaunchedEffect(np.playing, np.updatedAtMs) {
                        now = android.os.SystemClock.elapsedRealtime()
                        while (np.playing) {
                            delay(500)
                            now = android.os.SystemClock.elapsedRealtime()
                        }
                    }
                    LinearProgressIndicator(
                        progress = { mediaProgress(np.positionMs, np.durationMs, np.playing, np.updatedAtMs, now) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    )
                    Spacer(Modifier.height(if (narrow) 8.dp else 12.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { MediaButtons(np, actions, skips = skips) }
            }
        }
    } }
}

/**
 * Minimalist corner pill on [MediaCard] allowing the driver to proactively pick or switch which
 * media/music app is displayed on the card (Project Rule #2).
 */
@Composable
private fun MediaAppSwitcherPill(
    media: CarAppEntry?,
    compactOnlyIcon: Boolean,
    showStandaloneBadge: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.media_change_app)
    if (compactOnlyIcon) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.82f))
                .carClickable(CircleShape, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (media != null) {
                AppIcon(media, 24, showStandaloneBadge = showStandaloneBadge, showPinnedBadge = false)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        return
    }
    Row(
        Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.82f))
            .carClickable(CircleShape, onClick = onClick)
            .padding(start = if (media != null) 7.dp else 12.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (media != null) {
            AppIcon(media, 24, showStandaloneBadge = showStandaloneBadge, showPinnedBadge = false)
            Text(
                text = media.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 112.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun MediaAppPickerModal(
    state: CarUiState,
    actions: CarActions,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var keyboardWanted by remember { mutableStateOf(false) }
    val keyboard = keyboardWanted && !state.drivingRestricted
    LaunchedEffect(state.drivingRestricted) { if (state.drivingRestricted) keyboardWanted = false }

    val baseCandidates = remember(state.launcherApps) { resolveMediaPickerApps(state.launcherApps) }
    val candidates = remember(baseCandidates, query) { filterLauncherApps(baseCandidates, query) }
    val activeId = state.activeMediaAppId

    Box(
        modifier
            .background(Color.Black.copy(alpha = 0.52f))
            .carClickable(RoundedCornerShape(0.dp)) { actions.toggleMediaAppPicker() }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(LocalCarDimens.current.cardRadius))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(LocalCarDimens.current.cardRadius))
                .carClickable(RoundedCornerShape(LocalCarDimens.current.cardRadius)) { /* consume inside taps */ }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.media_pick_app_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CarTextField(
                    value = query,
                    hint = stringResource(R.string.launcher_search_hint),
                    editing = keyboard,
                    onFocus = { if (!state.drivingRestricted) keyboardWanted = true },
                    onClear = { query = "" },
                    modifier = Modifier.weight(1f),
                    leadingIcon = Icons.Rounded.Search,
                    compact = true,
                )
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .carClickable(CircleShape) { actions.toggleMediaAppPicker() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.common_dismiss),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (keyboard) {
                Spacer(Modifier.height(6.dp))
                val sink = remember {
                    object : KeyboardSink {
                        override fun type(text: String) { query += text }
                        override fun backspace() { if (query.isNotEmpty()) query = query.dropLast(1) }
                        override fun submit() { keyboardWanted = false }
                        override fun hide() { keyboardWanted = false }
                    }
                }
                CarKeyboard(KeyboardMode.Text, sink, Icons.Rounded.Search)
            }
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (candidates.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.common_no_items),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
                items(candidates, key = { it.id }) { app ->
                    val isSelected = app.id == activeId
                    Column(
                        Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else Color.Transparent,
                            )
                            .let {
                                if (isSelected) it.border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                                else it
                            }
                            .carClickable(MaterialTheme.shapes.medium) { actions.selectMediaApp(app) }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppIcon(app, 54, showStandaloneBadge = !state.allPhoneAppsNativeUi)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Art(np: NowPlaying?, sizeDp: Int) {
    val shape = MaterialTheme.shapes.small
    if (np?.art != null) {
        Image(np.art.asImageBitmap(), null, Modifier.size(sizeDp.dp).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(sizeDp.dp).clip(shape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size((sizeDp / 2).dp))
        }
    }
}

@Composable
private fun MediaButtons(np: NowPlaying?, actions: CarActions, skips: Boolean = true) {
    if (skips) RoundIcon(Icons.Rounded.SkipPrevious, stringResource(R.string.media_action_previous), filled = false) { actions.mediaPrevious() }
    RoundIcon(if (np?.playing == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(R.string.media_action_play_pause), filled = true) { actions.mediaPlayPause() }
    if (skips) RoundIcon(Icons.Rounded.SkipNext, stringResource(R.string.media_action_next), filled = false) { actions.mediaNext() }
}

/** Whether previous, play/pause and next all fit across [width] at full touch size [touch]; else only play/pause shows. */
internal fun mediaSkipsFit(width: Dp, touch: Dp): Boolean = width >= touch * 3

@Composable
fun RoundIcon(
    icon: ImageVector,
    label: String,
    filled: Boolean,
    size: Dp = LocalCarDimens.current.touchTarget,
    iconSize: Dp = run {
        val d = LocalCarDimens.current
        if (size >= d.touchTarget) d.iconSize else d.iconSize * (size / d.touchTarget)
    },
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    onClick: () -> Unit,
) {
    val bg = if (filled) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier.size(size).clip(CircleShape).background(bg).carClickable(
            shape = CircleShape,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = fg, modifier = Modifier.size(iconSize))
    }
}

// ---------------------------------------------------------------- launcher

internal fun normalizeForAppSearch(text: String): String {
    val decomposed = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
    val sb = StringBuilder(decomposed.length)
    for (ch in decomposed) {
        if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
        sb.append(
            when (ch) {
                'đ', 'Đ' -> 'd'
                else -> ch.lowercaseChar()
            },
        )
    }
    return sb.toString()
}

/** True when [label] or [packageName] matches [query] (case-insensitive and diacritic-insensitive). */
internal fun matchesAppSearch(label: String, packageName: String, query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true
    val normQuery = normalizeForAppSearch(trimmed)
    return label.contains(trimmed, ignoreCase = true) ||
        normalizeForAppSearch(label).contains(normQuery) ||
        packageName.contains(normQuery, ignoreCase = true)
}

/**
 * Filters apps by [query]: case-insensitive and accent/diacritic-insensitive (so typing "ban do"
 * on the car's ASCII keyboard matches "Bản đồ"), falling back to package-name matching too.
 */
internal fun filterLauncherApps(apps: List<CarAppEntry>, query: String): List<CarAppEntry> {
    if (query.isBlank()) return apps
    return apps.filter { app -> matchesAppSearch(app.label, app.packageName, query) }
}

@Composable
internal fun Launcher(state: CarUiState, actions: CarActions, modifier: Modifier) {
    var query by remember { mutableStateOf("") }
    var keyboardWanted by remember { mutableStateOf(false) }
    var pinEditMode by remember { mutableStateOf(false) }
    val keyboard = keyboardWanted && !state.drivingRestricted
    // The keyboard is parked-only, like every other car keyboard (SearchTemplateView): driving
    // starting mid-search hides it, but the typed filter stays so results don't jump as it closes.
    LaunchedEffect(state.drivingRestricted) { if (state.drivingRestricted) keyboardWanted = false }
    val apps = filterLauncherApps(state.launcherApps, query)
    Box(modifier) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CarTextField(
                    value = query,
                    hint = stringResource(R.string.launcher_search_hint),
                    editing = keyboard,
                    onFocus = { if (!state.drivingRestricted) keyboardWanted = true },
                    onClear = { query = "" },
                    modifier = Modifier.weight(1f),
                    leadingIcon = Icons.Rounded.Search,
                )
                if (state.splitScreenSetting) {
                    CreateSplitShortcutButton(
                        active = state.creatingSplitShortcut,
                        size = 48.dp,
                        iconSize = 22.dp,
                        onClick = actions::toggleCreateSplitShortcutModal,
                    )
                }
                PinModeToggleButton(
                    active = pinEditMode,
                    size = 48.dp,
                    iconSize = 22.dp,
                    onClick = { pinEditMode = !pinEditMode },
                )
            }
            if (keyboard) {
                val sink = remember {
                    object : KeyboardSink {
                        override fun type(text: String) { query += text }
                        override fun backspace() { if (query.isNotEmpty()) query = query.dropLast(1) }
                        override fun submit() { keyboardWanted = false }
                        override fun hide() { keyboardWanted = false }
                    }
                }
                CarKeyboard(KeyboardMode.Text, sink, Icons.Rounded.Search)
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (apps.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.common_no_items), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Already in the user's order with pinned apps first (CarRuntime.applyApps).
                items(apps, key = { it.id }) { app ->
                    val canSplitFromLauncher = !pinEditMode &&
                        state.splitScreenSetting &&
                        state.lastPrimaryBeforeLauncher != null &&
                        state.lastPrimaryBeforeLauncher != app.id &&
                        canOpenBeside(app.kind)
                    val canLongPressPin = app.kind != CarAppKind.EXIT && !canSplitFromLauncher
                    val pinActionLabel = stringResource(if (app.isPinned) R.string.app_unpin else R.string.app_pin_to_top)
                    Column(
                        Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .carClickable(
                                shape = MaterialTheme.shapes.medium,
                                onLongClick = when {
                                    canSplitFromLauncher -> ({ actions.openBeside(app) })
                                    canLongPressPin -> ({ actions.togglePinApp(app) })
                                    else -> null
                                },
                                onLongClickLabel = if (canSplitFromLauncher) stringResource(R.string.car_split_open_beside) else pinActionLabel,
                            ) {
                                if (pinEditMode && app.kind != CarAppKind.EXIT) {
                                    actions.togglePinApp(app)
                                } else {
                                    actions.openApp(app)
                                }
                            }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box {
                            AppIcon(app, 80, showStandaloneBadge = !state.allPhoneAppsNativeUi)
                            if (pinEditMode && app.kind == CarAppKind.SPLIT_PAIR) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .carClickable(CircleShape) { actions.deleteSplitShortcut(app) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.common_clear),
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(app.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (state.creatingSplitShortcut) {
            CreateSplitShortcutModal(state = state, actions = actions, modifier = Modifier.fillMaxSize())
        }
    }
}

// ---------------------------------------------------------------- notices

/** How long a banner stays: on a touch screen, and on a car with a knob (it stays while focused). */
private const val NOTICE_MS = 8_000L
private const val NOTICE_KNOB_MS = 15_000L

/** How long focus may be nowhere (an app swapping its items) before it's put back into the content. */
private const val FOCUS_LOST_GRACE_MS = 150L

@Composable
internal fun NoticeOverlay(state: CarUiState, actions: CarActions, modifier: Modifier) {
    val notice = state.notices.firstOrNull() ?: return
    // On a car with a knob it stays while the knob is on it (to reach "Read aloud"), and longer:
    // getting to a banner takes a tilt and a turn or two, more than a glance and a tap. Other cars
    // keep today's timing.
    var focused by remember(notice.key) { mutableStateOf(false) }
    val knob = CarFocusVisibility.rotary
    val held = focused && knob
    LaunchedEffect(notice.key, held) {
        if (held) return@LaunchedEffect
        delay(if (knob) NOTICE_KNOB_MS else NOTICE_MS)
        actions.dismissNotice(notice)
    }
    Row(
        // Floats over the screen like the call strip; a knob tilt up goes straight to it from anywhere.
        modifier.padding(16.dp).fillMaxWidth(0.6f).onFocusChanged { focused = it.hasFocus }
            .clip(MaterialTheme.shapes.large).rotaryArea(floating = true, upFirst = true)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .carClickable(MaterialTheme.shapes.large, onClick = notice.open?.let { open -> { open(); actions.dismissNotice(notice) } }).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (notice.icon != null) {
            Image(notice.icon.asImageBitmap(), null, Modifier.size(56.dp).aspectRatio(1f).clip(CircleShape))
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(notice.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // While driving a message shows who wrote, not what: it can be read aloud instead.
            Text(if (state.drivingRestricted && notice.message) stringResource(R.string.notif_new_message_placeholder) else notice.text,
                style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        notice.actions.forEachIndexed { i, (label, run) ->
            val button = Modifier.clip(MaterialTheme.shapes.medium).carClickable(MaterialTheme.shapes.medium) { run(); actions.dismissNotice(notice) }.padding(16.dp)
            val icon = notice.actionIcons.getOrNull(i)
            if (icon != null) Image(icon, null, button.size(32.dp))
            else Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = button)
        }
        RoundIcon(Icons.Rounded.Close, stringResource(R.string.common_dismiss), filled = false) { actions.dismissNotice(notice) }
    }
}
