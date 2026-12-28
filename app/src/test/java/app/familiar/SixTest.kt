package app.familiar

import app.familiar.data.Bond
import app.familiar.data.Book
import app.familiar.data.Person
import app.familiar.data.Pet
import app.familiar.data.Quote
import app.familiar.data.Reading
import app.familiar.domain.Form
import app.familiar.domain.Genre
import app.familiar.domain.Mana
import app.familiar.domain.Part
import app.familiar.domain.Species
import app.familiar.domain.Stats
import app.familiar.domain.Unlocks
import app.familiar.domain.isDusk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** The six familiars of 1.26: the cast and its bonds, favourite lines, the shelf studio, a rebirth, the dusk. */
class SixTest {
    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 20)
    private val now = today.atTime(23, 0).atZone(zone).toInstant().toEpochMilli()
    private fun at(daysAgo: Int, hour: Int) = today.minusDays(daysAgo.toLong()).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private val pet = Pet(id = 1, species = Species.MIMIC.name, name = "Chesty", joined = at(100, 12), active = true)
    private val book = Book(id = 1, title = "B", pages = 300, genre = Genre.FANTASY.name, added = 0)
    private val six = listOf(Species.CHAMELEON, Species.SPIDER, Species.BUMBLEBEE, Species.BOWERBIRD, Species.WEREWOLF, Species.BAT)

    private fun read(start: Long) = Reading(bookId = 1, petId = 1, start = start, end = start + 30 * 60_000L, fromPage = 0, toPage = 20, mana = 20, timed = true)

    private fun stats(
        readings: List<Reading> = emptyList(), quotes: List<Quote> = emptyList(), characters: List<Person> = emptyList(),
        bonds: List<Bond> = emptyList(), figurines: Int = 0, reborn: Int = 0,
    ) = Stats(listOf(book), readings, listOf(pet), now, zone, 20, quotes = quotes, characters = characters, bonds = bonds, figurines = figurines, reborn = reborn)

    @Test
    fun noneOfThemComesForNothing() {
        assertEquals(six, Species.entries.filter { it != Species.JUMPER }.takeLast(6))
        assertTrue(stats().unlocked.none { it in six })
    }

    @Test
    fun theChameleonCountsEveryoneInEveryBook() {
        val people = (1L..10L).map { Person(id = it, bookId = 1 + it % 3, name = "P$it", at = 0) }
        assertTrue(Species.CHAMELEON in stats(characters = people).unlocked)
        assertFalse(Species.CHAMELEON in stats(characters = people.take(9)).unlocked)
        assertEquals(9 to Unlocks.CHAMELEON_PEOPLE, Unlocks.progress(Species.CHAMELEON, stats(characters = people.take(9))))
    }

    @Test
    fun theSpiderWantsSevenBondsInOneBook() {
        val one = (1L..7L).map { Bond(id = it, bookId = 1, fromId = it, toId = it + 1) }
        val spread = (1L..7L).map { Bond(id = it, bookId = it % 2, fromId = it, toId = it + 1) }
        assertTrue(Species.SPIDER in stats(bonds = one).unlocked)
        assertFalse(Species.SPIDER in stats(bonds = spread).unlocked)
    }

    @Test
    fun theBumblebeeOnlyTastesFavouriteLines() {
        val lines = (1L..3L).map { Quote(id = it, bookId = 1, text = "q$it", at = 0, fav = true) }
        assertTrue(Species.BUMBLEBEE in stats(quotes = lines).unlocked)
        assertFalse(Species.BUMBLEBEE in stats(quotes = lines.map { it.copy(fav = false) }).unlocked)
        assertFalse(Species.BUMBLEBEE in stats(quotes = lines.map { it.copy(note = true) }).unlocked)
    }

    @Test
    fun theBowerbirdAndTheWerewolf() {
        assertTrue(Species.BOWERBIRD in stats(figurines = 3).unlocked)
        assertFalse(Species.BOWERBIRD in stats(figurines = 2).unlocked)
        assertTrue(Species.WEREWOLF in stats(reborn = 1).unlocked)
    }

    @Test
    fun aFamiliarRebornIsOneThatHadTwoForms() {
        val grown = pet.copy(form = Form.SAGE.name)
        assertEquals(0, Form.reborn(listOf(grown), setOf("1:ADULT", "1:FORM:SAGE")))
        assertEquals(1, Form.reborn(listOf(grown), setOf("1:ADULT", "1:FORM:ASTRAL", "1:FORM:SAGE")))
        // Changed already, the den not having told of it yet.
        assertEquals(1, Form.reborn(listOf(grown), setOf("1:FORM:ASTRAL")))
        // Another familiar's forms are not this one's.
        assertEquals(0, Form.reborn(listOf(grown), setOf("2:FORM:ASTRAL")))
    }

    @Test
    fun theBatReadsAtDusk() {
        assertFalse(isDusk(at(1, 17), zone))
        assertTrue(isDusk(at(1, 18), zone))
        assertTrue(isDusk(at(1, 21), zone))
        assertFalse(isDusk(at(1, 22), zone))
        val dusks = (1..5).map { read(at(it, 19)) }
        assertTrue(Species.BAT in stats(readings = dusks).unlocked)
        assertFalse(Species.BAT in stats(readings = dusks.take(4) + read(at(5, 22))).unlocked)
    }

    @Test
    fun eachLovesItsOwnReading() {
        fun fav(sp: Species, s: Mana.Sitting) = Mana.feast(sp, s).parts.any { it.first == Part.FAVOURITE }
        fun sit(cast: Boolean = false, bonded: Boolean = false, favLine: Boolean = false, shelved: Boolean = false, dusk: Boolean = false, otherForm: Boolean = false) =
            Mana.Sitting(20, true, 30, 0f, false, Genre.FANTASY, null, 300, 1, 0, false, "",
                cast = cast, bonded = bonded, favLine = favLine, shelved = shelved, dusk = dusk, otherForm = otherForm)
        for (sp in six) assertFalse(sp.name, fav(sp, sit()))
        assertTrue(fav(Species.CHAMELEON, sit(cast = true)))
        assertTrue(fav(Species.SPIDER, sit(bonded = true)))
        assertTrue(fav(Species.BUMBLEBEE, sit(favLine = true)))
        assertTrue(fav(Species.BOWERBIRD, sit(shelved = true)))
        assertTrue(fav(Species.WEREWOLF, sit(otherForm = true)))
        assertTrue(fav(Species.BAT, sit(dusk = true)))
        assertFalse(fav(Species.BAT, sit(cast = true)))
    }
}
