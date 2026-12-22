package app.familiar

import androidx.room.Room
import app.familiar.data.Bond
import app.familiar.data.Book
import app.familiar.data.FamiliarDatabase
import app.familiar.data.Person
import app.familiar.domain.Cast
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The people of a book and of its whole cycle (#159, #163). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CastTest {
    private fun book(id: Long, series: String = "Цикл", volume: Int? = id.toInt()) = Book(id = id, title = "Том $id", pages = 100, genre = "FANTASY", added = id, series = series, volume = volume)
    private fun person(id: Long, book: Long, shared: Boolean = false, name: String = "П$id") = Person(id, book, name, at = id, shared = shared)
    private val books = listOf(book(1), book(2, " цикл "), book(3), book(4, "Другой"), book(5, ""))
    private val people = listOf(person(1, 1, true), person(2, 1), person(3, 2, true), person(4, 2), person(5, 4, true), person(6, 5, true))
    private val bonds = listOf(Bond(1, 1, 1, 2), Bond(2, 2, 1, 3), Bond(3, 2, 3, 4))

    private fun of(b: Int) = Cast.of(books[b], books, people, bonds)

    @Test fun theCyclesPeopleAreInEveryVolume() {
        assertEquals(listOf(1L, 2, 3), of(0).people.map { it.id })
        assertEquals(listOf(1L, 3, 4), of(1).people.map { it.id })
        assertEquals(listOf(1L, 3), of(2).people.map { it.id })
        assertEquals(listOf(5L), of(3).people.map { it.id })
        assertEquals(listOf(6L), of(4).people.map { it.id })
        assertEquals(listOf(1L, 2), of(0).bonds.map { it.id })
        assertEquals(listOf(2L), of(2).bonds.map { it.id })
        assertEquals(listOf(1L, 3), Cast.ofCycle(books[2], books, people, bonds).people.map { it.id })
    }

    @Test fun aVolumesOwnCardStandsInForTheCyclesOne() {
        val own = people + person(8, 3, name = " п1")
        assertEquals(listOf(3L, 8), Cast.of(books[2], books, own, bonds).people.map { it.id }.sorted())
        assertEquals(listOf(1L, 2, 3), Cast.of(books[0], books, own, bonds).people.map { it.id })
    }

    @Test fun carriedFromTheVolumeBefore() {
        val (from, who) = Cast.previous(books[2], books, people, bonds)!!
        assertEquals(2L to listOf(4L), from.id to who.map { it.id })
        // Someone of that name is here already: the volume before that has the next one to bring.
        val here = people + person(7, 3, name = "п4 ")
        assertEquals(1L, Cast.previous(books[2], books, here, bonds)!!.first.id)
        assertNull(Cast.previous(books[4], books, people, bonds))
    }

    @Test fun aRemovedVolumeLeavesTheCyclesPeople() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(org.robolectric.RuntimeEnvironment.getApplication(), FamiliarDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.dao()
        dao.addBooks(books)
        people.forEach { dao.insertCharacter(it) }
        bonds.forEach { dao.insertBond(it) }
        dao.copyCast(listOf(people[1], people[0]), bonds, 3, 100)
        val copies = dao.characters().filter { it.bookId == 3L }
        assertEquals(listOf("П2", "П1"), copies.map { it.name })
        assertEquals(1, dao.bonds().count { it.bookId == 3L && it.fromId == copies[1].id && it.toId == copies[0].id })
        dao.removeBook(books[1])
        val left = dao.characters()
        assertEquals(3L, left.single { it.id == 3L }.bookId)
        assertEquals(0, left.count { it.id == 4L })
        // The copies' bond is the fourth; the one with the volume's own person is gone.
        assertEquals(mapOf(1L to 1L, 2L to 3L, 4L to 3L), dao.bonds().associate { it.id to it.bookId })
        dao.removeBook(books[4])
        assertEquals(0, dao.characters().count { it.id == 6L })
        db.close()
    }
}
