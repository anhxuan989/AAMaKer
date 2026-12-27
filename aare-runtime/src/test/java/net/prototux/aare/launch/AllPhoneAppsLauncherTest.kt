package net.prototux.aare.launch

import android.view.MotionEvent
import androidx.compose.ui.unit.dp
import net.prototux.aare.media.SourceCandidate
import net.prototux.aare.media.pickSource
import net.prototux.aare.notify.PhoneGuidance
import net.prototux.aare.ui.AareAppsSelectionLogic
import net.prototux.aare.ui.PhoneAppFilterMode
import net.prototux.aare.ui.car.CarAppEntry
import net.prototux.aare.ui.car.CarAppKind
import net.prototux.aare.ui.car.CarPane
import net.prototux.aare.ui.car.CarScreen
import net.prototux.aare.ui.car.CarUiState
import net.prototux.aare.ui.car.DockDisplayItem
import net.prototux.aare.ui.car.InjectedMultiTouch
import net.prototux.aare.ui.car.MultiTouchForwarder
import net.prototux.aare.ui.car.NowPlaying
import net.prototux.aare.ui.car.SplitPairShortcut
import net.prototux.aare.ui.car.SplitPanes
import net.prototux.aare.ui.car.TouchPointerSample
import net.prototux.aare.ui.car.buildMergedDockItems
import net.prototux.aare.ui.car.canOpenBeside
import net.prototux.aare.ui.car.filterLauncherApps
import net.prototux.aare.ui.car.isPackagePinned
import net.prototux.aare.ui.car.openInPanes
import net.prototux.aare.ui.car.pinRankOf
import net.prototux.aare.ui.car.resolveActiveSplitPair
import net.prototux.aare.ui.car.resolveConfiguredNavApp
import net.prototux.aare.ui.car.resolveDashboardMapApp
import net.prototux.aare.ui.car.resolveDisplayedMediaState
import net.prototux.aare.ui.car.resolveLiveDashboardNavApp
import net.prototux.aare.ui.car.resolveMediaPickerApps
import net.prototux.aare.ui.car.resolveRailApps
import net.prototux.aare.ui.car.resolveSplitEndpoint
import net.prototux.aare.ui.car.snapSplitRatio
import net.prototux.aare.ui.car.splitScreenFits
import net.prototux.aare.ui.car.togglePinnedEntryKeys
import net.prototux.aare.ui.car.togglePinnedPackageKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AllPhoneAppsLauncherTest {

    @Test
    fun navigationDockAndSplitScreenAreEnabledByDefault() {
        val state = CarUiState()
        assertFalse(state.autoHideRail)
        assertTrue(state.compactRail)
        assertTrue(state.splitScreenSetting)
    }

    @Test
    fun splitScreenFitsStandard480pAnd720pHeadUnits() {
        // 800x480 @ 160dpi minus 80dp side dock = 720dp content width
        assertTrue(splitScreenFits(720.dp))
        // 1280x720 @ 240dpi minus 80dp side dock = 773dp content width
        assertTrue(splitScreenFits(773.dp))
    }

    @Test
    fun snapSplitRatioSupportsContinuousSizingMagneticCenterAndEdgeClose() {
        assertEquals(0f, snapSplitRatio(0.08f), 0.001f)
        assertEquals(1f, snapSplitRatio(0.92f), 0.001f)
        assertEquals(0.5f, snapSplitRatio(0.52f), 0.001f)
        assertEquals(0.38f, snapSplitRatio(0.38f), 0.001f)
        assertEquals(0.66f, snapSplitRatio(0.66f), 0.001f)
    }

    @Test
    fun openInPanesReplacesWhicheverSplitPaneCurrentlyHoldsFocus() {
        val maps = "standalone:com.google.android.apps.maps"
        val youtube = "standalone:com.google.android.youtube"
        val zalo = "standalone:com.zing.zalo"

        // Focused on SECONDARY -> opening Zalo replaces YouTube while keeping Maps in PRIMARY
        assertEquals(
            SplitPanes(primary = maps, secondary = zalo, focused = CarPane.SECONDARY),
            openInPanes(appId = zalo, primary = maps, secondary = youtube, focused = CarPane.SECONDARY),
        )
        // Focused on PRIMARY -> opening Zalo replaces Maps while keeping YouTube in SECONDARY
        assertEquals(
            SplitPanes(primary = zalo, secondary = youtube, focused = CarPane.PRIMARY),
            openInPanes(appId = zalo, primary = maps, secondary = youtube, focused = CarPane.PRIMARY),
        )
        // Tapping an app already on screen never duplicates it in both panes
        assertEquals(
            SplitPanes(primary = maps, secondary = youtube, focused = CarPane.SECONDARY),
            openInPanes(appId = youtube, primary = maps, secondary = youtube, focused = CarPane.PRIMARY),
        )
    }

    @Test
    fun standalonePhoneAppsSupportSplitScreenSecondaryPane() {
        assertTrue(canOpenBeside(CarAppKind.STANDALONE))
    }

    @Test
    fun dualAndroidAutoAndNormalPhoneEntriesStayIndependentWithCarBadgeOnlyOnAaIcon() {
        val normalMaps = CarAppEntry(
            id = "standalone:com.google.android.apps.maps",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps",
            icon = null,
            kind = CarAppKind.STANDALONE,
            isNavigation = true,
            hasDualEntry = true,
        )
        val aaMaps = CarAppEntry(
            id = "car_driving:com.google.android.apps.maps",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps (AA)",
            icon = null,
            kind = CarAppKind.CAR_DRIVING_NAV,
            isNavigation = true,
            hasDualEntry = true,
        )

        assertNotEquals(normalMaps.id, aaMaps.id)
        assertFalse(normalMaps.showAndroidAutoBadge)
        assertTrue(aaMaps.showAndroidAutoBadge)
        assertTrue(canOpenBeside(CarAppKind.CAR_DRIVING_NAV))
        assertTrue(launcherMayView("google.navigation:/?free=1&mode=d&entry=fnls"))
        assertEquals(listOf(aaMaps.id), filterLauncherApps(listOf(normalMaps, aaMaps), "(aa)").map { it.id })
    }

    @Test
    fun splitPickerAppSearchMatchesLabelsWithoutDiacriticsAndPackages() {
        val banDo = CarAppEntry("standalone:com.google.android.apps.maps", "com.google.android.apps.maps", "Bản đồ", null, CarAppKind.STANDALONE)
        val dienThoai = CarAppEntry("phone", "com.aamaker.app", "Điện thoại", null, CarAppKind.PHONE)
        val youtube = CarAppEntry("standalone:com.google.android.youtube", "com.google.android.youtube", "YouTube", null, CarAppKind.STANDALONE)
        val apps = listOf(banDo, dienThoai, youtube)

        assertEquals(listOf("standalone:com.google.android.apps.maps"), filterLauncherApps(apps, "ban do").map { it.id })
        assertEquals(listOf("phone"), filterLauncherApps(apps, "dien").map { it.id })
        assertEquals(listOf("standalone:com.google.android.youtube"), filterLauncherApps(apps, "tube").map { it.id })
    }

    @Test
    fun helperNameStaysBoundedAndDistinctEvenForLongSharedPrefixes() {
        val maps = AppLauncher.helperName("app_standalone:com.google.android.apps.maps_0")
        val youtube = AppLauncher.helperName("app_standalone:com.google.android.youtube_0")
        val zalo = AppLauncher.helperName("app_standalone:com.zing.zalo_0")

        val maxLen = AppLauncher.NAME_LENGTH + AppLauncher.HASH_LENGTH
        assertTrue(maps.all { it.isLetterOrDigit() || it == '_' } && maps.length <= maxLen)
        assertTrue(youtube.all { it.isLetterOrDigit() || it == '_' } && youtube.length <= maxLen)
        assertTrue(zalo.all { it.isLetterOrDigit() || it == '_' } && zalo.length <= maxLen)
        assertNotEquals(maps, youtube)
        assertNotEquals(youtube, zalo)
    }

    @Test
    fun resolveRailAppsPrefersNativeEntryWhileAllowingStandaloneIds() {
        val selfPkg = "com.aamaker.app"
        val msgZalo = CarAppEntry("messages:com.zing.zalo", "com.zing.zalo", "Zalo", null, CarAppKind.MESSAGING)
        val phoneZalo = CarAppEntry("standalone:com.zing.zalo", "com.zing.zalo", "Zalo", null, CarAppKind.STANDALONE)
        val youtube = CarAppEntry("standalone:com.google.android.youtube", "com.google.android.youtube", "YouTube", null, CarAppKind.STANDALONE)

        val apps = listOf(msgZalo, phoneZalo, youtube)

        val resolved = resolveRailApps(
            keys = listOf("com.zing.zalo", "standalone:com.zing.zalo", "com.google.android.youtube"),
            apps = apps,
            selfPackage = selfPkg,
        )
        assertEquals(listOf("messages:com.zing.zalo", "standalone:com.zing.zalo", "standalone:com.google.android.youtube"), resolved.map { it.id })
    }

    @Test
    fun pinnedAppsSyncBetweenPhonePackageKeysAndCarDualIcons() {
        val selfPkg = "com.aamaker.app"
        val normalMaps = CarAppEntry("standalone:com.google.android.apps.maps", "com.google.android.apps.maps", "Google Maps", null, CarAppKind.STANDALONE, isNavigation = true, hasDualEntry = true)
        val aaMaps = CarAppEntry("car_driving:com.google.android.apps.maps", "com.google.android.apps.maps", "Google Maps (AA)", null, CarAppKind.CAR_DRIVING_NAV, isNavigation = true, hasDualEntry = true)
        val youtube = CarAppEntry("standalone:com.google.android.youtube", "com.google.android.youtube", "YouTube", null, CarAppKind.STANDALONE)
        val phone = CarAppEntry("phone", selfPkg, "Phone", null, CarAppKind.PHONE)
        val allApps = listOf(normalMaps, aaMaps, youtube, phone)

        // 1. Pin YouTube then Google Maps from AAMaKer phone app (by package name)
        var pinned = emptyList<String>()
        pinned = togglePinnedPackageKeys(pinned, "com.google.android.youtube")
        pinned = togglePinnedPackageKeys(pinned, "com.google.android.apps.maps")
        assertTrue(isPackagePinned("com.google.android.youtube", pinned))
        assertTrue(isPackagePinned("com.google.android.apps.maps", pinned))
        assertEquals(0, pinRankOf(youtube, pinned, selfPkg))
        assertEquals(1, pinRankOf(normalMaps, pinned, selfPkg))
        assertEquals(1, pinRankOf(aaMaps, pinned, selfPkg))
        assertEquals(Int.MAX_VALUE, pinRankOf(phone, pinned, selfPkg))

        // 2. Unpin ONLY the (AA) icon of Google Maps on the car screen -> normal Google Maps stays pinned!
        pinned = togglePinnedEntryKeys(pinned, aaMaps, allApps, selfPkg)
        assertTrue(pinRankOf(normalMaps, pinned, selfPkg) != Int.MAX_VALUE)
        assertEquals(Int.MAX_VALUE, pinRankOf(aaMaps, pinned, selfPkg))
        assertTrue(isPackagePinned("com.google.android.apps.maps", pinned))

        // 3. Unpin Google Maps on the phone app -> clears remaining `standalone:com.google.android.apps.maps`
        pinned = togglePinnedPackageKeys(pinned, "com.google.android.apps.maps")
        assertFalse(isPackagePinned("com.google.android.apps.maps", pinned))
        assertEquals(Int.MAX_VALUE, pinRankOf(normalMaps, pinned, selfPkg))
    }

    @Test
    fun liveGoogleMapsNavigationResolvesInDashboardWhereToCard() {
        val state = CarUiState()
        val normalMaps = CarAppEntry(
            id = "standalone:com.google.android.apps.maps",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps",
            icon = null,
            kind = CarAppKind.STANDALONE,
            isNavigation = true,
            hasDualEntry = true,
        )
        val aaMaps = CarAppEntry(
            id = "car_driving:com.google.android.apps.maps",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps (AA)",
            icon = null,
            kind = CarAppKind.CAR_DRIVING_NAV,
            isNavigation = true,
            hasDualEntry = true,
        )
        state.apps.addAll(listOf(normalMaps, aaMaps))
        state.activeNavAppId = aaMaps.id

        // Idle (not navigating yet) -> Where to? box stays in chooser mode
        assertNull(resolveLiveDashboardNavApp(state))

        // Active navigation detected via notification guidance -> embeds live Google Maps inside Where to? box
        state.phoneGuidance = PhoneGuidance(
            key = "0|com.google.android.apps.maps|1",
            packageName = "com.google.android.apps.maps",
            appLabel = "Google Maps",
            primary = "250 m",
            secondary = "Turn right onto Nguyen Hue",
            detail = "12 min · 4.2 km",
            arrow = null,
            distance = null,
            instruction = "Turn right onto Nguyen Hue",
        )
        assertEquals(aaMaps.id, resolveLiveDashboardNavApp(state)?.id)

        // Active navigation detected via privileged foreground service probe even without notification access
        state.phoneGuidance = null
        state.activeStandaloneNavPkg = "com.google.android.apps.maps"
        state.activeNavAppId = normalMaps.id
        assertEquals(normalMaps.id, resolveLiveDashboardNavApp(state)?.id)
    }

    @Test
    fun proactiveMediaAppSelectionOverridesPausedOtherAppAndPrioritizesMediaApps() {
        val spotify = CarAppEntry("media:com.spotify.music", "com.spotify.music", "Spotify (AA)", null, CarAppKind.MEDIA)
        val zingMp3 = CarAppEntry("standalone:com.zing.mp3", "com.zing.mp3", "Zing MP3", null, CarAppKind.STANDALONE)
        val calculator = CarAppEntry("standalone:com.android.calculator2", "com.android.calculator2", "Calculator", null, CarAppKind.STANDALONE)
        val settingsEntry = CarAppEntry("car-settings", "com.aamaker.app", "Settings", null, CarAppKind.SETTINGS)
        val mapsEntry = CarAppEntry("standalone:com.google.android.apps.maps", "com.google.android.apps.maps", "Google Maps", null, CarAppKind.STANDALONE, isNavigation = true)

        // Media picker prioritizes music/media apps ahead of non-media utilities and excludes built-in system/nav entries
        val pickerOrdered = resolveMediaPickerApps(listOf(calculator, settingsEntry, mapsEntry, zingMp3, spotify))
        assertEquals(
            listOf("standalone:com.zing.mp3", "media:com.spotify.music", "standalone:com.android.calculator2"),
            pickerOrdered.map { it.id },
        )

        // SourcePicker immediately honors proactively chosen package when previous app is paused
        val candidates = listOf(
            SourceCandidate(key = "session:spotify", packageName = "com.spotify.music", connected = false, playing = false, hasMedia = true),
            SourceCandidate(key = "conn:ytm", packageName = "com.google.android.apps.youtube.music", connected = true, playing = false, hasMedia = false),
        )
        assertNull(pickSource(candidates, previousKey = "session:spotify", preferredPackage = "com.google.android.apps.youtube.music"))

        // Dashboard MediaCard displays proactively chosen Zing MP3 instead of Spotify's stale paused track
        val state = CarUiState()
        state.apps.addAll(listOf(spotify, zingMp3, calculator))
        state.nowPlaying = NowPlaying(
            appId = spotify.id,
            title = "Old Paused Song",
            subtitle = "Artist",
            art = null,
            playing = false,
            positionMs = 10_000L,
            durationMs = 180_000L,
            updatedAtMs = 1_000L,
        )
        state.activeMediaAppId = zingMp3.id
        val (displayedApp, displayedNp) = resolveDisplayedMediaState(state)
        assertEquals(zingMp3.id, displayedApp?.id)
        assertNull(displayedNp)
    }

    @Test
    fun multiTouchForwarderEmitsPinchZoomAndPreservesSlotIdsWhenFirstFingerLifts() {
        val emitted = ArrayList<InjectedMultiTouch>()
        val forwarder = MultiTouchForwarder { emitted += it }

        // 1. First finger (Compose PointerId = 105L > 31) touches down -> mapped to slot 0, ACTION_DOWN
        forwarder.onEvent(
            nowUptimeMs = 1_000L,
            changes = listOf(TouchPointerSample(id = 105L, pressed = true, previousPressed = false, x = 300f, y = 400f)),
        )
        assertEquals(1, emitted.size)
        assertEquals(MotionEvent.ACTION_DOWN, emitted[0].action)
        assertEquals(listOf(0), emitted[0].pointerIds.toList())

        // 2. Second finger (Compose PointerId = 106L) touches down -> mapped to slot 1, ACTION_POINTER_DOWN(index=1)
        forwarder.onEvent(
            nowUptimeMs = 1_020L,
            changes = listOf(
                TouchPointerSample(id = 105L, pressed = true, previousPressed = true, x = 300f, y = 400f),
                TouchPointerSample(id = 106L, pressed = true, previousPressed = false, x = 500f, y = 400f),
            ),
        )
        assertEquals(2, emitted.size)
        assertEquals(
            MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            emitted[1].action,
        )
        assertEquals(listOf(0, 1), emitted[1].pointerIds.toList())

        // 3. Both fingers pinch outward -> ACTION_MOVE with 2 pointers
        forwarder.onEvent(
            nowUptimeMs = 1_040L,
            changes = listOf(
                TouchPointerSample(id = 105L, pressed = true, previousPressed = true, x = 220f, y = 400f),
                TouchPointerSample(id = 106L, pressed = true, previousPressed = true, x = 580f, y = 400f),
            ),
        )
        assertEquals(3, emitted.size)
        assertEquals(MotionEvent.ACTION_MOVE, emitted[2].action)
        assertEquals(listOf(220f, 580f), emitted[2].xs.toList())

        // 4. First finger (index 0, slot 0) lifts while second finger (slot 1) stays pressed
        forwarder.onEvent(
            nowUptimeMs = 1_060L,
            changes = listOf(
                TouchPointerSample(id = 105L, pressed = false, previousPressed = true, x = 220f, y = 400f),
                TouchPointerSample(id = 106L, pressed = true, previousPressed = true, x = 580f, y = 400f),
            ),
        )
        assertEquals(4, emitted.size)
        assertEquals(
            MotionEvent.ACTION_POINTER_UP or (0 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            emitted[3].action,
        )
        // Android contract: lifting pointer is still present in ACTION_POINTER_UP
        assertEquals(listOf(0, 1), emitted[3].pointerIds.toList())

        // 5. Remaining finger moves -> keeps constant slotId = 1 (never renumbered to 0)
        forwarder.onEvent(
            nowUptimeMs = 1_080L,
            changes = listOf(
                TouchPointerSample(id = 106L, pressed = true, previousPressed = true, x = 600f, y = 410f),
            ),
        )
        assertEquals(5, emitted.size)
        assertEquals(MotionEvent.ACTION_MOVE, emitted[4].action)
        assertEquals(listOf(1), emitted[4].pointerIds.toList())

        // 6. Last finger lifts -> ACTION_UP with slotId = 1
        forwarder.onEvent(
            nowUptimeMs = 1_100L,
            changes = listOf(
                TouchPointerSample(id = 106L, pressed = false, previousPressed = true, x = 600f, y = 410f),
            ),
        )
        assertEquals(6, emitted.size)
        assertEquals(MotionEvent.ACTION_UP, emitted[5].action)
        assertEquals(listOf(1), emitted[5].pointerIds.toList())
        assertFalse(forwarder.hasActivePointers)
    }

    @Test
    fun multiTouchForwarderSplitsSimultaneousTwoFingerLiftAndSupportsCancel() {
        val emitted = ArrayList<InjectedMultiTouch>()
        val forwarder = MultiTouchForwarder { emitted += it }

        forwarder.onEvent(
            nowUptimeMs = 2_000L,
            changes = listOf(
                TouchPointerSample(id = 1L, pressed = true, previousPressed = false, x = 100f, y = 200f),
                TouchPointerSample(id = 2L, pressed = true, previousPressed = false, x = 300f, y = 200f),
            ),
        )
        assertEquals(2, emitted.size)
        assertEquals(MotionEvent.ACTION_DOWN, emitted[0].action)
        assertEquals(
            MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            emitted[1].action,
        )

        // Both fingers lift in the exact same frame -> stepped into ACTION_POINTER_UP (2 pointers) + ACTION_UP (1 pointer)
        forwarder.onEvent(
            nowUptimeMs = 2_050L,
            changes = listOf(
                TouchPointerSample(id = 1L, pressed = false, previousPressed = true, x = 100f, y = 200f),
                TouchPointerSample(id = 2L, pressed = false, previousPressed = true, x = 300f, y = 200f),
            ),
        )
        assertEquals(4, emitted.size)
        assertEquals(MotionEvent.ACTION_POINTER_UP, emitted[2].action and MotionEvent.ACTION_MASK)
        assertEquals(2, emitted[2].pointerIds.size)
        assertEquals(MotionEvent.ACTION_UP, emitted[3].action)
        assertEquals(1, emitted[3].pointerIds.size)
        assertFalse(forwarder.hasActivePointers)

        // Mid-gesture disposal emits ACTION_CANCEL cleanly
        emitted.clear()
        forwarder.onEvent(
            nowUptimeMs = 3_000L,
            changes = listOf(TouchPointerSample(id = 9L, pressed = true, previousPressed = false, x = 50f, y = 50f)),
        )
        assertTrue(forwarder.hasActivePointers)
        forwarder.cancelIfActive(3_020L)
        assertEquals(MotionEvent.ACTION_CANCEL, emitted.last().action)
        assertFalse(forwarder.hasActivePointers)
    }

    @Test
    fun homeMapCardDefaultsToGoogleMapsEvenWhenIdleAndAllowsSwitchingInSettings() {
        val osmand = CarAppEntry("car:net.osmand.plus/.CarService", "net.osmand.plus", "OsmAnd (AA)", null, CarAppKind.NAVIGATION, isNavigation = true)
        val aaMaps = CarAppEntry("car_driving:com.google.android.apps.maps", "com.google.android.apps.maps", "Google Maps (AA)", null, CarAppKind.CAR_DRIVING_NAV, isNavigation = true, hasDualEntry = true)
        val normalMaps = CarAppEntry("standalone:com.google.android.apps.maps", "com.google.android.apps.maps", "Google Maps", null, CarAppKind.STANDALONE, isNavigation = true, hasDualEntry = true)
        val waze = CarAppEntry("standalone:com.waze", "com.waze", "Waze", null, CarAppKind.STANDALONE, isNavigation = true)
        val navApps = listOf(osmand, aaMaps, normalMaps, waze)

        // 1. Unset in Settings -> defaults straight to Google Maps even if another nav app was listed first or used before
        val defaultResolved = resolveConfiguredNavApp(navApps, configuredNav = null, lastNav = osmand.id)
        assertEquals(normalMaps.id, defaultResolved?.id)

        // 2. Dashboard map card loads Google Maps even when idle (no phoneGuidance, no active route)
        val state = CarUiState()
        state.apps.addAll(navApps)
        state.activeNavAppId = defaultResolved?.id
        assertEquals(normalMaps.id, resolveDashboardMapApp(state)?.id)

        // 3. Choosing Waze or Google Maps (AA) or OsmAnd in Settings immediately switches the Home map card
        val chosenWaze = resolveConfiguredNavApp(navApps, configuredNav = waze.id, lastNav = normalMaps.id)
        assertEquals(waze.id, chosenWaze?.id)
        state.activeNavAppId = chosenWaze?.id
        assertEquals(waze.id, resolveDashboardMapApp(state)?.id)

        val chosenAaMaps = resolveConfiguredNavApp(navApps, configuredNav = aaMaps.id)
        assertEquals(aaMaps.id, chosenAaMaps?.id)

        // 4. Closing Dashboard's VirtualDisplay prefers another active VirtualDisplay before falling back to phone Display 0
        assertEquals(11, nextFocus(listOf(0, 10, 11), gone = 10))
        assertEquals(0, nextFocus(listOf(0, 10), gone = 10))
    }

    @Test
    fun aareAppsSelectionSupportsIndependentDualTogglesDiacriticSearchAndBulkActions() {
        val mapsPkg = "com.google.android.apps.maps"
        val youtubePkg = "com.google.android.youtube"
        val zaloPkg = "com.zing.zalo"
        val allInstalled = listOf(mapsPkg, youtubePkg, zaloPkg)

        // 1. Default Auto mode (showAllPhoneApps = true): all phone apps are visible, and toggling one off hides ONLY standalone:<pkg>
        assertTrue(AareAppsSelectionLogic.isPhoneAppVisibleInCar(mapsPkg, standaloneApps = true, showAllPhoneApps = true, standaloneAppPackages = emptySet(), hiddenApps = emptySet()))
        val afterHidePhoneMaps = AareAppsSelectionLogic.togglePhoneAppVisibility(
            pkg = mapsPkg,
            visible = false,
            standaloneApps = true,
            showAllPhoneApps = true,
            standaloneAppPackages = emptySet(),
            hiddenApps = emptySet(),
        )
        assertFalse(AareAppsSelectionLogic.isPhoneAppVisibleInCar(mapsPkg, afterHidePhoneMaps.standaloneApps, afterHidePhoneMaps.showAllPhoneApps, afterHidePhoneMaps.standaloneAppPackages, afterHidePhoneMaps.hiddenApps))
        // Meanwhile, Google Maps (AA) (`car_driving:com.google.android.apps.maps`) remains visible!
        assertTrue(AareAppsSelectionLogic.isAaEntryVisibleInCar("car_driving:$mapsPkg", mapsPkg, afterHidePhoneMaps.hiddenApps))

        // 2. Toggling an AA entry off (`messages:com.zing.zalo`) hides ONLY the AA entry while keeping normal Zalo phone app visible
        val hiddenAfterAaZaloOff = AareAppsSelectionLogic.toggleAaEntryVisibility(
            entryId = "messages:$zaloPkg",
            pkg = zaloPkg,
            visible = false,
            currentHidden = afterHidePhoneMaps.hiddenApps,
        )
        assertFalse(AareAppsSelectionLogic.isAaEntryVisibleInCar("messages:$zaloPkg", zaloPkg, hiddenAfterAaZaloOff))
        assertTrue(AareAppsSelectionLogic.isPhoneAppVisibleInCar(zaloPkg, standaloneApps = true, showAllPhoneApps = true, standaloneAppPackages = emptySet(), hiddenApps = hiddenAfterAaZaloOff))

        // 3. Bulk Deselect All across all installed packages cleanly switches to manual whitelist mode with 0 selected apps
        val afterDeselectAll = AareAppsSelectionLogic.bulkSetPhoneAppsVisibility(
            targetPackages = allInstalled,
            allInstalledPackages = allInstalled,
            visible = false,
            standaloneApps = true,
            showAllPhoneApps = true,
            standaloneAppPackages = emptySet(),
            hiddenApps = hiddenAfterAaZaloOff,
        )
        assertFalse(afterDeselectAll.showAllPhoneApps)
        assertTrue(afterDeselectAll.standaloneAppPackages.isEmpty())
        assertFalse(AareAppsSelectionLogic.isPhoneAppVisibleInCar(youtubePkg, afterDeselectAll.standaloneApps, afterDeselectAll.showAllPhoneApps, afterDeselectAll.standaloneAppPackages, afterDeselectAll.hiddenApps))

        // 4. Selecting individual apps in manual mode adds them to standaloneAppPackages
        val afterPickYoutube = AareAppsSelectionLogic.togglePhoneAppVisibility(
            pkg = youtubePkg,
            visible = true,
            standaloneApps = afterDeselectAll.standaloneApps,
            showAllPhoneApps = afterDeselectAll.showAllPhoneApps,
            standaloneAppPackages = afterDeselectAll.standaloneAppPackages,
            hiddenApps = afterDeselectAll.hiddenApps,
        )
        assertTrue(AareAppsSelectionLogic.isPhoneAppVisibleInCar(youtubePkg, afterPickYoutube.standaloneApps, afterPickYoutube.showAllPhoneApps, afterPickYoutube.standaloneAppPackages, afterPickYoutube.hiddenApps))
        assertFalse(AareAppsSelectionLogic.isPhoneAppVisibleInCar(zaloPkg, afterPickYoutube.standaloneApps, afterPickYoutube.showAllPhoneApps, afterPickYoutube.standaloneAppPackages, afterPickYoutube.hiddenApps))

        // 5. Search & filter matching supports Vietnamese without diacritics, package names, SELECTED, and PINNED filters
        val pinned = listOf(youtubePkg)
        assertTrue(AareAppsSelectionLogic.matchesFilter("Bản đồ", mapsPkg, isVisible = false, pinnedKeys = pinned, query = "ban do", filterMode = PhoneAppFilterMode.ALL))
        assertFalse(AareAppsSelectionLogic.matchesFilter("Bản đồ", mapsPkg, isVisible = false, pinnedKeys = pinned, query = "ban do", filterMode = PhoneAppFilterMode.SELECTED))
        assertTrue(AareAppsSelectionLogic.matchesFilter("YouTube", youtubePkg, isVisible = true, pinnedKeys = pinned, query = "tube", filterMode = PhoneAppFilterMode.PINNED))
        assertFalse(AareAppsSelectionLogic.matchesFilter("Zalo", zaloPkg, isVisible = false, pinnedKeys = pinned, query = "", filterMode = PhoneAppFilterMode.PINNED))
    }

    @Test
    fun splitPairShortcutSeedsGoogleMapsPhoneAndYoutubePhoneSampleAndRoundTripsJson() {
        val seeded = SplitPairShortcut.decodeList(null)
        assertEquals(1, seeded.size)
        val sample = seeded.first()
        assertEquals(SplitPairShortcut.SAMPLE_MAPS_YOUTUBE_ID, sample.id)
        assertEquals("standalone:com.google.android.apps.maps", sample.primaryKey)
        assertEquals("standalone:com.google.android.youtube", sample.secondaryKey)
        assertEquals(0.5f, sample.ratio, 0.001f)

        // Explicit empty list stays empty when user removes all shortcuts
        assertTrue(SplitPairShortcut.decodeList("[]").isEmpty())

        // Round-trip custom shortcuts
        val custom = SplitPairShortcut(
            id = "custom_1",
            primaryKey = "standalone:com.google.android.apps.maps",
            secondaryKey = "standalone:com.zing.mp3",
            customLabel = "Maps + Zing",
            ratio = 0.6f,
        )
        val encoded = SplitPairShortcut.encodeList(listOf(sample, custom))
        val decoded = SplitPairShortcut.decodeList(encoded)
        assertEquals(listOf(sample, custom), decoded)
    }

    @Test
    fun resolveSplitEndpointStrictlyTargetsPhoneAppsAndSupportsYoutubeFallback() {
        val aaMaps = CarAppEntry(
            id = "car_driving:com.google.android.apps.maps",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps (AA)",
            icon = null,
            kind = CarAppKind.CAR_DRIVING_NAV,
            isNavigation = true,
            hasDualEntry = true,
        )
        val phoneMaps = CarAppEntry(
            id = "standalone:com.google.android.apps.maps",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps",
            icon = null,
            kind = CarAppKind.STANDALONE,
            isNavigation = true,
            hasDualEntry = true,
        )
        val revancedYoutube = CarAppEntry(
            id = "standalone:app.revanced.android.youtube",
            packageName = "app.revanced.android.youtube",
            label = "YouTube",
            icon = null,
            kind = CarAppKind.STANDALONE,
        )

        // Never resolves standalone:<pkg> to the (AA) entry when both exist or when phone entry is absent
        assertEquals(phoneMaps.id, resolveSplitEndpoint("standalone:com.google.android.apps.maps", listOf(aaMaps, phoneMaps))?.id)
        assertNull(resolveSplitEndpoint("standalone:com.google.android.apps.maps", listOf(aaMaps)))

        // Sample YouTube phone key falls back to ReVanced YouTube when stock YouTube is not installed
        assertEquals(
            revancedYoutube.id,
            resolveSplitEndpoint("standalone:com.google.android.youtube", listOf(phoneMaps, revancedYoutube))?.id,
        )
    }

    @Test
    fun buildMergedDockItemsCollapsesActiveSplitAppsAndMatchingShortcutIntoOneDockButton() {
        val phoneMaps = CarAppEntry(
            id = "standalone:com.google.android.apps.maps",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps",
            icon = null,
            kind = CarAppKind.STANDALONE,
        )
        val phoneYoutube = CarAppEntry(
            id = "standalone:com.google.android.youtube",
            packageName = "com.google.android.youtube",
            label = "YouTube",
            icon = null,
            kind = CarAppKind.STANDALONE,
        )
        val phoneZalo = CarAppEntry(
            id = "standalone:com.zing.zalo",
            packageName = "com.zing.zalo",
            label = "Zalo",
            icon = null,
            kind = CarAppKind.STANDALONE,
        )
        val splitShortcutEntry = CarAppEntry(
            id = "split_pair:sample_maps_youtube_phone",
            packageName = "com.google.android.apps.maps",
            label = "Google Maps + YouTube",
            icon = null,
            kind = CarAppKind.SPLIT_PAIR,
            splitPrimaryId = phoneMaps.id,
            splitSecondaryId = phoneYoutube.id,
            splitShortcutRatio = 0.5f,
        )

        val state = CarUiState().apply {
            apps.addAll(listOf(phoneMaps, phoneYoutube, phoneZalo, splitShortcutEntry))
            screen = CarScreen.App(phoneMaps.id)
            secondaryAppId = phoneYoutube.id
            splitReversed = false
        }

        val livePair = resolveActiveSplitPair(state)
        assertEquals(phoneMaps.id to phoneYoutube.id, livePair?.let { it.first.id to it.second.id })

        val mergedDock = buildMergedDockItems(
            rawApps = listOf(phoneMaps, phoneZalo, phoneYoutube, splitShortcutEntry),
            activePair = livePair,
            isSplitForeground = true,
        )
        assertEquals(2, mergedDock.size)
        val firstButton = mergedDock[0] as DockDisplayItem.SplitPair
        assertEquals(phoneMaps.id, firstButton.first.id)
        assertEquals(phoneYoutube.id, firstButton.second.id)
        assertTrue(firstButton.selected)
        assertEquals(phoneZalo.id, (mergedDock[1] as DockDisplayItem.Single).app.id)

        // Swapping panes updates the merged Dock button's visual left/right order, and Home visit keeps it resumable
        state.screen = CarScreen.Dashboard
        state.secondaryAppId = null
        state.rememberedSplitPrimaryId = phoneMaps.id
        state.rememberedSplitSecondaryId = phoneYoutube.id
        state.rememberedSplitReversed = true

        val rememberedPair = resolveActiveSplitPair(state)
        assertEquals(phoneYoutube.id to phoneMaps.id, rememberedPair?.let { it.first.id to it.second.id })
        val dashboardDock = buildMergedDockItems(
            rawApps = listOf(phoneZalo),
            activePair = rememberedPair,
            isSplitForeground = false,
        )
        assertEquals(2, dashboardDock.size)
        val resumedButton = dashboardDock[0] as DockDisplayItem.SplitPair
        assertEquals(phoneYoutube.id, resumedButton.first.id)
        assertEquals(phoneMaps.id, resumedButton.second.id)
        assertFalse(resumedButton.selected)
    }
}
