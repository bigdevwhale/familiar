package app.familiar

import app.familiar.data.Backup
import app.familiar.data.Book
import app.familiar.data.Quote
import app.familiar.data.Shelf
import app.familiar.data.Snapshot
import app.familiar.ui.books.Lottery
import app.familiar.ui.pix.Moves
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The lottery from any shelf and from a cycle's start (#98, #101), pieces moved in the den (#96), pictures with notes (#100). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WinterTest {
    private fun book(id: Long, shelf: Shelf, series: String = "", volume: Int? = null, tags: String = "") =
        Book(id = id, title = "B$id", pages = 100, genre = "FANTASY", shelf = shelf.name, added = id, series = series, volume = volume, tags = tags)

    @Test fun aCycleIsDrawnFromItsFirstVolumeNotYetRead() {
        val books = listOf(
            book(1, Shelf.DONE, "Discworld", 1),
            book(2, Shelf.WANT, "Discworld", 2),
            book(3, Shelf.WANT, "Discworld", 3),
            book(4, Shelf.WANT),
            // Its first volume is being read: neither of the next comes up.
            book(5, Shelf.READING, "Witcher", 1),
            book(6, Shelf.WANT, "Witcher", 2),
        )
        assertEquals(listOf(2L, 4L), Lottery.pool(books).map { it.id })
    }

    @Test fun withNothingElseLeftAnyVolumeCanComeUp() {
        val books = listOf(book(1, Shelf.READING, "Dune", 1), book(2, Shelf.WANT, "Dune", 2))
        assertEquals(listOf(2L), Lottery.pool(books).map { it.id })
    }

    @Test fun anOwnShelfOffersWhatIsStillToReadOnIt() {
        val books = listOf(
            book(1, Shelf.WANT, tags = "Winter"),
            book(2, Shelf.PAUSED, tags = "Winter\nCosy"),
            book(3, Shelf.DONE, tags = "Winter"),
            book(4, Shelf.READING, tags = "Winter"),
            book(5, Shelf.WANT),
        )
        assertEquals(listOf(1L, 2L), Lottery.pool(books, "Winter").map { it.id })
        assertEquals(listOf(1L, 5L), Lottery.pool(books).map { it.id })
    }

    @Test fun movesKeepTheirPlaces() {
        val m = Moves.NONE.with("FIREPLACE", 3 to -2).with("season_fir", -10 to 0)
        assertEquals(m, Moves.parse(m.encode()))
        assertNull(m.with("FIREPLACE", null)["FIREPLACE"])
        // Put back where it was drawn, a piece is forgotten.
        assertNull(m.with("season_fir", 0 to 0)["season_fir"])
        assertEquals(Moves.NONE, Moves.parse(setOf("junk", "A|x,1", "|1,2")))
    }

    @Test fun aNotesPictureAndABooksDescriptionTravelWithTheBackup() {
        val own = "file:///old/covers/own-7.jpg"
        val books = listOf(Book(id = 1, title = "A", pages = 100, genre = "FANTASY", added = 0, about = "A boy and a dragon."))
        val quotes = listOf(Quote(id = 1, bookId = 1, text = "", at = 0, note = true, picture = own))
        val json = Backup.encode(Snapshot(books, emptyList(), emptyList(), quotes = quotes)) { if (it == own) byteArrayOf(9) else null }
        var got: ByteArray? = null
        val back = Backup.decode(json) { url, bytes -> got = bytes; if (url == own) "file:///new/own-7.jpg" else url }
        assertArrayEquals(byteArrayOf(9), got)
        assertEquals("A boy and a dragon.", back.books.single().about)
        assertEquals("file:///new/own-7.jpg", back.quotes.single().picture)
    }
}
