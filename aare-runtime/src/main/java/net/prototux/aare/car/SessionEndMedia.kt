package net.prototux.aare.car

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import net.prototux.aare.DiagLog
import net.prototux.aare.launch.AppLauncher
import net.prototux.aare.media.MediaHub
import net.prototux.aare.notify.CarNotificationListener

/**
 * Decides what to do with audio playback when a car session ends:
 * - [SessionEndAudioAction.STOP_ALL]: stop/pause every audio-playing app on the phone (`stopAudioOnDisconnect = true`).
 * - [SessionEndAudioAction.PAUSE_IF_FEEDING_CAR]: legacy fallback when the user turns `stopAudioOnDisconnect` off
 *   (only pauses the active MediaHub stream if it was feeding the car).
 * - [SessionEndAudioAction.NONE]: leave playback untouched.
 */
internal enum class SessionEndAudioAction {
    STOP_ALL,
    PAUSE_IF_FEEDING_CAR,
    NONE,
}

internal fun decideSessionEndAudioAction(
    stopAudioOnDisconnect: Boolean,
    feedingCar: Boolean,
): SessionEndAudioAction = when {
    stopAudioOnDisconnect -> SessionEndAudioAction.STOP_ALL
    feedingCar -> SessionEndAudioAction.PAUSE_IF_FEEDING_CAR
    else -> SessionEndAudioAction.NONE
}

/** True when a platform [PlaybackState] code represents active or transitional playback that should be stopped. */
internal fun isPlaybackStateActiveForStop(state: Int): Boolean = state in ACTIVE_PLAYBACK_STATES

private val ACTIVE_PLAYBACK_STATES = setOf(
    PlaybackState.STATE_PLAYING,
    PlaybackState.STATE_BUFFERING,
    PlaybackState.STATE_CONNECTING,
    PlaybackState.STATE_FAST_FORWARDING,
    PlaybackState.STATE_REWINDING,
)

private val MEDIA_USAGE_ATTRIBUTES = setOf(
    AudioAttributes.USAGE_MEDIA,
    AudioAttributes.USAGE_GAME,
    AudioAttributes.USAGE_UNKNOWN,
)

/**
 * Pauses the current playback when the car session ends while its audio was going to the car,
 * as players do when any audio output disappears; otherwise it would fall back to the phone speaker.
 */
internal fun pauseIfFeedingCar(media: MediaHub, feedingCar: Boolean) {
    if (feedingCar && media.playback.value?.playWanted == true) media.pause()
}

/**
 * Handles session-end audio shutdown according to [stopAudioOnDisconnect].
 *
 * When [stopAudioOnDisconnect] is enabled (default):
 * 1. Stops/pauses AARE's bound [MediaHub] connection and all tracked [MediaSessionManager] sessions.
 * 2. Directly queries `MediaSessionManager.getActiveSessions` (when Notification Access is granted)
 *    to pause & stop every active media controller immediately.
 * 3. Sends `ACTION_AUDIO_BECOMING_NOISY`, dispatches `KEYCODE_MEDIA_PAUSE` + `KEYCODE_MEDIA_STOP`
 *    via `AudioManager.dispatchMediaKeyEvent` when audio playback is active, and acquires + abandons
 *    exclusive `AUDIOFOCUS_GAIN` so apps without a `MediaSession` (games, WebViews, browsers, custom
 *    players) also stop playing immediately.
 * 4. If any app in [candidatePackages] still holds an active playback stream (or when privileged
 *    shell/direct mode is available and an app was actively playing), stops lingering audio packages cleanly.
 */
internal fun handleSessionEndAudio(
    context: Context,
    media: MediaHub,
    stopAudioOnDisconnect: Boolean,
    feedingCar: Boolean,
    candidatePackages: Set<String> = emptySet(),
) {
    when (decideSessionEndAudioAction(stopAudioOnDisconnect, feedingCar)) {
        SessionEndAudioAction.NONE -> return
        SessionEndAudioAction.PAUSE_IF_FEEDING_CAR -> {
            pauseIfFeedingCar(media, feedingCar = true)
            return
        }
        SessionEndAudioAction.STOP_ALL -> stopAllPlayingAudioApps(context, media, candidatePackages)
    }
}

internal fun stopAllPlayingAudioApps(
    context: Context,
    media: MediaHub,
    candidatePackages: Set<String> = emptySet(),
) {
    val appCtx = context.applicationContext
    val selfPkg = appCtx.packageName
    val playedPackages = LinkedHashSet<String>()

    media.playback.value?.takeIf { it.playing }?.packageName?.takeIf { it.isNotBlank() && it != selfPkg }?.let {
        playedPackages += it
    }

    // 1. Stop/pause via MediaHub (bound Media3 browser + tracked sessions)
    runCatching { media.stopAll() }

    // 2. Stop/pause every active platform MediaController via MediaSessionManager
    runCatching {
        val msm = appCtx.getSystemService(MediaSessionManager::class.java)
        if (msm != null) {
            val listener = ComponentName(appCtx, CarNotificationListener::class.java)
            val controllers = msm.getActiveSessions(listener)
            for (controller in controllers) {
                val pkg = controller.packageName
                if (pkg.isNullOrBlank() || pkg == selfPkg) continue
                val st = controller.playbackState?.state ?: PlaybackState.STATE_NONE
                if (isPlaybackStateActiveForStop(st)) {
                    playedPackages += pkg
                    runCatching { controller.transportControls.pause() }
                    runCatching { controller.transportControls.stop() }
                }
            }
        }
    }

    // 3. System-level AudioManager stop: AUDIO_BECOMING_NOISY + media key events + transient exclusive AudioFocus
    val am = appCtx.getSystemService(AudioManager::class.java)
    if (am != null) {
        val hasActiveMediaTrack = hasActiveMediaPlaybackConfig(am) || am.isMusicActive || playedPackages.isNotEmpty()

        runCatching {
            appCtx.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        }

        if (hasActiveMediaTrack) {
            dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_PAUSE)
            dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_STOP)
        }

        // Request and release exclusive AUDIOFOCUS_GAIN so any non-MediaSession player (WebView, game, raw AudioTrack)
        // receives AUDIOFOCUS_LOSS and halts playback instead of continuing on the phone speaker.
        requestAndAbandonExclusiveAudioFocus(am)
    }

    // 4. Privileged force-stop fallback for standalone/foreground audio apps that ignore focus & media keys
    val toForceCheck = (playedPackages + candidatePackages)
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != selfPkg && !isProtectedSystemPackage(it) }
        .toSet()

    if (toForceCheck.isNotEmpty() && am != null && AppLauncher.available(appCtx)) {
        Thread {
            runCatching {
                // Give polite pause/stop callbacks 350ms to settle cleanly first
                Thread.sleep(350L)
                val stillPlaying = hasActiveMediaPlaybackConfig(am) || am.isMusicActive
                if (!stillPlaying) return@Thread
                val launcher = AppLauncher(appCtx, key = "stop_audio")
                try {
                    if (launcher.connect()) {
                        launcher.stopAudioPackages(toForceCheck.toList())
                    }
                } finally {
                    launcher.release()
                }
            }.onFailure { Log.w(TAG, "Privileged audio stop fallback failed: ${it.message}") }
        }.apply { isDaemon = true; name = "aare-stop-audio" }.start()
    }

    DiagLog.add("car disconnected: stopped active audio playback")
}

private fun hasActiveMediaPlaybackConfig(am: AudioManager): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return am.isMusicActive
    return runCatching {
        am.activePlaybackConfigurations.any { cfg: AudioPlaybackConfiguration ->
            cfg.audioAttributes?.usage in MEDIA_USAGE_ATTRIBUTES
        }
    }.getOrDefault(am.isMusicActive)
}

private fun dispatchMediaKey(am: AudioManager, keyCode: Int) {
    runCatching {
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }
}

private fun requestAndAbandonExclusiveAudioFocus(am: AudioManager) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener {}
                .build()
            am.requestAudioFocus(req)
            am.abandonAudioFocusRequest(req)
        } else {
            val listener = AudioManager.OnAudioFocusChangeListener {}
            @Suppress("DEPRECATION")
            am.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(listener)
        }
    }
}

internal fun isProtectedSystemPackage(pkg: String): Boolean =
    pkg == "android" ||
        pkg == "com.android.systemui" ||
        pkg == "com.android.bluetooth" ||
        pkg == "com.android.phone" ||
        pkg == "com.android.server.telecom" ||
        pkg == "com.google.android.gms" ||
        pkg == "moe.shizuku.privileged.api"

private const val TAG = "AareSessionEndMedia"

/**
 * Whether the phone's music, paused while a mic was open, may play again. Not when the phone's
 * output fell back to its own speaker meanwhile: walking away from the car while voice typing,
 * or the car switching off, drops its Bluetooth before the Wi-Fi session ends, and playing then
 * would come out of the phone. A phone that played on its speaker all along (a car without
 * Bluetooth audio, where the sound reaches the car by capture) still plays again.
 */
internal fun mayResumeAfterMic(speakerAtPause: Boolean, speakerNow: Boolean): Boolean = speakerAtPause || !speakerNow

/** Whether the phone's music goes to its own speaker now (no Bluetooth, wired or USB output). */
internal fun mediaOnPhoneSpeaker(audioManager: android.media.AudioManager?): Boolean {
    audioManager ?: return false
    return runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val music = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).build()
            // Empty while a route changes over: not known to be the speaker.
            val devices = audioManager.getAudioDevicesForAttributes(music)
            devices.isNotEmpty() && devices.all { it.type in SPEAKERS }
        } else {
            audioManager.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).none { it.type in EXTERNAL_OUTPUTS }
        }
    }.getOrDefault(false)
}

@Suppress("InlinedApi") // plain ints: older phones never report them
private val SPEAKERS = setOf(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE)

/** Outputs music can go to other than the phone's speaker (not SCO: calls only). */
@Suppress("InlinedApi") // plain ints: older phones never report them
private val EXTERNAL_OUTPUTS = setOf(
    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, android.media.AudioDeviceInfo.TYPE_BLE_HEADSET,
    android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER, android.media.AudioDeviceInfo.TYPE_HEARING_AID,
    android.media.AudioDeviceInfo.TYPE_USB_ACCESSORY,
    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    android.media.AudioDeviceInfo.TYPE_USB_DEVICE, android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
    android.media.AudioDeviceInfo.TYPE_LINE_ANALOG, android.media.AudioDeviceInfo.TYPE_LINE_DIGITAL,
    android.media.AudioDeviceInfo.TYPE_HDMI, android.media.AudioDeviceInfo.TYPE_AUX_LINE,
)
