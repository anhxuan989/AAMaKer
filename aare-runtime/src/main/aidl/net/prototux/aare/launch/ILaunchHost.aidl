package net.prototux.aare.launch;

import android.view.Surface;

/**
 * The privileged helper that puts an ordinary phone app on the car screen: it runs with adb-level
 * (Shizuku) or root rights, creates a virtual display rendering into the car screen's [Surface],
 * launches the chosen app on it, and injects the car's touches and keys into it.
 *
 * Implemented by LaunchHostService; invoked over a Shizuku-bound binder, or in-process by the su
 * app_process helper (LaunchMain), which hands this same binder back to the app over a broadcast.
 */
interface ILaunchHost {
    /**
     * Create the display into [surface] and launch [packageName] on it. Returns the virtual display
     * id (0 or more), or a negative code (LaunchCode): -1 no display could be made, -2 the display
     * was made but the app did not start on it, and the display was removed again. -3 is never
     * returned: the app uses it for "no helper".
     */
    int start(in Surface surface, int width, int height, int dpi, String packageName, boolean keepDisplayAwake) = 1;

    /** The car screen's surface changed size (new [surface]/size). */
    void resize(in Surface surface, int width, int height, int dpi) = 2;

    /** Inject a touch (MotionEvent) at car-screen coordinates into the launched app's display. */
    void touch(long downTime, long eventTime, int action, float x, float y, int pointerId) = 3;

    /** Inject a key (e.g. Back) into the launched app's display. */
    void key(long eventTime, int action, int keyCode) = 4;

    /** Tear the display down and stop feeding the app. */
    void stop() = 5;

    /**
     * Open [uri] (an ACTION_VIEW, geo: only) in [packageName] on the display [start] created, e.g. a
     * destination for a navigation app. False without a display or for any other URI.
     */
    boolean view(String uri, String packageName) = 6;

    /**
     * Like [start], but opens [packageName]'s voice UI (ACTION_VOICE_COMMAND, else ACTION_ASSIST),
     * or its main activity if it has neither: for an assistant on the car screen. Returns the
     * display id, or [start]'s codes: -1 no display, -2 (and no display left) nothing could be opened.
     */
    int startAssistant(in Surface surface, int width, int height, int dpi, String packageName) = 7;

    /**
     * Whether the launched app's keyboard shows on the car screen (parked) or on the phone (driving,
     * so a navigation app allowed while driving can't be typed into from the car). For the display
     * [start] or [startAssistant] creates next, and the current one. Default: the phone.
     */
    void keyboardInCar(boolean inCar) = 8;

    /** Turns the phone's location on or off, as the shell may. False if it can't. */
    boolean setLocationEnabled(boolean on) = 15;

    /** True while at least one visible activity task remains on the virtual display (or if unknown). */
    boolean hasVisibleTask() = 16;

    /** Create the display into [surface] and launch [packageName] in dedicated Car Driving Navigation HUD mode. */
    int startDrivingNav(in Surface surface, int width, int height, int dpi, String packageName, boolean keepDisplayAwake) = 17;

    /** True when [packageName] is actively running turn-by-turn navigation / driving guidance on the phone. */
    boolean isNavigationActive(String packageName) = 18;

    /** Attach [surface] to [packageName]'s active navigation task without resetting or clearing its route. */
    int attachNavigationIfRunning(in Surface surface, int width, int height, int dpi, String packageName, boolean keepDisplayAwake) = 19;

    /** Inject a multi-pointer MotionEvent (pinch-to-zoom, 2-finger rotate/tilt, multi-finger game input) into the launched app's display. */
    void touchMulti(long downTime, long eventTime, int action, in int[] pointerIds, in float[] xs, in float[] ys) = 20;

    /** Stops active audio playback (and force-stops lingering audio packages in [packages]) when the car disconnects. */
    void stopAudioPackages(in String[] packages) = 21;

    /**
     * Minimizes [packageName]'s full-screen activity into floating bubble mode when the driver presses
     * Home on the Car OS dock:
     * 1. Auto-grants `SYSTEM_ALERT_WINDOW` (`appops set <pkg> SYSTEM_ALERT_WINDOW allow`).
     * 2. Launches [backdropPackage]'s transparent [FloatingBackdropActivity] onto the VirtualDisplay
     *    (or sends `ACTION_MAIN + CATEGORY_HOME` / moves task to Display 0 background) so [packageName]
     *    receives `onStop()` and spawns its `TYPE_APPLICATION_OVERLAY` speed bubble.
     * Returns the active floating VirtualDisplay id (> 0), or 0 if floating on Display 0.
     */
    int enterFloatingBubbleMode(in Surface surface, int width, int height, int dpi, String packageName, String backdropPackage) = 22;

    /**
     * Queries the live `TYPE_APPLICATION_OVERLAY` window bounds of [packageName]
     * across both the floating VirtualDisplay and Display 0 (`DEFAULT_DISPLAY`).
     */
    android.os.Bundle pollFloatingOverlayState(String packageName, boolean includeFrame) = 23;

    /** Injects a single/multi-pointer touch event onto a specific [targetDisplayId] (e.g. Display 0 for a phone-bound bubble). */
    void touchOnDisplay(int targetDisplayId, long downTime, long eventTime, int action, float rawX, float rawY) = 24;

    /**
     * Starts AARE's location bridge service as the shell or root (a fixed command, AARE's own
     * package): a foreground service started so gets the while-in-use location. False if it can't.
     */
    boolean startLocationBridge() = 25;

    /**
     * Opens [packageName]'s voice session on the phone, as the shell or root may from the
     * background: the active voice interaction service's session if it is that one's, else its
     * voice command activity. Only an installed package with a voice command activity. False if
     * nothing opened.
     */
    boolean showVoiceSession(String packageName) = 26;

    /**
     * Hides the voice session [showVoiceSession] showed: only when [packageName] is an installed
     * package and the active voice interaction service's, so it never closes another assistant's.
     * False if nothing was hidden (an assistant opened by its voice command activity can't be).
     */
    boolean hideVoiceSession(String packageName) = 27;

    /** Tear down this app's virtual display during an in-car app switch without waking or unblanking the phone panel. */
    void stopForSwitch(boolean keepPhoneDark) = 28;

    /** Unblank and restore the physical phone panel when the Car OS session disconnects. */
    void restorePhonePanel() = 29;

    /** Shizuku's user-service teardown call. */
    void destroy() = 16777114;
}
