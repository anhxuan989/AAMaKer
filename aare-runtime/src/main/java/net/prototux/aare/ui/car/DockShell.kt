package net.prototux.aare.ui.car

import net.prototux.aare.ui.theme.OverMap
import net.prototux.aare.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HorizontalSplit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.prototux.aare.host.templates.CarKeyboard
import net.prototux.aare.host.templates.CarTextField
import net.prototux.aare.host.templates.KeyboardMode
import net.prototux.aare.host.templates.KeyboardSink
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.prototux.aare.ui.theme.carBackdrop
import net.prototux.aare.ui.theme.CarTheme
import net.prototux.aare.ui.theme.LocalCarTheme
import net.prototux.aare.ui.theme.appIconFilter

/**
 * The dock layout, like CarPlay's: a dock on the driver's side with the time, three apps, voice and
 * the home button; a home screen of app icons in pages; the dashboard. The theme gives the colours
 * and shapes; the dock and the home screen stay in night colours, as CarPlay's do.
 */
@Composable
internal fun DockShell(
    state: CarUiState,
    actions: CarActions,
    appContent: @Composable (CarAppEntry, Modifier) -> Unit,
    navMap: @Composable (CarAppEntry, Modifier) -> Unit,
    floatingBubbleContent: @Composable (Modifier) -> Unit = {},
    overlay: @Composable (Modifier) -> Unit,
    /** Insets the UI into the head unit's visible area (the codec frame minus its margins). */
    modifier: Modifier = Modifier,
) {
    // A Surface, not a background: it also sets the content colour, which text without its own
    // colour (song titles, events) takes. Without it that text is black, unreadable at night.
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize().carBackdrop()) {
        BoxWithConstraints(Modifier.fillMaxSize().then(modifier)) {
            val content: @Composable (Modifier) -> Unit = { modifier ->
                Box(modifier.rotaryArea()) {
                    when (state.screen) {
                        CarScreen.Dashboard -> Dashboard(state, actions, navMap, Modifier.fillMaxSize(), 6.dp)
                        CarScreen.Launcher -> Home(state, actions)
                        is CarScreen.App -> AppWorkspace(
                            state = state,
                            actions = actions,
                            appContent = appContent,
                            fallback = { Home(state, actions) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    floatingBubbleContent(Modifier.fillMaxSize())
                }
            }
            val portrait = maxHeight > maxWidth
            if (state.barHideable) {
                // The dock hidden behind its button (a setting): the content takes the whole screen.
                content(Modifier.fillMaxSize())
                val side = when { portrait -> Alignment.BottomCenter; state.driverOnRight -> Alignment.CenterEnd; else -> Alignment.CenterStart }
                HiddenBar(state, actions, DpSize(maxWidth, maxHeight), barButtonDefaultX(portrait, state.driverOnRight), side) {
                    Dock(state, actions, horizontal = portrait)
                }
            } else if (portrait) {
                // Portrait screens: the dock along the bottom, as in CarPlay on tall screens.
                Column(Modifier.fillMaxSize()) {
                    content(Modifier.weight(1f).fillMaxWidth())
                    Dock(state, actions, horizontal = true)
                }
            } else {
                Row(Modifier.fillMaxSize()) {
                    if (!state.driverOnRight) Dock(state, actions)
                    content(Modifier.weight(1f).fillMaxHeight())
                    if (state.driverOnRight) Dock(state, actions)
                }
            }
            OverMap { DashLayoutPicker(state, actions) }
            overlay(Modifier.align(Alignment.BottomCenter))
            OverMap { NoticeOverlay(state, actions, Modifier.align(Alignment.TopCenter)) }
            CallOverlay(state, actions, Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun Dock(state: CarUiState, actions: CarActions, horizontal: Boolean = false) = CarTheme(night = true) {
    val nav = state.app(state.activeNavAppId) ?: state.apps.firstOrNull { it.isNavigation }
    val media = state.app(state.activeMediaAppId) ?: state.apps.firstOrNull { it.kind == CarAppKind.MEDIA }
    val phone = state.apps.firstOrNull { it.kind == CarAppKind.PHONE }
    val fixed = listOfNotNull(nav, media, phone)
    val fixedIds = fixed.mapTo(HashSet()) { it.id }
    val userPinned = state.apps.filter { it.isPinned && it.id !in fixedIds && it.kind != CarAppKind.EXIT }
    val pinnedAndFixedIds = fixedIds + userPinned.mapTo(HashSet()) { it.id }
    val recents = state.recentAppIds.filter { it !in pinnedAndFixedIds }.mapNotNull(state::app).take(6)
    val dockApps = fixed + userPinned + recents
    val activeSplitPair = resolveActiveSplitPair(state)
    val isSplitForeground = state.screen is CarScreen.App && state.secondaryAppId != null
    val dockItems = buildMergedDockItems(dockApps, activeSplitPair, isSplitForeground)
    fun isAppActive(app: CarAppEntry) = state.screen == CarScreen.App(app.id) || state.secondaryAppId == app.id
    fun beside(app: CarAppEntry): (() -> Unit)? {
        val primaryId = (state.screen as? CarScreen.App)?.appId ?: return null
        if (!state.splitScreenSetting || app.id == primaryId || !canOpenBeside(app.kind)) return null
        return { actions.openBeside(app) }
    }
    val renderDockItem: @Composable (DockDisplayItem) -> Unit = { item ->
        when (item) {
            is DockDisplayItem.Single -> {
                val app = item.app
                DockIcon(app, 56, selected = isAppActive(app), onLongClick = beside(app)) { actions.openApp(app) }
            }
            is DockDisplayItem.SplitPair -> {
                DockSplitPairIcon(
                    first = item.first,
                    second = item.second,
                    sizeDp = 56,
                    selected = item.selected,
                    onLongClick = if (isSplitForeground) ({ actions.swapSplitPanes() }) else null,
                ) {
                    if (isSplitForeground) actions.toggleSplitPicker()
                    else actions.openSplitPair(item.first, item.second)
                }
            }
        }
    }

    val ctrlSize = 44.dp
    val ctrlIconSize = 22.dp
    val backButton: @Composable () -> Unit = {
        if (state.screen != CarScreen.Dashboard) {
            Box(
                Modifier.size(ctrlSize).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)
                    .carClickable(CircleShape) { actions.goBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back), tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(ctrlIconSize))
            }
        }
    }
    val voice: @Composable () -> Unit = {
        val scheme = MaterialTheme.colorScheme
        val stop = state.voiceButtonIsStop
        Box(Modifier.size(ctrlSize).clip(CircleShape).background(when { stop -> scheme.error; state.listening -> scheme.primary; else -> scheme.secondaryContainer })
            .carClickable(CircleShape) { actions.assistant() }, contentAlignment = Alignment.Center) {
            if (stop) Icon(Icons.Rounded.Stop, stringResource(R.string.assistant_stop), tint = scheme.onError, modifier = Modifier.size(ctrlIconSize))
            else Icon(Icons.Rounded.Mic, stringResource(R.string.assistant_mic_label), tint = if (state.listening) scheme.onPrimary else scheme.onSecondaryContainer, modifier = Modifier.size(ctrlIconSize))
        }
    }
    // Merged Home & App List button:
    // - On Home (Dashboard): shows App List button -> opens Launcher; long-press opens layout picker when saved layouts exist
    // - On App List (Launcher) or inside an App: shows Home button -> returns to Home (Dashboard); long-press inside an App opens App List directly
    val homeOrAppsButton: @Composable () -> Unit = {
        val onHome = state.screen == CarScreen.Dashboard
        val shape = LocalCarTheme.current.appIcon
        val longClickAction: (() -> Unit)? = when {
            state.screen is CarScreen.App -> ({ actions.openLauncher() })
            state.canPickDashLayout() -> ({ state.openLayoutPicker(actions) })
            else -> null
        }
        Box(
            Modifier.size(ctrlSize).clip(shape).background(MaterialTheme.colorScheme.secondaryContainer)
                .carClickable(
                    shape = shape,
                    onLongClick = longClickAction,
                    onLongClickLabel = if (state.screen is CarScreen.App) stringResource(R.string.dash_menu_apps) else null,
                ) {
                    if (onHome) actions.openLauncher() else actions.goHome()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (onHome) Icons.Rounded.Apps else Icons.Rounded.Home,
                contentDescription = stringResource(if (onHome) R.string.dash_menu_apps else R.string.dash_menu_home),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(ctrlIconSize),
            )
        }
    }
    val splitButton: @Composable () -> Unit = {
        if (state.splitScreenSetting && state.screen is CarScreen.App) {
            val active = state.secondaryAppId != null || state.pickingSplitApp
            Box(
                Modifier.size(ctrlSize).clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer)
                    .carClickable(CircleShape) { actions.toggleSplitPicker() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (horizontal) Icons.Rounded.HorizontalSplit else Icons.Rounded.VerticalSplit,
                    contentDescription = stringResource(R.string.setup_toggle_split_screen_title),
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(ctrlIconSize),
                )
            }
        }
    }
    if (horizontal) {
        Row(
            // carBackdrop: a glass theme's dock is transparent, over its night backdrop (the dock is always night).
            Modifier.fillMaxWidth().height(92.dp).carBackdrop().background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(horizontal = 12.dp).rotaryArea(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { if (state.chrome.clock) Clock(); PhoneStatusIcons(state.chrome) }
            Spacer(Modifier.width(10.dp))
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                dockItems.forEach { renderDockItem(it) }
            }
            Spacer(Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                splitButton(); backButton(); homeOrAppsButton(); voice()
            }
        }
        return@CarTheme
    }
    Column(
        Modifier.fillMaxHeight().width(92.dp).carBackdrop().background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(vertical = 10.dp).rotaryArea(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (state.chrome.clock) Clock()
        PhoneStatusIcons(state.chrome)
        // Scrollable app switcher strip on the pinned dock:
        Box(Modifier.weight(1f).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                dockItems.forEach { renderDockItem(it) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            splitButton()
            backButton()
            homeOrAppsButton()
            voice()
        }
    }
}

/** The home screen: app icons in pages of two rows (more on portrait screens), with search & pin controls and page dots. */
@Composable
private fun Home(state: CarUiState, actions: CarActions) = CarTheme(night = true) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var keyboardWanted by remember { mutableStateOf(false) }
    var pinEditMode by remember { mutableStateOf(false) }
    val keyboard = keyboardWanted && !state.drivingRestricted
    LaunchedEffect(state.drivingRestricted) { if (state.drivingRestricted) keyboardWanted = false }

    val apps = remember(state.launcherApps, query) {
        filterLauncherApps(state.launcherApps, query)
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().carBackdrop().background(Brush.verticalGradient(listOf(scheme.primaryContainer, scheme.surfaceContainerLowest, scheme.background))),
    ) {
        val columns = maxOf(3, (maxWidth / 150.dp).toInt())
        val rows = when {
            keyboard -> 1
            maxHeight > maxWidth -> ((maxHeight - 84.dp) / 165.dp).toInt().coerceIn(2, 5)
            else -> 2
        }
        val perPage = columns * rows
        val pages = maxOf(1, (apps.size + perPage - 1) / perPage)
        val pager = rememberPagerState { pages }
        LaunchedEffect(query) {
            if (pager.currentPage != 0) runCatching { pager.scrollToPage(0) }
        }

        Column(Modifier.fillMaxSize().padding(top = 10.dp, bottom = if (keyboard) 4.dp else 14.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                if (state.splitScreenSetting) {
                    CreateSplitShortcutButton(
                        active = state.creatingSplitShortcut,
                        size = 44.dp,
                        iconSize = 20.dp,
                        onClick = actions::toggleCreateSplitShortcutModal,
                    )
                }
                PinModeToggleButton(
                    active = pinEditMode,
                    size = 44.dp,
                    iconSize = 20.dp,
                    onClick = { pinEditMode = !pinEditMode },
                )
            }

            if (apps.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.common_no_items),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                    )
                }
            } else {
                HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                        apps.drop(page * perPage).take(perPage).chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                row.forEach { app ->
                                    val canSplitFromHome = !pinEditMode &&
                                        state.splitScreenSetting &&
                                        state.lastPrimaryBeforeLauncher != null &&
                                        state.lastPrimaryBeforeLauncher != app.id &&
                                        canOpenBeside(app.kind)
                                    val canLongPressPin = app.kind != CarAppKind.EXIT && !canSplitFromHome
                                    val pinActionLabel = stringResource(if (app.isPinned) R.string.app_unpin else R.string.app_pin_to_top)
                                    val iconDp = if (keyboard) 64 else 82
                                    Column(
                                        Modifier.width(130.dp).carClickable(
                                            shape = MaterialTheme.shapes.medium,
                                            onLongClick = when {
                                                canSplitFromHome -> ({ actions.openBeside(app) })
                                                canLongPressPin -> ({ actions.togglePinApp(app) })
                                                else -> null
                                            },
                                            onLongClickLabel = if (canSplitFromHome) stringResource(R.string.car_split_open_beside) else pinActionLabel,
                                        ) {
                                            if (pinEditMode && app.kind != CarAppKind.EXIT) {
                                                actions.togglePinApp(app)
                                            } else {
                                                actions.openApp(app)
                                            }
                                        },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Box {
                                            DockIcon(app, iconDp, showPinnedBadge = true, onClick = null)
                                            if (pinEditMode && app.kind == CarAppKind.SPLIT_PAIR) {
                                                Box(
                                                    Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.errorContainer)
                                                        .carClickable(CircleShape) { actions.deleteSplitShortcut(app) },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = stringResource(R.string.common_clear),
                                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(if (keyboard) 4.dp else 8.dp))
                                        Text(app.label, color = scheme.onSurface, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                    }
                                }
                                repeat(columns - row.size) { Spacer(Modifier.width(130.dp)) }
                            }
                        }
                    }
                }
                if (pages > 1 && !keyboard) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                        repeat(pages) { i ->
                            Box(Modifier.padding(4.dp).size(8.dp).clip(CircleShape)
                                .background(if (i == pager.currentPage) scheme.onSurface else scheme.onSurface.copy(alpha = 0.35f)))
                        }
                    }
                }
            }

            if (keyboard) {
                val sink = remember(apps) {
                    object : KeyboardSink {
                        override fun type(text: String) { query += text }
                        override fun backspace() { if (query.isNotEmpty()) query = query.dropLast(1) }
                        override fun submit() {
                            if (apps.size == 1 && !pinEditMode) {
                                actions.openApp(apps.first())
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
                    keyHeight = 38.dp,
                )
            }
        }
        if (state.creatingSplitShortcut) {
            CreateSplitShortcutModal(state = state, actions = actions, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun DockIcon(
    app: CarAppEntry,
    sizeDp: Int,
    selected: Boolean = false,
    showPinnedBadge: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)?,
) {
    val shape = LocalCarTheme.current.appIcon
    val borderMod = if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
    val m = Modifier.size(sizeDp.dp).clip(shape).background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer).then(borderMod)
    Box(
        m.carClickable(
            shape = shape,
            onLongClick = onLongClick,
            onLongClickLabel = stringResource(R.string.car_split_open_beside),
            onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) {
        val icon = app.icon
        if (icon != null) Image(icon.asImageBitmap(), app.label, Modifier.size((sizeDp * 0.82f).dp).clip(shape), colorFilter = appIconFilter())
        else Text(app.label.take(1), color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = (sizeDp / 2.5f).sp, fontWeight = FontWeight.SemiBold)
        if (showPinnedBadge && app.isPinned) {
            PinnedCornerBadge((sizeDp * 0.28f).dp.coerceAtLeast(14.dp), Modifier.align(Alignment.TopStart))
        }
        if (app.showAndroidAutoBadge) {
            AndroidAutoCornerBadge((sizeDp * 0.34f).dp, Modifier.align(Alignment.BottomEnd))
        } else if (app.kind == CarAppKind.SPLIT_PAIR) {
            SplitShortcutCornerBadge((sizeDp * 0.34f).dp, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun DockSplitPairIcon(
    first: CarAppEntry,
    second: CarAppEntry,
    sizeDp: Int,
    selected: Boolean,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val shape = LocalCarTheme.current.appIcon
    val borderMod = if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer)
            .then(borderMod)
            .carClickable(
                shape = shape,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.car_split_swap),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        MergedSplitPairGlyph(first = first, second = second, logoSize = (sizeDp * 0.84f).dp)
    }
}
