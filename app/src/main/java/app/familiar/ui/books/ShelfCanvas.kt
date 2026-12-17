package app.familiar.ui.books

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.BitmapPainter
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.zIndex
import app.familiar.data.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.familiar.R
import app.familiar.data.Covers
import kotlin.math.*

@Composable
internal fun shelfImage(key: String): ImageBitmap? {
    if (!Covers.isShelfImage(key)) return null
    val context = LocalContext.current
    return key(key) {
        produceState(Covers.cached(key)) { value = Covers.load(context, key) }.value
    }
}

/** The built-in backgrounds, in the order they are offered, each with its name. */
internal val SHELF_WALLS = listOf(
    "dusk" to R.string.studio_dusk, "fern" to R.string.studio_fern, "honey" to R.string.studio_honey,
    "spring" to R.string.wall_spring, "summer" to R.string.wall_summer, "autumn" to R.string.wall_autumn, "winter" to R.string.wall_winter, "night" to R.string.wall_night, "sea" to R.string.wall_sea, "damask" to R.string.wall_damask, "rain" to R.string.wall_rain,
)

internal fun shelfWallResource(wall: String): Int? = when (wall) {
    "dusk" -> R.drawable.shelf_dusk
    "fern" -> R.drawable.shelf_fern
    "honey" -> R.drawable.shelf_honey
    "spring" -> R.drawable.shelf_spring
    "summer" -> R.drawable.shelf_summer
    "autumn" -> R.drawable.shelf_autumn
    "winter" -> R.drawable.shelf_winter
    "night" -> R.drawable.shelf_night
    "sea" -> R.drawable.shelf_sea
    "damask" -> R.drawable.shelf_damask
    "rain" -> R.drawable.shelf_rain
    else -> null
}

/**
 * The built-in wallpapers, each decoded once off the main thread and shared by every row, the studio and the card.
 * painterResource would decode the large picture again for every row, during composition.
 */
internal object WallArt {
    private val decoded = HashMap<Int, ImageBitmap>()
    fun cached(resource: Int): ImageBitmap? = synchronized(decoded) { decoded[resource] }
    suspend fun load(context: Context, resource: Int): ImageBitmap? = cached(resource) ?: withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeResource(context.resources, resource)?.asImageBitmap() }.getOrNull()
    }?.also { synchronized(decoded) { decoded[resource] = it } }
}

/** Show a single crop or the row's slice of a continuous illustration. */
@Composable
internal fun ShelfWall(wall: String, modifier: Modifier, slice: Int = 0, slices: Int = 1, square: Boolean = false) {
    if (wall.isEmpty()) return
    val art = wallPainter(wall) ?: return
    val radius = if (slice == 0 && !square) 12.dp else 0.dp
    Canvas(modifier.clip(RoundedCornerShape(topStart = radius, topEnd = radius))) {
        // A shared reference height keeps the horizontal crop identical even where a series
        // plate or a taller book makes the neighbouring row a few pixels taller.
        val unit = if (slices > 1) WALL_UNIT.dp.toPx() else size.height
        val fit = WallFit.of(wall, art.intrinsicSize, size.width, unit, slices)
        scale(1f, size.height / unit, Offset.Zero) { strip(art, fit, unit * slice, unit, size.width) }
        drawRect(Color.Black.copy(alpha = 0.08f))
    }
}

private const val WALL_UNIT = 186

/** Widens what it holds by [px] on each side, past the padding of the list it stands in, to the screen's edges. */
internal fun Modifier.bleed(px: Int) = if (px <= 0) this else layout { measurable, constraints ->
    val p = measurable.measure(Constraints.fixed(constraints.maxWidth + 2 * px, constraints.maxHeight))
    layout(constraints.maxWidth, constraints.maxHeight) { p.place(-px, 0) }
}

@Composable
private fun wallPainter(wall: String): BitmapPainter? {
    val resource = shelfWallResource(wall)
    val context = LocalContext.current
    val bitmap = if (resource != null) key(resource) {
        produceState(WallArt.cached(resource)) { value = WallArt.load(context, resource) }.value
    } else shelfImage(wall)
    return remember(bitmap) { bitmap?.let(::BitmapPainter) }
}

/**
 * Where a run of [slices] rows places its picture. A short run has it scaled to cover them all, once; a long one would
 * blow it up many times over (37 rows of honey showed a blur of two leaves), so there the picture keeps about its own
 * size and repeats down the run, every other copy upside down, so no seam shows. [period] is one copy's band.
 */
private class WallFit(val scaled: Size, val x: Float, val y: Float, val full: Float, val period: Float) {
    companion object {
        /** How much larger than its least size a picture may grow to cover a run in one piece. */
        private const val MOST = 1.5f
        fun of(wall: String, art: Size, width: Float, unit: Float, slices: Int): WallFit {
            val full = unit * slices
            val least = maxOf(width / art.width, unit / art.height)
            val factor = maxOf(width / art.width, full / art.height)
            val x = { scaled: Size -> (width - scaled.width) * 0.5f }
            if (factor > least * MOST) {
                // Repeated: a whole number of copies over the run, so its foot meets a copy's edge.
                val copies = maxOf(1, Math.round(full / (art.height * least * 1.2f)))
                val f = maxOf(least, full / copies / art.height)
                val scaled = Size(art.width * f, art.height * f)
                return WallFit(scaled, x(scaled), 0f, full, scaled.height)
            }
            val scaled = Size(art.width * factor, art.height * factor)
            val y = (full - scaled.height) / 2
            // One whole picture: what the run leaves of it goes on under the last row, before the next copy.
            return WallFit(scaled, x(scaled), y, full, scaled.height)
        }
    }
}

/**
 * Draws the run's wall from [from] (pixels down the run) for [height] at the top of this canvas: copies of the
 * picture one [WallFit.period] apart, each the right way up. Past the run's
 * foot it simply goes on, which is the wall under the last row.
 */
private fun DrawScope.strip(art: BitmapPainter, fit: WallFit, from: Float, height: Float, width: Float) {
    // Copy k stands from k periods down, shifted by the fit's own offset.
    var k = kotlin.math.floor((from - fit.y) / fit.period).toInt()
    while (k * fit.period + fit.y < from + height) {
        val top = k * fit.period + fit.y - from
        clipRect(0f, maxOf(top, 0f), width, minOf(top + fit.period, height)) {
            translate(fit.x, top) { with(art) { draw(fit.scaled) } }
        }
        k++
    }
}

/**
 * The wall below the last row, down to the bottom of the screen, so a short shelf doesn't end in blank paper.
 * It goes on with the last run's picture, repeated the right way up.
 * [rowHeight] is the last row's height in pixels, the band a single-row run is drawn against.
 */
@Composable
internal fun ShelfWallTail(look: PlankLook, rowHeight: Int, modifier: Modifier) {
    if (look.wall.isEmpty()) return
    val art = wallPainter(look.wall) ?: return
    Canvas(modifier) {
        val unit = if (look.slices > 1) WALL_UNIT.dp.toPx() else rowHeight.toFloat().takeIf { it > 0f } ?: WALL_UNIT.dp.toPx()
        val fit = WallFit.of(look.wall, art.intrinsicSize, size.width, unit, look.slices)
        strip(art, fit, fit.full, size.height, size.width)
        drawRect(Color.Black.copy(alpha = 0.08f))
    }
}

// Each floating object follows an actual book through filtering, reflow and manual sorting.
internal fun floatingByRow(rows: List<List<Spines.Group>>, decor: List<Decor.Placed>, width: Int, settings: Settings? = null): Map<String, List<Decor.Placed>> {
    val anchors = buildMap {
        rows.forEach { row ->
            val key = row.first().key
            row.forEach { g -> g.books.forEach { put(it.id, key) } }
        }
        rows.firstOrNull()?.let { put(0L, it.first().key) }
    }
    val items = decor.filter { it.free && it.after in anchors }.groupBy { anchors.getValue(it.after) }
    return buildMap {
        for (row in rows) {
            val key = row.first().key
            items[key]?.let { put(key, ShelfSpace(row, maxOf(width, Spines.span(row)), settings?.shelfAlignment(key) ?: "auto").arrange(it)) }
        }
    }
}

internal fun Decor.Placed.moved(dx: Float, dy: Float, room: IntSize) = copy(
    x = if (room.width <= 0) x else (x + dx * 1000 / room.width).roundToInt().coerceIn(0, 1000),
    y = if (room.height <= 0) y else (y - dy * 1000 / room.height).roundToInt().coerceIn(0, 1000),
)

// Measure the rotated rectangle before positioning it, keeping even the corners inside the row.
private fun Modifier.transformed(o: Decor.Placed) = layout { measurable, bounds ->
    val p = measurable.measure(Constraints())
    val a = Math.toRadians(o.angle.toDouble())
    val w = abs(cos(a)) * p.width + abs(sin(a)) * p.height
    val h = abs(sin(a)) * p.width + abs(cos(a)) * p.height
    val scale = minOf(o.scale / 100.0, bounds.maxWidth / w, bounds.maxHeight / h).toFloat()
    val width = (w * scale).roundToInt()
    val height = (h * scale).roundToInt()
    layout(width, height) {
        p.placeWithLayer((width - p.width) / 2, (height - p.height) / 2) {
            scaleX = if (o.mirror) -scale else scale
            scaleY = scale
            rotationZ = o.angle.toFloat()
        }
    }
}

@Composable
internal fun ShelfOverlay(
    floating: List<Decor.Placed>, modifier: Modifier, space: ShelfSpace,
    onThing: ((Decor.Placed) -> Unit)?, onMove: ((Decor.Placed) -> Unit)?, holdToMove: Boolean = false,
) {
    var area by remember { mutableStateOf(IntSize.Zero) }
    val positions by rememberUpdatedState(floating)
    val layout by rememberUpdatedState(space)
    val move by rememberUpdatedState(onMove)
    val choose by rememberUpdatedState(onThing)
    Box(modifier.onSizeChanged { area = it }) {
        floating.forEach { o -> key(o.id) {
            var size by remember { mutableStateOf(IntSize.Zero) }
            val room = IntSize((area.width - size.width).coerceAtLeast(0), (area.height - size.height).coerceAtLeast(0))
            var display by remember(o) { mutableStateOf(o) }
            var dragging by remember(o) { mutableStateOf(false) }
            val gesture = if (onMove == null) Modifier else Modifier.pointerInput(o, room, holdToMove) {
                var delta = Offset.Zero
                val start = { _: Offset -> delta = Offset.Zero; dragging = true }
                val end = {
                    dragging = false
                    // Follow the finger during the gesture, resolve collisions only on release.
                    display = layout.place(display, positions) ?: o
                    if (display != o) move?.invoke(display)
                }
                val cancel = { display = o; dragging = false }
                val drag = { change: PointerInputChange, amount: Offset ->
                    change.consume()
                    delta += amount
                    display = o.moved(delta.x, delta.y, room)
                }
                // Where the rows scroll, a swipe that starts on an object must still scroll: it moves after a hold.
                if (holdToMove) detectDragGesturesAfterLongPress(start, end, cancel, drag)
                else detectDragGestures(start, end, cancel, drag)
            }
            // Placed from this layout's own measurements: a card captures the very first frame, before
            // onSizeChanged has reported any size, and would otherwise show every object at the left edge.
            Box(Modifier.zIndex(if (dragging) 1f else 0f).layout { measurable, constraints ->
                val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val pos = display
                val w = (constraints.maxWidth - p.width).coerceAtLeast(0)
                val h = (constraints.maxHeight - p.height).coerceAtLeast(0)
                layout(p.width, p.height) {
                    p.place((pos.x * w / 1000f).roundToInt(), ((1000 - pos.y) * h / 1000f).roundToInt())
                }
            }.onSizeChanged { size = it }.then(gesture)
                .clickable(onClickLabel = stringResource(R.string.studio_edit)) { choose?.invoke(o) }
                .transformed(o)) { Ornament(o.key) }
        } }
    }
}
