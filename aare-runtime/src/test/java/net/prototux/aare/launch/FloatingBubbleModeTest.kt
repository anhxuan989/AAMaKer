package net.prototux.aare.launch

import net.prototux.aare.ui.car.CarUiState
import net.prototux.aare.ui.car.KnownFloatingBubbleApps
import net.prototux.aare.ui.car.computeCompactCarFloatingSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingBubbleModeTest {

    @Test
    fun carUiStateStartsWithoutActiveFloatingBubbleAtBoot() {
        val state = CarUiState()
        assertNull(state.activeFloatingBubblePkg)
    }

    @Test
    fun knownFloatingBubbleAppsRecognizesVietMapAndRespectsUserOverrides() {
        // Default support for AI Maps, VietMap Live, GSpeed, Radarbot, Velociraptor
        assertTrue(KnownFloatingBubbleApps.isFloatingCandidate("vn.aimap.android.app", emptySet(), emptySet()))
        assertTrue(KnownFloatingBubbleApps.isFloatingCandidate("vn.vietmap.live", emptySet(), emptySet()))
        assertTrue(KnownFloatingBubbleApps.isFloatingCandidate("com.gspeed.icar", emptySet(), emptySet()))
        assertTrue(KnownFloatingBubbleApps.isFloatingCandidate("com.lelic.radarbot_free", emptySet(), emptySet()))
        assertFalse(KnownFloatingBubbleApps.isFloatingCandidate("com.google.android.youtube", emptySet(), emptySet()))

        // User can explicitly enable any custom app
        assertTrue(
            KnownFloatingBubbleApps.isFloatingCandidate(
                packageName = "com.custom.speedhud",
                enabledPackages = setOf("com.custom.speedhud"),
                disabledPackages = emptySet(),
            ),
        )

        // User can explicitly disable a default app
        assertFalse(
            KnownFloatingBubbleApps.isFloatingCandidate(
                packageName = "vn.vietmap.live",
                enabledPackages = emptySet(),
                disabledPackages = setOf("vn.vietmap.live"),
            ),
        )
    }

    @Test
    fun floatingWindowInspectorExtractsOverlayBubbleBoundsAndIgnoresFullScreenWindows() {
        val sampleDumpsys = """
            Display: mDisplayId=0
              init=1080x2400 420dpi cur=1080x2400 app=1080x2340
            Display: mDisplayId=14
              init=1280x720 240dpi cur=1280x720 app=1280x720

            Window #1 Window{a1b2c3d u0 vn.vietmap.live}
              mDisplayId=14 rootTaskId=88 mSession=Session{111}
              mOwnerUid=10245 showForAllUsers=false package=vn.vietmap.live appop=SYSTEM_ALERT_WINDOW
              mAttrs={(24,36)(196x196) gr=TOP START sim={adjust=pan} ty=APPLICATION_OVERLAY fmt=TRANSLUCENT}
              mHasSurface=true isReadyForDisplay()=true mWindowRemovalAllowed=false
              Frames: containing=[0,0][1280,720] parent=[0,0][1280,720] display=[0,0][1280,720]
              mFrame=[24,36][220,232]
              mViewVisibility=0x0

            Window #2 Window{f9e8d7c u0 vn.vietmap.live/vn.vietmap.live.MainActivity}
              mDisplayId=14 rootTaskId=87
              package=vn.vietmap.live
              mAttrs={(0,0)(fillxfill) ty=BASE_APPLICATION fmt=OPAQUE}
              mHasSurface=true
              mFrame=[0,0][1280,720]
              mViewVisibility=0x0
        """.trimIndent()

        val info = FloatingWindowInspector.parseOverlayWindowFromDumpsys(
            dumpsysText = sampleDumpsys,
            packageName = "vn.vietmap.live",
            preferredDisplayId = 14,
            resolveLogicalSize = { id -> if (id == 14) 1280 to 720 else 1080 to 2400 },
        )

        assertNotNull(info)
        assertEquals(14, info!!.displayId)
        assertEquals(24, info.left)
        assertEquals(36, info.top)
        assertEquals(220, info.right)
        assertEquals(232, info.bottom)
        assertEquals(1280, info.displayWidth)
        assertEquals(720, info.displayHeight)
    }

    @Test
    fun floatingWindowInspectorFallsBackToDefaultDisplayWhenServicePostsBubbleOnPhoneDisplay() {
        val sampleDumpsys = """
            Window #4 Window{77aa88b u0 vn.vietmap.live}
              mDisplayId=0 rootTaskId=1
              package=vn.vietmap.live appop=SYSTEM_ALERT_WINDOW
              mAttrs={(12,180)(168x168) ty=2038 fmt=TRANSLUCENT}
              isOnScreen=true isVisible=true
              Frames: containing=[0,0][1080,2400] parent=[0,0][1080,2400] display=[0,0][1080,2400] frame=[12,180][180,348]
              mViewVisibility=0x0
        """.trimIndent()

        val info = FloatingWindowInspector.parseOverlayWindowFromDumpsys(
            dumpsysText = sampleDumpsys,
            packageName = "vn.vietmap.live",
            preferredDisplayId = 19,
            resolveLogicalSize = { id -> if (id == 0) 1080 to 2400 else 1280 to 720 },
        )

        assertNotNull(info)
        assertEquals(0, info!!.displayId)
        assertEquals(12, info.left)
        assertEquals(180, info.top)
        assertEquals(180, info.right)
        assertEquals(348, info.bottom)
    }

    @Test
    fun floatingWindowInspectorExtractsPinnedPictureInPictureWindowForAiMaps() {
        val sampleDumpsys = """
            Window #2 Window{76e82db u0 vn.aimap.android.app/vn.aimap.android.app.MainActivity}:
              mDisplayId=37 taskId=23749 mSession=Session{fbe76ae 24409:u0a10108}
              mOwnerUid=10108 showForAllUsers=false package=vn.aimap.android.app appop=NONE
              mAttrs={(0,0)(fillxfill) sim={adjust=resize} pkg = vn.aimap.android.app ty=BASE_APPLICATION fmt=TRANSLUCENT}
              mViewVisibility=0x0 mHaveFrame=true mObscured=false
              mFullConfiguration={1.0 winConfig={ mBounds=Rect(21, 0 - 409, 200) mWindowingMode=pinned mActivityType=standard }}
              mHasSurface=true isReadyForDisplay()=true
              Frames: parent=[21,0][409,200] display=[21,0][409,200] frame=[21,0][409,200] last=[21,0][409,200]
              isOnScreen=true
              isVisible=true
        """.trimIndent()

        val info = FloatingWindowInspector.parseOverlayWindowFromDumpsys(
            dumpsysText = sampleDumpsys,
            packageName = "vn.aimap.android.app",
            preferredDisplayId = 37,
            resolveLogicalSize = { 1280 to 720 },
        )

        assertNotNull(info)
        assertEquals(37, info!!.displayId)
        assertEquals(21, info.left)
        assertEquals(0, info.top)
        assertEquals(409, info.right)
        assertEquals(200, info.bottom)
    }

    @Test
    fun compactCarFloatingSizeScalesOversizedPipDownToMinimalistFootprint() {
        // AI Maps raw PiP window 756x378 on 1200x720 Car OS viewport -> scaled down cleanly to <= 21% width (~252x126)
        val (w, h) = computeCompactCarFloatingSize(
            sourceWidthPx = 756,
            sourceHeightPx = 378,
            containerWidthPx = 1200,
            containerHeightPx = 720,
            minTouchPx = 54,
        )
        assertTrue("Expected compact width <= 260px, got $w", w <= 260)
        assertTrue("Expected compact height <= 140px, got $h", h <= 140)
        assertEquals(2.0f, w.toFloat() / h.toFloat(), 0.05f)
    }
}
