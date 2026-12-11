package app.familiar

import app.familiar.data.Reading
import app.familiar.domain.Ages
import app.familiar.domain.Form
import app.familiar.domain.Genre
import app.familiar.domain.Sittings
import app.familiar.domain.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Growth past ancient and the change of form (#132), and moving a sitting (#116). */
class GrowthTest {
    @Test fun agesComeEveryStepPastAncient() {
        assertEquals(0, Ages.of(3999))
        assertEquals(1, Ages.of(4000))
        assertEquals(1, Ages.of(7999))
        assertEquals(2, Ages.of(8000))
        assertEquals(12000, Ages.next(8000))
        assertEquals(0.5f, Ages.progress(10000), 0.001f)
        assertEquals(0.25f, Stage.progress(5000), 0.001f)
        assertEquals("XIV", Ages.roman(14))
        assertEquals("IX", Ages.roman(9))
    }

    @Test fun aLongStretchOfOtherBooksChangesTheForm() {
        val old = List(20) { Genre.FANTASY to 100 }
        val now = List(16) { Genre.MYSTERY to 100 }
        assertEquals(Form.SHADOW, Form.drift(Form.ASTRAL, old + now))
    }

    @Test fun aFewOtherBooksDoNot() {
        val old = List(20) { Genre.FANTASY to 100 }
        assertNull(Form.drift(Form.ASTRAL, old + List(5) { Genre.MYSTERY to 100 }))
        // Mixed reading: the current form still has its share.
        assertNull(Form.drift(Form.ASTRAL, old + List(8) { Genre.MYSTERY to 100 } + List(8) { Genre.SCIFI to 100 }))
        // Too little read so far to judge.
        assertNull(Form.drift(Form.ASTRAL, List(10) { Genre.MYSTERY to 100 }))
        assertNull(Form.drift(Form.NONE, List(30) { Genre.MYSTERY to 100 }))
    }

    @Test fun aMovedSittingKeepsItsTimeOfDay() {
        val zone: ZoneId = ZoneOffset.ofHours(3)
        val start = LocalDate.of(2026, 12, 10).atTime(21, 30).atZone(zone).toInstant().toEpochMilli()
        val r = Reading(bookId = 1, petId = 1, start = start, end = start + 40 * 60_000, fromPage = 10, toPage = 40, mana = 30, timed = true)
        val m = Sittings.moved(r, LocalDate.of(2026, 12, 7), zone)
        assertEquals(start - 3 * 86_400_000L, m.start)
        assertEquals(40 * 60_000L, m.end - m.start)
        assertEquals(30, m.mana)
    }
}
