package app.familiar

import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import androidx.room.Room
import app.familiar.data.Bond
import app.familiar.data.Covers
import app.familiar.data.FamiliarDatabase
import app.familiar.data.Import
import app.familiar.data.Person
import app.familiar.data.Quote
import app.familiar.domain.Cast
import app.familiar.domain.Genre
import app.familiar.domain.Web
import app.familiar.widget.QuoteWidget
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.hypot

/** 1.28: bonds both ways and in one's own words, the wide map, a quote a day, upright photos, comics. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TiesTest {
    private fun person(id: Long, x: Float? = null, y: Float? = null) = Person(id, 1, "P$id", at = id, x = x, y = y)
    private fun bond(id: Long, a: Long, b: Long, label: String = "", kind: String = "OTHER", mutual: Boolean = false, icon: String = "", argb: Long = 0) =
        Bond(id, 1, a, b, label, kind, mutual, icon, argb)

    private fun db() = Room.inMemoryDatabaseBuilder(org.robolectric.RuntimeEnvironment.getApplication(), FamiliarDatabase::class.java).allowMainThreadQueries().build()

    @Test fun aMutualBondTakesThePlaceOfTheOneDrawnBack() = runBlocking {
        val db = db(); val dao = db.dao()
        dao.saveBond(bond(0, 1, 2, kind = "FRIEND"))
        dao.saveBond(bond(0, 2, 1, kind = "FRIEND"))
        dao.saveBond(bond(0, 2, 1, kind = "RIVAL"))
        assertEquals(3, dao.bonds().size)
        dao.saveBond(dao.bonds().first { it.fromId == 1L }.copy(mutual = true))
        assertEquals(listOf("FRIEND" to true, "RIVAL" to false), dao.bonds().map { it.kind to it.mutual })
        db.close()
    }

    @Test fun aGlyphGoesToEveryBondInTheSameWords() = runBlocking {
        val db = db(); val dao = db.dao()
        dao.saveBond(bond(0, 1, 2, "напарники"))
        dao.saveBond(bond(0, 3, 4, " Напарники"))
        dao.saveBond(bond(0, 3, 5, "коллеги"))
        dao.saveBond(bond(0, 5, 6, "напарники", icon = "GROUPS", argb = 0xFF5DB37E))
        assertEquals(listOf("GROUPS", "GROUPS", "", "GROUPS"), dao.bonds().map { it.icon })
        val own = Cast.ownTies(dao.bonds())
        assertEquals(listOf("напарники", "коллеги"), own.map { it.label.trim().lowercase() })
        assertEquals("GROUPS", own.first().icon)
        db.close()
    }

    @Test fun aBigCastStandsApartAndTheBoundTogether() {
        val people = (1L..30L).map { person(it) }
        // Five families of six.
        val bonds = people.flatMap { p -> people.filter { it.id > p.id && (it.id - 1) / 6 == (p.id - 1) / 6 }.map { bond(p.id * 100 + it.id, p.id, it.id) } }
        val at = Web.places(people, bonds)
        assertEquals(30, at.size)
        val all = at.values.toList()
        for (i in all.indices) for (j in i + 1 until all.size) assertTrue("$i on $j", abs(all[i].x - all[j].x) > 90 || abs(all[i].y - all[j].y) > 85)
        fun far(a: Long, b: Long) = hypot(at[a]!!.x - at[b]!!.x, at[a]!!.y - at[b]!!.y).toDouble()
        val kin = bonds.map { far(it.fromId, it.toId) }.average()
        val rest = people.flatMap { a -> people.filter { it.id > a.id && (it.id - 1) / 6 != (a.id - 1) / 6 }.map { far(a.id, it.id) } }.average()
        assertTrue("$kin $rest", kin * 1.8 < rest)
        val again = Web.places(people, bonds)
        assertTrue(people.all { at[it.id]!!.x == again[it.id]!!.x && at[it.id]!!.y == again[it.id]!!.y })
    }

    @Test fun thoseTheReaderPutStayAndANewcomerFindsRoom() {
        val people = listOf(person(1, 0f, 0f), person(2, 300f, -40f), person(3))
        val at = Web.places(people, listOf(bond(1, 1, 2), bond(2, 3, 2)))
        assertEquals(0f, at[1]!!.x); assertEquals(300f, at[2]!!.x); assertEquals(-40f, at[2]!!.y)
        assertTrue(hypot(at[3]!!.x - 300f, at[3]!!.y + 40f) < hypot(at[3]!!.x, at[3]!!.y))
        assertTrue(Web.places(emptyList(), emptyList()).isEmpty())
        assertEquals(1, Web.places(listOf(person(9)), emptyList()).size)
    }

    @Test fun aQuoteADayFavouritesFirst() {
        val day = LocalDate.of(2026, 12, 26)
        val lines = (1L..6L).map { Quote(id = it, bookId = 1, text = "q$it", at = 0) }
        assertNull(QuoteWidget.of(emptyList(), day))
        assertNull(QuoteWidget.of(listOf(lines[0].copy(note = true)), day))
        assertEquals(QuoteWidget.of(lines, day), QuoteWidget.of(lines.reversed(), day))
        assertTrue((0L..60L).mapNotNull { QuoteWidget.of(lines, day.plusDays(it))?.id }.toSet().size == 6)
        assertTrue((0L..60L).all { QuoteWidget.of(lines, day.plusDays(it)) == QuoteWidget.of(lines, day.plusDays(it)) })
        val starred = lines.map { it.copy(fav = it.id == 4L) }
        assertTrue((0L..20L).all { QuoteWidget.of(starred, day.plusDays(it))!!.id == 4L })
    }

    @Test fun aPhotoLyingDownIsStoodUp() {
        val bmp = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE); for (y in 0 until 20) for (x in 0 until 10) setPixel(x, y, Color.RED) }
        val up = Covers.turned(bmp, ExifInterface.ORIENTATION_ROTATE_90)
        assertEquals(20 to 40, up.width to up.height)
        // What was on the left is at the top once it's turned clockwise.
        assertEquals(Color.RED, up.getPixel(10, 3)); assertEquals(Color.BLUE, up.getPixel(10, 30))
        val down = Covers.turned(bmp, ExifInterface.ORIENTATION_ROTATE_270)
        assertEquals(Color.RED, down.getPixel(10, 36))
        assertEquals(bmp, Covers.turned(bmp, ExifInterface.ORIENTATION_NORMAL))
        for (mark in 2..8) Covers.turned(bmp, mark).let { assertEquals(mark >= 5, it.height > it.width) }
    }

    @Test fun comicsAreAGenre() {
        assertEquals(Genre.COMICS, Import.genre("Манга"))
        assertEquals(Genre.COMICS, Import.genre("Фэнтези-манга; Фэнтези"))
        assertEquals(Genre.COMICS, Import.genre("Comics & Graphic Novels"))
        assertNotEquals(Genre.COMICS, Import.genre("Фэнтези"))
        assertTrue(Genre.comics(Genre.OTHER.name, "Манга"))
        assertTrue(Genre.comics(Genre.COMICS.name, ""))
        assertFalse(Genre.comics(Genre.FANTASY.name, "Тёмное фэнтези"))
    }

    @Test fun thePlaythingsComeToRest() {
        assertTrue((0..30).any { abs(app.familiar.ui.pix.Room.roll(it / 10f)) > 1.5f })
        assertEquals(0f, app.familiar.ui.pix.Room.roll(4.5f)); assertEquals(0f, app.familiar.ui.pix.Room.roll(600f))
    }
}
