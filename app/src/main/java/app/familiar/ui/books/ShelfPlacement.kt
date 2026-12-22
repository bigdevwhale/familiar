package app.familiar.ui.books

import androidx.compose.ui.geometry.Rect
import app.familiar.data.Pose
import app.familiar.data.Shelf
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Layout coordinates are unzoomed dp measured from the left edge and the board. */
internal class ShelfSpace(row: List<Spines.Group>, private val width: Int, alignment: String = "auto") {
    private val inline = mutableMapOf<Long, Rect>()
    private val height: Int
    private val bookStart: Float
    private val bookEnd: Float

    init {
        val inset = if (alignment == "auto") 0 else rowSpacing(row, width - 12, emptyList(), alignment).first
        bookStart = if (inset == 0) 0f else inset + 6f
        var x = 6 + inset
        var tallest = 164
        row.forEach { group ->
            group.pieces.forEach { piece ->
                val item = piece.ornament
                if (item != null) {
                    inline[item.id] = Rect(x.toFloat(), 0f, (x + piece.width).toFloat(), item.tall().toFloat())
                } else {
                    val h = when (piece.pose) {
                        Pose.LIE -> piece.books.sumOf { Spines.width(it) }
                        else -> piece.books.first().let { book ->
                            val ribbon = piece.pose == Pose.STAND && book.shelfOf in listOf(Shelf.READING, Shelf.PAUSED)
                            Spines.height(book) + if (ribbon) 9 else 0
                        }
                    }
                    tallest = maxOf(tallest, h)
                }
                x += piece.width + Spines.GAP
            }
            x += Spines.GROUP_GAP - Spines.GAP
        }
        height = tallest
        bookEnd = (x - Spines.GROUP_GAP).toFloat()
    }

    private fun Decor.Placed.tall() = Ornament.entries.firstOrNull { it.name == key }?.tall ?: Decor.width(key)

    // Same rotated bounds and maximum scale as ShelfCanvas.transformed.
    fun bounds(o: Decor.Placed): Rect {
        val angle = Math.toRadians(o.angle.toDouble())
        val c = abs(cos(angle)).toFloat()
        val s = abs(sin(angle)).toFloat()
        val w = Decor.width(o.key)
        val h = o.tall()
        val rw = w * c + h * s
        val rh = h * c + w * s
        val factor = minOf(o.scale / 100f, width / rw, height / rh)
        val left = (width - rw * factor) * o.x / 1000f
        val base = (height - rh * factor) * o.y / 1000f
        return Rect(left, base, left + rw * factor, base + rh * factor)
    }

    /** [o] with its corner [left] from the row's edge and its foot [base] above the board, inside the row. */
    fun at(o: Decor.Placed, left: Float, base: Float): Decor.Placed {
        val box = bounds(o)
        fun share(v: Float, room: Float) = if (room < 0.01f) 0 else (v * 1000 / room).roundToInt().coerceIn(0, 1000)
        return o.copy(x = share(left, width - box.width), y = share(base, height - box.height))
    }

    /** Nearest clear position. Try the board before a higher spot for a newly added figurine. */
    fun place(o: Decor.Placed, others: List<Decor.Placed>, adding: Boolean = false): Decor.Placed? {
        val occupied = others.filter { it.id != o.id }.map(::bounds) + inline.filterKeys { it != o.id }.values
        val box = bounds(o)
        val dx = (width - box.width).coerceAtLeast(0f)
        val dy = (height - box.height).coerceAtLeast(0f)
        fun fraction(pos: Float, room: Float) = if (room < 0.01f) 0 else
            (pos * 1000 / room).roundToInt().coerceIn(0, 1000)
        fun find(obstacles: List<Rect>, gap: Float): Decor.Placed? {
            val padded = obstacles.map { it.inflate(gap - 1f) }
            fun clear(rect: Rect) = padded.none { it.overlaps(rect) }
            if (clear(box)) return o
            // The nearest free rectangle touches an obstacle edge or the boundary.
            val xs = mutableSetOf(o.x, 0, 1000)
            val ys = mutableSetOf(o.y, 0, 1000)
            for (r in obstacles) {
                xs += fraction(r.left - gap - box.width, dx)
                xs += fraction(r.right + gap, dx)
                ys += fraction(r.top - gap - box.height, dy)
                ys += fraction(r.bottom + gap, dy)
            }
            var best: Decor.Placed? = null
            var cost = Float.POSITIVE_INFINITY
            for (y in ys) for (x in xs) {
                val left = dx * x / 1000f
                val base = dy * y / 1000f
                val ax = left - box.left
                val ay = base - box.top
                val distance = ax * ax + ay * ay + if (adding && y > 0) width.toFloat() * width else 0f
                if (distance < cost && clear(Rect(left, base, left + box.width, base + box.height))) {
                    best = o.copy(x = x, y = y)
                    cost = distance
                }
            }
            return best
        }
        if (adding) {
            val besideBooks = occupied + Rect(bookStart, 0f, bookEnd, height.toFloat())
            find(besideBooks, 10f)?.let { return it }
            find(besideBooks, 4f)?.let { return it }
        }
        return find(occupied, 4f)
    }

    /** A filter or zoom can bring formerly separate rows together. Keep the saved layout intact. */
    fun arrange(items: List<Decor.Placed>): List<Decor.Placed> {
        val result = mutableListOf<Decor.Placed>()
        for (item in items) {
            var fitted = place(item, result)
            var scale = item.scale
            while (fitted == null && scale > 40) {
                scale = (scale - 10).coerceAtLeast(40)
                fitted = place(item.copy(scale = scale), result)
            }
            result += fitted ?: return compact(items)
        }
        return result
    }

    // A very large object may block even the smallest neighbour when several rows merge.
    // Use a temporary grid above the fixed bookends only in that case, keeping all items reachable.
    private fun compact(items: List<Decor.Placed>): List<Decor.Placed> {
        val base = (inline.values.maxOfOrNull { it.bottom + 4f } ?: 0f)
        fun rows(columns: Int) = (items.size + columns - 1) / columns
        fun cell(columns: Int) = minOf(width.toFloat() / columns, (height - base) / rows(columns))
        val columns = (1..items.size).maxBy(::cell)
        val cw = width.toFloat() / columns
        val ch = (height - base) / rows(columns)
        return items.mapIndexed { i, item ->
            val box = bounds(item.copy(scale = 100))
            val scale = minOf(item.scale, ((cell(columns) - 4f) * 100 / maxOf(box.width, box.height)).toInt()).coerceAtLeast(1)
            val fitted = item.copy(scale = scale)
            val rect = bounds(fitted)
            val x = cw * (i % columns + 0.5f) - rect.width / 2
            val y = base + ch * (i / columns)
            fun fraction(v: Float, room: Float) = (1000 * v / room.coerceAtLeast(1f)).roundToInt().coerceIn(0, 1000)
            fitted.copy(x = fraction(x, width - rect.width), y = fraction(y, height - rect.height))
        }
    }
}
