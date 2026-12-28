package app.aether.player

/**
 * How loud the music being heard is, for screens that move with it. Read from the session player's own
 * [AudioMeter], so it asks for no permission. -1 where nothing is measured (bit-perfect, a TV).
 */
object LiveLevels {
    /** The meter of the player being heard; the service keeps it. */
    @Volatile
    internal var meter: AudioMeter? = null

    /** Meters measure for as long as this is open. */
    fun watch(): AutoCloseable {
        AudioMeter.watchers.incrementAndGet()
        var open = true
        return AutoCloseable {
            if (open) {
                open = false
                AudioMeter.watchers.decrementAndGet()
            }
        }
    }

    fun loudness(positionMs: Long): Float = meter?.levelAt(positionMs) ?: -1f

    fun bass(positionMs: Long): Float = meter?.bassAt(positionMs) ?: -1f
}
