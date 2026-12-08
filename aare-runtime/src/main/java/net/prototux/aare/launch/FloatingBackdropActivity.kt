package net.prototux.aare.launch

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager

/**
 * Ultra-lightweight 100% transparent backdrop Activity launched onto a floating app's
 * [android.hardware.display.VirtualDisplay] when the driver presses Home on the Car OS dock.
 *
 * Why this is needed:
 * - Floating speed-limit / traffic-camera apps (VietMap Live, GSpeed, Radarbot, Cốc Cốc, Wyn…)
 *   automatically spawn their `TYPE_APPLICATION_OVERLAY` speed bubble as soon as their main
 *   Activity transitions to `onPause` / `onStop` (just like pressing Home on the phone).
 * - Launching this transparent Activity on top of the app's VirtualDisplay cleanly pauses/stops
 *   the app's full-screen map Activity while keeping the VirtualDisplay alive and 100% transparent
 *   (`RGBA = 0x00000000`) everywhere outside the floating bubble itself!
 */
class FloatingBackdropActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.let { win ->
            win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            win.addFlags(
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                runCatching { setShowWhenLocked(true) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching { setTranslucent(true) }
            }
        }
        overridePendingTransition(0, 0)
    }

    override fun onPause() {
        super.onPause()
        overridePendingTransition(0, 0)
    }
}
