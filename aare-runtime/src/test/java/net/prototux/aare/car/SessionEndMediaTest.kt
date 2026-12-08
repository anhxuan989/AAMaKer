package net.prototux.aare.car

import android.media.session.PlaybackState
import net.prototux.aare.SettingsBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionEndMediaTest {

    @Test
    fun decideSessionEndAudioActionStopsAllWhenEnabledRegardlessOfAudioChannel() {
        assertEquals(
            SessionEndAudioAction.STOP_ALL,
            decideSessionEndAudioAction(stopAudioOnDisconnect = true, feedingCar = true),
        )
        assertEquals(
            SessionEndAudioAction.STOP_ALL,
            decideSessionEndAudioAction(stopAudioOnDisconnect = true, feedingCar = false),
        )
    }

    @Test
    fun decideSessionEndAudioActionFallsBackToPauseIfFeedingCarWhenDisabled() {
        assertEquals(
            SessionEndAudioAction.PAUSE_IF_FEEDING_CAR,
            decideSessionEndAudioAction(stopAudioOnDisconnect = false, feedingCar = true),
        )
        assertEquals(
            SessionEndAudioAction.NONE,
            decideSessionEndAudioAction(stopAudioOnDisconnect = false, feedingCar = false),
        )
    }

    @Test
    fun isPlaybackStateActiveForStopMatchesPlayingAndTransitionalStatesOnly() {
        assertTrue(isPlaybackStateActiveForStop(PlaybackState.STATE_PLAYING))
        assertTrue(isPlaybackStateActiveForStop(PlaybackState.STATE_BUFFERING))
        assertTrue(isPlaybackStateActiveForStop(PlaybackState.STATE_CONNECTING))
        assertTrue(isPlaybackStateActiveForStop(PlaybackState.STATE_FAST_FORWARDING))
        assertTrue(isPlaybackStateActiveForStop(PlaybackState.STATE_REWINDING))

        assertFalse(isPlaybackStateActiveForStop(PlaybackState.STATE_PAUSED))
        assertFalse(isPlaybackStateActiveForStop(PlaybackState.STATE_STOPPED))
        assertFalse(isPlaybackStateActiveForStop(PlaybackState.STATE_NONE))
        assertFalse(isPlaybackStateActiveForStop(PlaybackState.STATE_ERROR))
    }

    @Test
    fun isProtectedSystemPackageProtectsCoreAndroidServicesButAllowsUserMediaApps() {
        assertTrue(isProtectedSystemPackage("android"))
        assertTrue(isProtectedSystemPackage("com.android.systemui"))
        assertTrue(isProtectedSystemPackage("com.android.bluetooth"))
        assertTrue(isProtectedSystemPackage("com.google.android.gms"))
        assertTrue(isProtectedSystemPackage("moe.shizuku.privileged.api"))

        assertFalse(isProtectedSystemPackage("com.spotify.music"))
        assertFalse(isProtectedSystemPackage("com.google.android.youtube"))
        assertFalse(isProtectedSystemPackage("com.zing.mp3"))
    }

    @Test
    fun stopAudioOnDisconnectIsAllowedAndNotBlockedInSettingsBackup() {
        assertEquals(SettingsBackup.Type.BOOLEAN, SettingsBackup.ALLOWED["stop_audio_on_disconnect"])
        assertFalse("stop_audio_on_disconnect" in SettingsBackup.BLOCKED)
        assertTrue(SettingsBackup.ALLOWED.keys.intersect(SettingsBackup.BLOCKED).isEmpty())
    }
}
