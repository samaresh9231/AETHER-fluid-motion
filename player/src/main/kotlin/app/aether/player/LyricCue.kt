package app.aether.player

/** One timed line: sung from [startMs], until [endMs] when the provider says. Blank [text] is a gap. */
data class LyricCue(val startMs: Long, val text: String, val endMs: Long? = null)

/** What the notification says at a position, and the position at which that may next change. */
data class LyricMoment(val text: String?, val nextMs: Long?)

/** How long a finished line stays up before the artist's name comes back. */
private const val HOLD_MS = 4_000L

/** [cues] in order of start. Before the first line, in a gap, or long after a line ends: no text. */
fun momentAt(cues: List<LyricCue>, positionMs: Long): LyricMoment {
    var low = 0
    var high = cues.size
    while (low < high) {
        val mid = (low + high) ushr 1
        if (cues[mid].startMs <= positionMs) low = mid + 1 else high = mid
    }
    val next = cues.getOrNull(low)?.startMs
    val line = cues.getOrNull(low - 1) ?: return LyricMoment(null, next)
    val until = line.endMs?.let { it + HOLD_MS }
    if (until != null && positionMs >= until) return LyricMoment(null, next)
    val change = listOfNotNull(next, until).minOrNull()
    return LyricMoment(line.text.trim().ifEmpty { null }, change)
}
