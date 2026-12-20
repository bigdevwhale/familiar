package app.familiar

import app.familiar.data.Book
import app.familiar.data.Pet
import app.familiar.data.Quote
import app.familiar.data.Reading
import app.familiar.data.Shelf
import app.familiar.domain.Genre
import app.familiar.domain.Mana
import app.familiar.domain.Part
import app.familiar.domain.Species
import app.familiar.domain.Stats
import app.familiar.domain.Unlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** The twelve familiars of 1.21: four genres, the habits, the winter and a year together. */
class TwelveTest {
    private val zone = ZoneId.of("UTC")
    // A Monday.
    private val today = LocalDate.of(2026, 11, 30)
    private val now = today.atTime(21, 0).atZone(zone).toInstant().toEpochMilli()
    private fun at(day: LocalDate, hour: Int = 20) = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun at(daysAgo: Int, hour: Int = 20) = at(today.minusDays(daysAgo.toLong()), hour)
    private val pet = Pet(id = 1, species = Species.MIMIC.name, name = "Chesty", joined = at(100), active = true)

    private fun book(id: Long, genre: Genre = Genre.OTHER, pages: Int = 300, done: Int? = null, shelf: Shelf? = null) =
        Book(id = id, title = "B$id", pages = pages, genre = genre.name, shelf = (shelf ?: if (done != null) Shelf.DONE else Shelf.READING).name, added = 0, finished = done?.let { at(it) })

    private fun read(start: Long, book: Long = 1, pages: Int = 20) =
        Reading(bookId = book, petId = 1, start = start, end = start + 30 * 60_000L, fromPage = 0, toPage = pages, mana = pages, timed = true)

    private fun stats(books: List<Book>, readings: List<Reading> = emptyList(), notes: List<Quote> = emptyList(), pets: List<Pet> = listOf(pet)) =
        Stats(books, readings, pets, now, zone, 20, notes = notes)

    @Test
    fun noneOfThemComesForNothing() {
        val new = Species.entries.filter { it.ordinal > Species.OWLET.ordinal && it.ordinal <= Species.TORTOISE.ordinal }
        assertEquals(12, new.size)
        assertTrue(stats(listOf(book(1, Genre.FANTASY))).unlocked.none { it in new })
    }

    @Test
    fun fourGenresThreeBooksEach() {
        for ((sp, g) in listOf(Species.WISP to Genre.FANTASY, Species.LOVEBIRDS to Genre.ROMANCE, Species.FERRET to Genre.MYSTERY, Species.KRAKEN to Genre.ADVENTURE)) {
            val three = (1L..3L).map { book(it, g, done = it.toInt()) }
            assertTrue(sp.name, sp in stats(three).unlocked)
            assertFalse(sp.name, sp in stats(three.take(2)).unlocked)
            assertEquals(2 to 3, Unlocks.progress(sp, stats(three.take(2))))
        }
    }

    @Test
    fun theHareReadsABookInADay() {
        val b = book(1, pages = 120, done = 1)
        assertTrue(Species.HARE in stats(listOf(b), listOf(read(at(1, 9)), read(at(1, 18)))).unlocked)
        // Over two days, or a book too short, or an audiobook: no.
        assertFalse(Species.HARE in stats(listOf(b), listOf(read(at(2)), read(at(1)))).unlocked)
        assertFalse(Species.HARE in stats(listOf(book(1, pages = 90, done = 1)), listOf(read(at(1)))).unlocked)
        assertFalse(Species.HARE in stats(listOf(b.copy(audio = true)), listOf(read(at(1)))).unlocked)
    }

    @Test
    fun theSlothReadsFourWeekendsInARow() {
        // Saturdays and Sundays before Monday the 30th: the 28th/29th, 21st/22nd, 14th/15th, 7th/8th.
        val sat = today.minusDays(2)
        val four = listOf(sat, sat.minusWeeks(1).plusDays(1), sat.minusWeeks(2), sat.minusWeeks(3).plusDays(1)).map { read(at(it)) }
        assertTrue(Species.SLOTH in stats(listOf(book(1)), four).unlocked)
        // A weekend missed breaks the run; weekdays don't count.
        assertFalse(Species.SLOTH in stats(listOf(book(1)), four.filterIndexed { i, _ -> i != 2 }).unlocked)
        assertFalse(Species.SLOTH in stats(listOf(book(1)), (0..3).map { read(at(today.minusWeeks(it.toLong()))) }).unlocked)
    }

    @Test
    fun theOthersAreFoundByWhatTheyLove() {
        assertTrue(Species.TOAD in stats(listOf(book(1, done = 1).copy(drawn = true))).unlocked)
        assertFalse(Species.TOAD in stats(listOf(book(1).copy(drawn = true))).unlocked)
        val notes = (1L..5L).map { Quote(id = it, bookId = 1, text = "n$it", at = at(1), note = true) }
        assertTrue(Species.MOUSE in stats(listOf(book(1)), notes = notes).unlocked)
        assertFalse(Species.MOUSE in stats(listOf(book(1)), notes = notes.take(4)).unlocked)
        val down = listOf(book(1, shelf = Shelf.PAUSED), book(2, shelf = Shelf.ABANDONED), book(3, shelf = Shelf.ABANDONED))
        assertTrue(Species.RACCOON in stats(down).unlocked)
        assertFalse(Species.RACCOON in stats(down.take(2)).unlocked)
        assertTrue(Species.MYNA in stats(listOf(book(1, done = 1).copy(foreign = true))).unlocked)
        assertFalse(Species.MYNA in stats(listOf(book(1).copy(foreign = true))).unlocked)
        val december = (1..7).map { read(at(LocalDate.of(2025, 12, it * 3))) }
        assertTrue(Species.YETI in stats(listOf(book(1)), december).unlocked)
        assertFalse(Species.YETI in stats(listOf(book(1)), december.drop(1)).unlocked)
        assertTrue(Species.TORTOISE in stats(listOf(book(1)), pets = listOf(pet.copy(joined = at(365)))).unlocked)
        assertFalse(Species.TORTOISE in stats(listOf(book(1)), pets = listOf(pet.copy(joined = at(364)))).unlocked)
    }

    @Test
    fun theyHaveTheirFavourites() {
        fun fav(sp: Species, s: Mana.Sitting) = Mana.feast(sp, s).parts.any { it.first == Part.FAVOURITE }
        fun sit(genre: Genre = Genre.OTHER, pages: Int = 30, audio: Boolean = false, weekend: Boolean = false, drawn: Boolean = false, noted: Boolean = false,
                otherBook: Boolean = false, foreign: Boolean = false, winter: Boolean = false, aged: Boolean = false) =
            Mana.Sitting(pages, true, 30, 0f, false, genre, null, 300, 1, 0, false, "", audio = audio, weekend = weekend, drawn = drawn, noted = noted,
                otherBook = otherBook, foreign = foreign, winter = winter, aged = aged)
        val new = Species.entries.filter { it.ordinal > Species.OWLET.ordinal && it.ordinal <= Species.TORTOISE.ordinal }
        for (sp in new) assertFalse(sp.name, fav(sp, sit()))
        assertTrue(fav(Species.WISP, sit(Genre.FANTASY)))
        assertTrue(fav(Species.LOVEBIRDS, sit(Genre.ROMANCE)))
        assertTrue(fav(Species.FERRET, sit(Genre.MYSTERY)))
        assertTrue(fav(Species.KRAKEN, sit(Genre.ADVENTURE)))
        assertTrue(fav(Species.HARE, sit(pages = Unlocks.HARE_SPRINT)))
        assertFalse(fav(Species.HARE, sit(pages = Unlocks.HARE_SPRINT, audio = true)))
        assertTrue(fav(Species.SLOTH, sit(weekend = true)))
        assertTrue(fav(Species.TOAD, sit(drawn = true)))
        assertTrue(fav(Species.MOUSE, sit(noted = true)))
        assertTrue(fav(Species.RACCOON, sit(otherBook = true)))
        assertTrue(fav(Species.MYNA, sit(foreign = true)))
        assertTrue(fav(Species.YETI, sit(winter = true)))
        assertTrue(fav(Species.TORTOISE, sit(aged = true)))
    }
}
