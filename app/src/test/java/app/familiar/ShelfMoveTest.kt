package app.familiar

import app.familiar.data.Book
import app.familiar.data.Settings
import app.familiar.ui.books.Browse
import app.familiar.ui.books.Decor
import app.familiar.ui.books.ShelfMove
import app.familiar.ui.books.Sort
import app.familiar.ui.books.Spines
import app.familiar.ui.books.floatingByRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Carrying books and figurines along the shelf of spines: they stand where they were put (#158, #160). */
class ShelfMoveTest {
    private fun book(id: Long, series: String = "", pose: String = "") =
        Book(id = id, title = "Book $id", pages = 100, genre = "FANTASY", added = 100 - id, thick = 42, tall = 160, place = id.toInt(), series = series, volume = id.toInt().takeIf { series.isNotEmpty() }, pose = pose)

    private fun rows(books: List<Book>, s: Settings = Settings(), room: Int = 300) = Spines.planks(
        Spines.groups(books, decor = Decor.parse(s.shelfDecor), breaks = s.shelfBreaks.map { it.toLong() }.toSet()), room)

    private fun ids(rows: List<List<Spines.Group>>) = rows.map { r -> r.flatMap { it.books }.map { it.id } }

    /** The shelf as it's drawn after [carried] is put by [by]. */
    private fun after(books: List<Book>, carried: Long, by: Long, after: Boolean, s: Settings = Settings()): Pair<List<List<Long>>, Settings> {
        val m = ShelfMove.of(rows(books, s), books.first { it.id == carried }, books.first { it.id == by }, after)!!
        val now = m.keepRows(s)
        return ids(rows(Browse(sort = Sort.MANUAL).apply(m.places(books), emptyList()), now)) to now
    }

    private val loose = (1L..8L).map { book(it) }

    @Test fun aBookStandsWhereItWasPut() {
        assertEquals(listOf(listOf(2L, 3, 4, 5, 6, 1), listOf(7L, 8)), after(loose, 1, 6, true).first)
        assertEquals(listOf(listOf(8L, 1, 2, 3, 4, 5), listOf(6L, 7)), after(loose, 8, 1, false).first)
    }

    @Test fun rowsMadeByHandStayWhereTheyAre() {
        val s = Settings(shelfBreaks = setOf("4", "7"), shelfOptions = mapOf("wall:b4" to "fern", "align:b4" to "right"))
        // The first book of a row carried off: the row still starts there, with its wall.
        val (gone, a) = after(loose, 4, 1, true, s)
        assertEquals(listOf(listOf(1L, 4, 2, 3), listOf(5L, 6), listOf(7L, 8)), gone)
        assertEquals(mapOf("wall:b5" to "fern", "align:b5" to "right"), a.shelfOptions)
        // Put before the first book of a row, it's on that row, not at the end of the one above.
        val (put, b) = after(loose, 1, 4, false, s)
        assertEquals(listOf(listOf(2L, 3), listOf(1L, 4, 5, 6), listOf(7L, 8)), put)
        assertEquals("fern", b.shelfOptions["wall:b1"])
        // The only book of its row put into another doesn't cut that one in two.
        val alone = Settings(shelfBreaks = setOf("4", "5"))
        assertEquals(listOf(1L, 4, 2, 3), after(loose, 4, 1, true, alone).first.first())
    }

    @Test fun aCycleMovesWholeAndNothingIsPutInsideIt() {
        val books = listOf(book(1), book(2, "Novel"), book(3, "Novel"), book(4, "Novel"), book(5), book(6))
        assertEquals(listOf(1L, 5, 2, 3, 4, 6), after(books, 3, 5, true).first.flatten())
        // By a volume: before or after the whole cycle, whichever end is nearer.
        assertEquals(listOf(1L, 6, 2, 3, 4, 5), after(books, 6, 2, true).first.flatten())
        assertEquals(listOf(1L, 2, 3, 4, 6, 5), after(books, 6, 4, false).first.flatten())
        val shown = rows(books)
        assertNull(ShelfMove.of(shown, books[1], books[3], true))
        assertEquals(4L to true, ShelfMove.beside(shown, books[5], books[3], false))
    }

    @Test fun aPileTakesABookInAndLetsItGo() {
        val books = listOf(book(1), book(2, pose = "LIE"), book(3, pose = "LIE"), book(4))
        fun poses(carried: Long, by: Long) = ShelfMove.of(rows(books), books.first { it.id == carried }, books.first { it.id == by }, true)!!.places(books).associate { it.id to it.pose }
        assertEquals("LIE", poses(1, 3)[1L])
        assertEquals("", poses(2, 4)[2L])
    }

    @Test fun hiddenBooksKeepTheirPlaces() {
        val shown = loose.filter { it.id % 2 == 1L }
        val m = ShelfMove.of(rows(shown), shown.first(), shown.last(), true)!!
        assertEquals(listOf(3L, 2, 5, 4, 7, 6, 1, 8), m.places(loose).sortedBy { it.place }.map { it.id })
    }

    @Test fun figurinesStayWithTheRowWhenTheirBookIsCarriedOff() {
        val s = Settings(shelfDecor = "9|2|VIXEN|900|0|100|0|0", shelfBreaks = setOf("5"))
        val (_, now) = after(loose, 2, 8, true, s)
        assertEquals(1L, Decor.parse(now.shelfDecor).single().after)
    }

    @Test fun aFigurineCanBeCarriedToAnyRow() {
        val s = Settings(shelfDecor = "9|1|OWL|940|0|100|0|0", shelfBreaks = setOf("3", "5"))
        val shown = rows(loose, s)
        val floating = floatingByRow(shown, Decor.parse(s.shelfDecor), 360, s)
        val owl = floating.getValue("b1").single()
        for (row in listOf("b3", "b5")) {
            val put = ShelfMove.putThing(shown, floating, s, 360, owl, row, 200f, 0f)!!
            val now = s.copy(shelfDecor = Decor.put(s.shelfDecor, put, put.key))
            assertEquals(setOf(row), floatingByRow(shown, Decor.parse(now.shelfDecor), 360, now).keys)
            assertEquals(0, put.y)
        }
        // On its own row it only moves along.
        assertEquals(owl.after, ShelfMove.putThing(shown, floating, s, 360, owl, "b1", 20f, 0f)!!.after)
    }

    @Test fun aFigurineIsMadeSmallerOnACrowdedRowRatherThanRefused() {
        val s = Settings(shelfDecor = "9|1|OWL|0|0|180|0|0\n10|2|PLANT|0|0|140|0|0", shelfBreaks = setOf("2"))
        val shown = rows(loose.take(2), s, 104)
        val floating = floatingByRow(shown, Decor.parse(s.shelfDecor), 116, s)
        val put = ShelfMove.putThing(shown, floating, s, 116, floating.getValue("b1").single(), "b2", 0f, 0f)
        assertNotNull(put)
        assertTrue(put!!.scale < 180)
    }

    @Test fun theShelfIsNarrowedToAnAuthor() {
        val books = listOf(book(1).copy(author = "Терри Пратчетт, Нил Гейман"), book(2).copy(author = "нил гейман"), book(3).copy(author = "Урсула Ле Гуин"), book(4))
        val b = Browse(sort = Sort.MANUAL, author = "Нил Гейман")
        assertEquals(1, b.filters)
        assertEquals(listOf(1L, 2), b.apply(books, emptyList()).map { it.id })
        assertEquals(mapOf("Терри Пратчетт" to 1, "Нил Гейман" to 2, "Урсула Ле Гуин" to 1), Browse.authorsOf(books))
    }
}
