package app.aether.player

import org.junit.Test
import kotlin.test.assertEquals

class LyricCueTest {
    private val cues = listOf(LyricCue(1_000, "one", 2_000), LyricCue(10_000, ""), LyricCue(12_000, "two"))

    @Test fun beforeTheFirstLine() = assertEquals(LyricMoment(null, 1_000), momentAt(cues, 0))
    @Test fun onALine() = assertEquals(LyricMoment("one", 6_000), momentAt(cues, 1_000))
    @Test fun longAfterALine() = assertEquals(LyricMoment(null, 10_000), momentAt(cues, 6_000))
    @Test fun inAGap() = assertEquals(LyricMoment(null, 12_000), momentAt(cues, 11_000))
    @Test fun onTheLastLine() = assertEquals(LyricMoment("two", null), momentAt(cues, 99_000))
}
