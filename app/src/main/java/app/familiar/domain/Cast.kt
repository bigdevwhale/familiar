package app.familiar.domain

import app.familiar.data.Bond
import app.familiar.data.Book
import app.familiar.data.Person

/**
 * Who is in a book: the people written down in it, and those of its whole cycle (#159), whichever volume they were
 * written in; and the bonds between them.
 */
class Cast(val people: List<Person>, val bonds: List<Bond>) {
    companion object {
        fun sameCycle(a: Book, b: Book) = a.series.isNotBlank() && a.series.trim().equals(b.series.trim(), ignoreCase = true)

        fun of(book: Book, books: List<Book>, people: List<Person>, bonds: List<Bond>): Cast {
            val volumes = volumes(book, books)
            // Someone with a card of their own in this volume isn't shown twice.
            val here = people.filter { it.bookId == book.id }.map { it.name.trim().lowercase() }.toSet()
            return among(people.filter { it.bookId == book.id || it.shared && it.bookId in volumes && it.name.trim().lowercase() !in here }, bonds, book.id)
        }

        /** Only those of the whole cycle [book] is a volume of. */
        fun ofCycle(book: Book, books: List<Book>, people: List<Person>, bonds: List<Bond>): Cast {
            val volumes = volumes(book, books) + book.id
            return among(people.filter { it.shared && it.bookId in volumes }, bonds, null)
        }

        /** A bond with someone of one book only is that book's; one between two of the cycle shows in every volume. */
        private fun among(people: List<Person>, bonds: List<Bond>, book: Long?): Cast {
            val shared = people.associate { it.id to it.shared }
            return Cast(people, bonds.filter { b ->
                val from = shared[b.fromId] ?: return@filter false
                val to = shared[b.toId] ?: return@filter false
                b.bookId == book || from && to
            })
        }

        /** The same kind of bond in the same words, whoever it is between. */
        fun sameTie(a: Bond, b: Bond) = a.kind == b.kind && a.label.trim().equals(b.label.trim(), ignoreCase = true)

        /** Kinds of bond in the reader's own words, one bond of each to copy from, the commonest first (#166). */
        fun ownTies(bonds: List<Bond>): List<Bond> = bonds.filter { it.label.isNotBlank() }
            .groupBy { it.kind to it.label.trim().lowercase() }.values
            .sortedByDescending { it.size }.map { same -> same.firstOrNull { it.icon.isNotBlank() || it.argb != 0L } ?: same.first() }

        private fun volumes(book: Book, books: List<Book>) = books.filter { sameCycle(it, book) }.map { it.id }.toSet()

        /**
         * The volume to carry people over from (#163), and who: the nearest one before [book] with someone who isn't in
         * it yet, or, when there is none before, the nearest after.
         */
        fun previous(book: Book, books: List<Book>, people: List<Person>, bonds: List<Bond>): Pair<Book, List<Person>>? {
            val here = of(book, books, people, bonds).people.map { it.name.trim().lowercase() }.toSet()
            val order = compareBy<Book>({ it.volume ?: Int.MAX_VALUE }, { it.added })
            val volumes = (books.filter { sameCycle(it, book) && it.id != book.id } + book).sortedWith(order)
            val at = volumes.indexOfFirst { it.id == book.id }
            return (volumes.take(at).reversed() + volumes.drop(at + 1)).firstNotNullOfOrNull { v ->
                people.filter { it.bookId == v.id && !it.shared && it.name.trim().lowercase() !in here }.takeIf { it.isNotEmpty() }?.let { v to it }
            }
        }
    }
}
