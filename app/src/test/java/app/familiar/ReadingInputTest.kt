package app.familiar

import app.familiar.data.Ritual
import app.familiar.ui.ritual.hasReading
import app.familiar.ui.ritual.validPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingInputTest {
    private val candle = Ritual(1, 1_000L, 185, 185, 0)

    @Test fun summaryTimeIsNotReadingTime() {
        val stopped = candle.stop(61_000L)
        assertTrue(stopped.paused)
        assertEquals(61_000L, stopped.endAt(181_000L))
        assertEquals(60_000L, stopped.elapsed(181_000L))
        assertEquals(stopped, stopped.stop(181_000L))
        val continued = stopped.continueReading(181_000L)
        assertFalse(continued.paused)
        assertEquals(90_000L, continued.elapsed(211_000L))
        assertEquals(90_000L, continued.stop(211_000L).elapsed(400_000L))
    }

    @Test fun stoppingWhilePausedDoesNotDoubleCountPauses() {
        val stopped = candle.pause(31_000L).stop(61_000L)
        assertEquals(30_000L, stopped.elapsed(125_000L))
        val continued = stopped.continueReading(181_000L)
        assertTrue(continued.paused)
        assertEquals(40_000L, continued.resume(201_000L).elapsed(211_000L))
    }

    @Test fun listeningHonoursSleepAndStopsDuringSummary() {
        val timer = candle.copy(listen = true, sleepAt = 91_000L)
        assertEquals(90_000L, timer.stop(151_000L).elapsed(181_000L))
        val stopped = timer.stop(61_000L)
        assertEquals(60_000L, stopped.elapsed(181_000L))
        val continued = stopped.continueReading(181_000L)
        assertEquals(211_000L, continued.sleepAt)
        assertEquals(90_000L, continued.elapsed(241_000L))
    }

    @Test fun positionMustBeBetweenBookmarkAndEnd() {
        assertFalse(validPosition(185, 662, 184, null))
        assertTrue(validPosition(185, 662, 185, null))
        assertTrue(validPosition(185, 662, 662, 100))
        assertFalse(validPosition(185, 662, 999, null))
        assertFalse(validPosition(185, 662, 662, 101))
    }

    @Test fun emptyLogNeedsProgressTimeOrFinish() {
        assertFalse(hasReading(185, 185, null, false))
        assertFalse(hasReading(185, 185, 0, false))
        assertTrue(hasReading(185, 186, null, false))
        assertTrue(hasReading(185, 185, 5, false))
        assertTrue(hasReading(185, 185, 0, true))
    }
}
