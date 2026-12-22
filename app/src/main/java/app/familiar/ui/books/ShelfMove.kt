package app.familiar.ui.books

import app.familiar.data.Book
import app.familiar.data.Pose
import app.familiar.data.Settings

/**
 * A book carried along the shelf of spines and put down by another ([ShelfDrag]): what then stands where (#160).
 * Rows are as they're drawn ([Spines.planks]). A cycle stands together, so it moves whole, and nothing is put inside it.
 */
internal class ShelfMove private constructor(private val rows: List<List<Spines.Group>>, private val carried: Book, private val by: Book, private val after: Boolean) {
    /** The books that move: the one carried, or all the volumes of the cycle it stands in. */
    private val moving: List<Book> = if (by.pile.isNotEmpty()) listOf(carried) else together(carried)

    /** The books in the order they stand after it, as drawn. */
    val order: List<Book>
        get() {
            val ids = moving.map { it.id }.toSet()
            val rest = rows.flatten().flatMap { it.books }.filter { it.id !in ids }.toMutableList()
            val at = rest.indexOfFirst { it.id == by.id } + if (after) 1 else 0
            rest.addAll(at, if (moving.size > 1) moving else listOf(carried.copy(pose = pose)))
            return rest
        }

    /** A pile it's put by takes it in; one carried out of a pile stands up. */
    private val pose: String
        get() = when {
            by.pile.isNotEmpty() -> by.pose
            by.poseOf == Pose.LIE -> Pose.LIE.name
            carried.poseOf == Pose.LIE -> ""
            else -> carried.pose
        }

    /** [library] with every book given its place in the new order; those not shown keep theirs among the others. */
    fun places(library: List<Book>): List<Book> {
        val shown = order
        val ids = shown.map { it.id }.toSet()
        val next = shown.iterator()
        return library.sortedWith(Browse.manual).map { if (it.id in ids) next.next() else it }.mapIndexed { i, b -> b.copy(place = i + 1) }
    }

    /**
     * What is tied to the first book of a row (that the row starts there, its own wall and alignment) and to any book of
     * it (the figurines standing free) stays with the row when that book is carried away, or another put before it.
     */
    fun keepRows(s: Settings): Settings {
        val ids = moving.map { it.id }.toSet()
        var out = s
        for (row in rows) {
            val books = row.flatMap { it.books }
            if (books.none { it.id in ids }) continue
            val left = books.firstOrNull { it.id !in ids }
            if (left == null) {
                // Nothing stays on this row: it's gone, and the book must not start a new one where it's put down.
                if (books.first().id == moving.first().id) out = out.copy(shelfBreaks = out.shelfBreaks - moving.first().id.toString())
                continue
            }
            if (books.first().id in ids) out = out.firstOfRow(books.first().id, left.id)
            out = out.copy(shelfDecor = Decor.encode(Decor.parse(out.shelfDecor).map { if (it.free && it.after in ids) it.copy(after = left.id) else it }))
        }
        val first = moving.first().id
        if (!after && (out.shelfBreaks.contains(by.id.toString()) || rows.first().flatMap { it.books }.firstOrNull { it.id !in ids }?.id == by.id)) {
            out = out.firstOfRow(by.id, first)
        }
        return out
    }

    private fun together(b: Book) = cycle(rows, b).ifEmpty { listOf(b) }

    companion object {
        private const val SNAP = 24f

        /** Null when it would change nothing: put by a volume of its own cycle. */
        fun of(rows: List<List<Spines.Group>>, carried: Book, by: Book, after: Boolean): ShelfMove? {
            val (id, side) = beside(rows, carried, by, after) ?: return null
            val book = rows.flatten().flatMap { it.books }.firstOrNull { it.id == id } ?: return null
            return ShelfMove(rows, carried, book, side)
        }

        /** Where it really goes: by a volume of a cycle, to the nearer end of that cycle. */
        fun beside(rows: List<List<Spines.Group>>, carried: Book, by: Book, after: Boolean): Pair<Long, Boolean>? {
            val volumes = cycle(rows, by)
            if (volumes.isEmpty()) return by.id to after
            if (volumes.any { it.id == carried.id }) return null
            val i = volumes.indexOfFirst { it.id == by.id } + if (after) 1 else 0
            return if (i * 2 >= volumes.size) volumes.last().id to true else volumes.first().id to false
        }

        /** The volumes of the cycle [b] stands in, on however many rows; empty for a book on its own. */
        private fun cycle(rows: List<List<Spines.Group>>, b: Book): List<Book> {
            val name = rows.flatten().firstOrNull { g -> g.books.any { it.id == b.id } }?.name.orEmpty()
            return if (name.isEmpty()) emptyList() else rows.flatten().filter { it.name == name }.flatMap { it.books }
        }

        private fun Settings.firstOfRow(was: Long, now: Long): Settings {
            val moved = listOf("wall:b", "align:b").mapNotNull { k -> shelfOptions[k + was]?.let { k to it } }
            return copy(
                shelfBreaks = if (was.toString() in shelfBreaks) shelfBreaks - was.toString() + now.toString() else shelfBreaks,
                shelfOptions = if (moved.isEmpty()) shelfOptions else shelfOptions - moved.map { it.first + was }.toSet() + moved.associate { (k, v) -> k + now to v },
            )
        }

        /**
         * A free figurine [o] put down on the row [key], [left] and [base] dp from the row's left edge and its board
         * (#158): where it stands there, or null when there's no room. [width] is the plank's.
         */
        fun putThing(rows: List<List<Spines.Group>>, floating: Map<String, List<Decor.Placed>>, settings: Settings, width: Int, o: Decor.Placed, key: String, left: Float, base: Float): Decor.Placed? {
            val row = rows.firstOrNull { it.first().key == key } ?: return null
            val stored = Decor.parse(settings.shelfDecor).firstOrNull { it.id == o.id } ?: return null
            val others = floating[key].orEmpty()
            // Let go just above the board, it stands on it.
            val foot = if (base < SNAP) 0f else base
            val space = ShelfSpace(row, maxOf(width, Spines.span(row)), settings.shelfAlignment(key))
            // On its own row it keeps the size it's shown at; on another it has its own again, if that fits.
            val here = others.any { it.id == o.id }
            val sizes = if (here) listOf(o.scale) else generateSequence(stored.scale) { s -> (s - 10).takeIf { it >= 40 } }.toList()
            val fitted = sizes.firstNotNullOfOrNull { s -> o.copy(scale = s).let { space.place(space.at(it, left, foot), others) } } ?: return null
            return if (here) fitted.copy(scale = stored.scale, after = stored.after) else fitted.copy(after = anchor(row))
        }

        /** The book a free figurine of this row goes with: the middle one, the last to leave the row when books are added or moved. */
        fun anchor(row: List<Spines.Group>): Long = row.flatMap { it.books }.let { it.getOrNull(it.size / 2) }?.id
            ?: row.last().pieces.last().ornament?.after ?: 0L
    }
}
