package app.aether.player

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import app.aether.core.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The song's current line in the media notification, in the artist's place. Works only while the
 * setting is on and the song has timed lines; it wakes for the next line while music plays, and not
 * at all while paused. Nothing is saved, so a restart can't show an old line.
 */
internal class NotificationLyrics(
    private val scope: CoroutineScope,
    private val enabled: StateFlow<Boolean>,
    private val cuesFor: (Track) -> Flow<List<LyricCue>>,
) : Player.Listener {
    private var player: SessionPlayer? = null
    private var songId: String? = null
    private var cues: List<LyricCue> = emptyList()
    private var loading: Job? = null
    private var ticking: Job? = null

    fun start() {
        scope.launch { enabled.collect { follow() } }
    }

    /** Called with the session's player, and again whenever Automix hands the session to the other one. */
    fun attach(next: SessionPlayer) {
        player?.removeListener(this)
        player = next
        next.addListener(this)
        follow()
    }

    private fun follow() {
        val item = player?.currentMediaItem
        val id = item?.mediaId?.takeIf { enabled.value }
        if (id != songId) {
            songId = id
            loading?.cancel()
            cues = emptyList()
            val track = if (id != null) item?.toTrack() else null
            if (track != null) loading = scope.launch {
                cuesFor(track).collect {
                    cues = it
                    tick()
                }
            }
        }
        tick()
    }

    // Launched, never run inside a player callback: what it announces reaches the same listeners.
    private fun tick() {
        ticking?.cancel()
        ticking = scope.launch {
            while (true) {
                val session = player ?: break
                val id = songId
                if (id == null || cues.isEmpty() || session.currentMediaItem?.mediaId != id) {
                    session.showLyric(null, null)
                    break
                }
                val position = session.currentPosition
                val moment = momentAt(cues, position)
                session.showLyric(id, moment.text)
                if (!session.isPlaying) break
                val next = moment.nextMs ?: (position + LONGEST_SLEEP_MS)
                val speed = session.playbackParameters.speed.coerceAtLeast(0.1f)
                // Capped, so a clock that drifts (a TV's, say) is read again soon.
                delay(((next - position) / speed).toLong().coerceIn(50L, LONGEST_SLEEP_MS))
            }
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = follow()
    override fun onTimelineChanged(timeline: Timeline, reason: Int) = follow()
    override fun onIsPlayingChanged(isPlaying: Boolean) = tick()
    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) = tick()
    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) = tick()

    // The engine's own metadata (a file's tags, read mid-song) would put the artist back over the line.
    override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
        val session = player ?: return
        if (!session.announcing && session.hasLyric) scope.launch { session.announceMetadata() }
    }

    private companion object {
        const val LONGEST_SLEEP_MS = 1_000L
    }
}
