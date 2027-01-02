package app.aether

import app.aether.core.lyrics.Lyrics
import app.aether.core.lyrics.LyricsFormatter
import app.aether.core.lyrics.LyricsRequest
import app.aether.core.model.Track
import app.aether.player.LyricCue
import app.aether.ui.player.isVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** How a song's lyrics are asked for and filed: one way, so the notification finds what the screen kept. */
internal fun lyricsRequestOf(track: Track) =
    LyricsRequest(key = track.id.toString(), title = track.title, artist = track.artistLine, album = track.album?.title, durationMs = track.durationMs)

/** The timed lines already on the phone for [track], and again whenever new words are kept. */
internal fun notificationCues(container: Container, track: Track): Flow<List<LyricCue>> =
    container.lyrics.found
        .map { cuesNow(container, track) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

// The same order of choice as the lyrics view (wordsFor), without ever asking a library.
private suspend fun cuesNow(container: Container, track: Track): List<LyricCue> {
    if (track.isVideo) return emptyList()
    suspend fun fromFile() = container.localLyrics.of(track)?.let { LyricsFormatter.forPlayback(it.lyrics, track.durationMs, track.title) }
    val onPhone = track.id.source == container.local.id
    val lyrics = (if (onPhone) fromFile() else null)
        ?: container.lyrics.peek(lyricsRequestOf(track))?.lyrics
        // Asked of a song not kept, LocalLyrics would remember "none" even after it is kept.
        ?: (if (!onPhone && container.downloads.keptFile(track.id) != null) fromFile() else null)
    // Estimated times are paced across the song, not synced: the notification stays as it was.
    val synced = (lyrics as? Lyrics.Synced)?.takeIf { !it.estimated } ?: return emptyList()
    return synced.lines.map { LyricCue(it.startMs, it.text, it.endMs) }.sortedBy { it.startMs }
}
