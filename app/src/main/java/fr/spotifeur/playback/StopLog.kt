package fr.spotifeur.playback

import androidx.media3.common.Player
import fr.spotifeur.data.NetworkMonitor
import fr.spotifeur.data.diagnostics.DiagnosticLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One line in the diagnostic log each time the music stops, with what stopped it. Errors are logged elsewhere. */
internal class StopLog(private val player: Player, private val scope: CoroutineScope) : Player.Listener {
    private var stall: Job? = null

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!playWhenReady) note("paused by ${pauseReason(reason)}")
    }

    override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
        if (playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE && player.playWhenReady)
            note("held, suppression=$playbackSuppressionReason")
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        stall?.cancel()
        if (!player.playWhenReady) return
        when (playbackState) {
            Player.STATE_ENDED -> note("queue ended")
            Player.STATE_IDLE -> note("player idle error=${player.playerError?.errorCodeName}")
            Player.STATE_BUFFERING -> stall = scope.launch {
                delay(STALL_MS)
                if (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING) note("still buffering after ${STALL_MS / 1000}s")
            }
        }
    }

    private fun note(what: String) = DiagnosticLog.record("stop",
        "$what at=${player.currentPosition / 1000}s online=${NetworkMonitor.online.value}")

    companion object {
        private const val STALL_MS = 15_000L

        fun pauseReason(reason: Int) = when (reason) {
            Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> "a button (screen, notification or headset)"
            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> "another app taking the sound"
            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> "headphones or speaker disconnected"
            Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> "end of track"
            else -> "reason=$reason"
        }
    }
}
