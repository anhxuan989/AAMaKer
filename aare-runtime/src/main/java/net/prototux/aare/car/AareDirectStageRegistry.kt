package net.prototux.aare.car

import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.Surface

/**
 * Optional 100% Full-Screen Direct Stage provider (Option 1 over AAP).
 * When [AareDirectStageRegistry.provider] is registered and [AareDirectStageRegistry.enabled] is true,
 * [CarSession] bypasses the AARE Compose Presentation shell and attaches the hardware encoder's
 * [Surface] directly to AAMaKer's [CarStageSplitCompositor] + [CarStageDisplayServer] with raw
 * multi-touch forwarding!
 */
interface DirectStageRenderer {
    fun onSurfaceAvailable(context: Context, surface: Surface, width: Int, height: Int, dpi: Int, visibleRect: Rect)
    fun onVisibleAreaChanged(visibleRect: Rect)
    fun onSurfaceDestroyed()
    fun onTouchEvent(event: MotionEvent)
    /** Returns true if the Direct Stage renderer handled Back (e.g. inside the projected app). */
    fun onBack(): Boolean
    fun requestRedraw()
    /** Packages currently hosted on the Direct Stage display(s), so audio cleanup can target them on disconnect. */
    fun activePackages(): Set<String> = emptySet()
}

object AareDirectStageRegistry {
    @Volatile
    var provider: DirectStageRenderer? = null

    @Volatile
    var enabled: Boolean = false
}
