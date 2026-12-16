package net.prototux.aare.ui.car

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import net.prototux.aare.ui.theme.OverMap
import net.prototux.aare.R
import net.prototux.aare.host.templates.CarFormat
import net.prototux.aare.ui.theme.carBackdrop
import net.prototux.aare.ui.theme.LocalCarColors
import net.prototux.aare.ui.theme.LocalCarDimens

/**
 * The classic layout, like Android Auto's from 2019 to 2022: the clock and the phone's status along
 * the top, apps full screen, the app grid as the home screen, and a bar along the bottom with the
 * home button, a pill for what goes on elsewhere (the next turn, or the music and its controls),
 * the notifications and the voice button.
 */
@Composable
internal fun ClassicShell(
    state: CarUiState,
    actions: CarActions,
    appContent: @Composable (CarAppEntry, Modifier) -> Unit,
    navMap: @Composable (CarAppEntry, Modifier) -> Unit,
    floatingBubbleContent: @Composable (Modifier) -> Unit = {},
    overlay: @Composable (Modifier) -> Unit,
    /** Insets the UI into the head unit's visible area (the codec frame minus its margins). */
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize().carBackdrop()) {
        BoxWithConstraints(Modifier.fillMaxSize().then(modifier)) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.chrome.clock) Clock()
                    Spacer(Modifier.weight(1f))
                    PhoneStatusIcons(state.chrome)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    ContentArea(state, actions, appContent, navMap, Modifier.fillMaxSize(), launcherHome = true)
                    floatingBubbleContent(Modifier.fillMaxSize())
                }
                if (!state.barHideable) BottomBar(state, actions)
            }
            // The bar hidden behind its button (a setting): the content reaches the bottom of the screen.
            if (state.barHideable) {
                HiddenBar(state, actions, DpSize(maxWidth, maxHeight), barButtonDefaultX(bottom = true, onRight = false), Alignment.BottomCenter) {
                    BottomBar(state, actions)
                }
            }
            overlay(Modifier.align(Alignment.BottomCenter))
            OverMap { NoticeOverlay(state, actions, Modifier.align(Alignment.TopCenter)) }
            CallOverlay(state, actions, Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun BottomBar(state: CarUiState, actions: CarActions) {
    val d = LocalCarDimens.current
    val ctrlSize = (d.touchTarget * 0.68f).coerceIn(44.dp, 54.dp)
    val ctrlIconSize = (d.iconSize * 0.80f).coerceIn(22.dp, 28.dp)
    val recentApps = state.recentAppIds.mapNotNull(state::app).take(5)
    val activeSplitPair = resolveActiveSplitPair(state)
    val isSplitForeground = state.screen is CarScreen.App && state.secondaryAppId != null
    val barItems = buildMergedDockItems(recentApps, activeSplitPair, isSplitForeground)
    Row(
        Modifier.fillMaxWidth().height(d.touchTarget + 8.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 12.dp).rotaryArea(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val onHome = state.screen == CarScreen.Dashboard
        RoundIcon(
            icon = if (onHome) Icons.Rounded.Apps else Icons.Rounded.Home,
            label = stringResource(if (onHome) R.string.dash_menu_apps else R.string.dash_menu_home),
            filled = false,
            size = ctrlSize,
            iconSize = ctrlIconSize,
            onLongClick = if (state.screen is CarScreen.App) ({ actions.openLauncher() }) else null,
            onLongClickLabel = stringResource(R.string.dash_menu_apps),
        ) {
            if (onHome) actions.openLauncher() else actions.goHome()
        }
        if (state.screen != CarScreen.Dashboard) {
            RoundIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = stringResource(R.string.common_back),
                filled = false,
                size = ctrlSize,
                iconSize = ctrlIconSize,
            ) {
                actions.goBack()
            }
        }
        if (state.splitScreenSetting && state.screen is CarScreen.App) {
            RoundIcon(
                icon = Icons.Rounded.VerticalSplit,
                label = stringResource(R.string.setup_toggle_split_screen_title),
                filled = state.secondaryAppId != null || state.pickingSplitApp,
                size = ctrlSize,
                iconSize = ctrlIconSize,
            ) {
                actions.toggleSplitPicker()
            }
        }
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val primaryId = (state.screen as? CarScreen.App)?.appId
            barItems.forEach { item ->
                when (item) {
                    is DockDisplayItem.Single -> {
                        val app = item.app
                        val canSplit = state.splitScreenSetting && primaryId != null && primaryId != app.id && canOpenBeside(app.kind)
                        Box(
                            Modifier.clip(CircleShape).carClickable(
                                shape = CircleShape,
                                onLongClick = if (canSplit) ({ actions.openBeside(app) }) else null,
                                onLongClickLabel = stringResource(R.string.car_split_open_beside),
                            ) { actions.openApp(app) },
                        ) {
                            AppIcon(app, 48, showStandaloneBadge = !state.allPhoneAppsNativeUi)
                        }
                    }
                    is DockDisplayItem.SplitPair -> {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (item.selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.secondaryContainer,
                                )
                                .carClickable(
                                    shape = RoundedCornerShape(14.dp),
                                    onLongClick = if (isSplitForeground) ({ actions.swapSplitPanes() }) else null,
                                    onLongClickLabel = stringResource(R.string.car_split_swap),
                                ) {
                                    if (isSplitForeground) actions.toggleSplitPicker()
                                    else actions.openSplitPair(item.first, item.second)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            MergedSplitPairGlyph(first = item.first, second = item.second, logoSize = 40.dp)
                        }
                    }
                }
            }
            ActivityPill(state, actions)
        }
        NotificationBell(state) { state.apps.firstOrNull { it.kind == CarAppKind.NOTIFICATIONS }?.let(actions::openApp) }
        MicButton(state.listening, size = ctrlSize, iconSize = ctrlIconSize, stop = state.voiceButtonIsStop) { actions.assistant() }
    }
}

/**
 * What goes on away from the screen: the next turn while not on the navigation app, else the music
 * and its controls while not on the music app, else nothing.
 */
@Composable
private fun ActivityPill(state: CarUiState, actions: CarActions) {
    val screen = (state.screen as? CarScreen.App)?.appId
    val nav = state.app(state.activeNavAppId)
    val np = state.nowPlaying
    val media = state.app(np?.appId ?: state.activeMediaAppId)
    val guiding = state.trip != null || state.phoneGuidance != null
    val pillShape = RoundedCornerShape(percent = 50)
    val pill = Modifier.height(LocalCarDimens.current.touchTarget).clip(pillShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    when {
        guiding && (nav == null || screen != nav.id) -> Row(
            pill.carClickable(pillShape) { nav?.let(actions::openApp) }.padding(start = 8.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TurnBadge(state)
            Spacer(Modifier.width(12.dp))
            Text(turnText(state), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        media != null && screen != media.id -> Row(pill.padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).carClickable(CircleShape) { actions.openApp(media) }) { AppIcon(media, 52) }
            RoundIcon(Icons.Rounded.SkipPrevious, stringResource(R.string.media_action_previous), filled = false) { actions.mediaPrevious() }
            RoundIcon(if (np?.playing == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(R.string.media_action_play_pause), filled = false) { actions.mediaPlayPause() }
            RoundIcon(Icons.Rounded.SkipNext, stringResource(R.string.media_action_next), filled = false) { actions.mediaNext() }
        }
    }
}

/** The turn arrow in Android Auto's green circle: the phone app's own arrow, or a plain one. */
@Composable
private fun TurnBadge(state: CarUiState) {
    val colors = LocalCarColors.current
    Box(Modifier.size(52.dp).clip(CircleShape).background(colors.accept), contentAlignment = Alignment.Center) {
        val arrow = state.phoneGuidance?.arrow
        if (state.trip == null && arrow != null) {
            Image(arrow.asImageBitmap(), null, Modifier.size(32.dp), colorFilter = ColorFilter.tint(colors.onCall, BlendMode.SrcIn))
        } else {
            Icon(Icons.Rounded.Navigation, null, tint = colors.onCall, modifier = Modifier.size(32.dp))
        }
    }
}

/** "1000 ft • Charleston Rd.": the distance to the next turn and its road. */
private fun turnText(state: CarUiState): String {
    val trip = state.trip
    if (trip != null) {
        val distance = trip.stepTravelEstimates.firstOrNull()?.remainingDistance?.let { CarFormat.distance(it.displayDistance, it.displayUnit) }
        val step = trip.steps.firstOrNull()
        val road = (step?.road ?: step?.cue ?: trip.currentRoad)?.toString()
        return listOfNotNull(distance, road?.takeIf { it.isNotBlank() }).joinToString(" • ")
    }
    val g = state.phoneGuidance ?: return ""
    return listOf(g.primary, g.secondary).filter { it.isNotBlank() }.joinToString(" • ")
}
