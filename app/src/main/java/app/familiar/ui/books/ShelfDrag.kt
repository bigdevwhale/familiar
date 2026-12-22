package app.familiar.ui.books

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.toSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.familiar.data.Book
import app.familiar.data.Pose
import app.familiar.ui.theme.U
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A book being carried along the shelf of spines. A long press picks it up; let go where it was and it's a
 * plain long press ([onHold]); carried off and let go, it's put down by the book under the finger ([onDrop]).
 * Everything is in root coordinates.
 */
class ShelfDrag {
    var book by mutableStateOf<Book?>(null)
        private set
    /** A thing carried instead of a book. */
    var thing by mutableStateOf<Decor.Placed?>(null)
        private set
    val active: Boolean get() = book != null || thing != null
    var pose by mutableStateOf(Pose.STAND)
        private set
    var pointer by mutableStateOf(Offset.Zero)
    /** Where the finger took hold, from the book's top left corner. */
    var grab = Offset.Zero
        private set
    private var start = Offset.Zero

    /** False where books can be held but not moved (the cycles). */
    var movable = true
    var onHold: (Book) -> Unit = {}
    /** The book carried, the one it's put by, and whether after it (to the right, or above in a pile). */
    var onDrop: (Book, Book, Boolean) -> Unit = { _, _, _ -> }

    var onThingHold: (Decor.Placed) -> Unit = {}
    var onThingDrop: (Decor.Placed, Book, Boolean) -> Unit = { _, _, _ -> }

    /** A free figurine let go over the row with this key: how far from its left edge and above its board, in dp (#158). */
    var onFreeDrop: (Decor.Placed, String, Float, Float) -> Unit = { _, _, _, _ -> }
    /** Where a book put by another really goes (see [ShelfMove.beside]); null when nothing would change. */
    var beside: (Book, Book, Boolean) -> Pair<Long, Boolean>? = { _, by, after -> by.id to after }

    /** False where only the free figurines are carried (the studio). */
    var books = true

    /** Where each book on screen is, and how it stands there. */
    internal val spots = HashMap<Long, Spot>()

    internal class Spot(val book: Book, val rect: Rect, val pose: Pose)

    /** Where each row on screen is: from its top to its board, past the edges of the screen too; pixels in a dp there. */
    internal val rooms = HashMap<String, Room>()

    internal class Room(val rect: Rect, val density: Float)

    /** The size of the figurine carried, in pixels. */
    private var size = Size.Zero

    fun pick(b: Book, pose: Pose, rect: Rect, at: Offset) {
        book = b; this.pose = pose; grab = at - rect.topLeft; pointer = at; start = at
    }

    fun pick(o: Decor.Placed, rect: Rect, at: Offset) {
        thing = o; grab = at - rect.topLeft; pointer = at; start = at; size = rect.size
    }

    /** The row a free figurine carried is over, or the nearest to it. */
    internal fun room(): Map.Entry<String, Room>? = if (thing?.free != true) null
        else rooms.entries.minByOrNull { (_, r) -> maxOf(r.rect.top - pointer.y, pointer.y - r.rect.bottom, 0f) }

    /** The finger let go: a drop if it went anywhere, otherwise a long press. */
    fun release(slop: Float) {
        val t = target()
        val room = room()
        val still = !movable && book != null || (pointer - start).getDistance() < slop
        val b = book
        val o = thing
        book = null
        thing = null
        if (b != null) {
            if (still) onHold(b) else if (t != null && t.first.book.id != b.id) onDrop(b, t.first.book, t.second)
        } else if (o != null) {
            if (still) onThingHold(o)
            else if (o.free) room?.let { (key, r) ->
                val corner = pointer - grab
                onFreeDrop(o, key, (corner.x - r.rect.left) / r.density, (r.rect.bottom - corner.y - size.height) / r.density)
            } else if (t != null) onThingDrop(o, t.first.book, t.second)
        }
    }

    fun cancel() { book = null; thing = null }

    /** The book the carried one would be put by, and whether after it. */
    internal fun target(): Pair<Spot, Boolean>? {
        if (!active || thing?.free == true) return null
        val p = pointer
        val others = spots.values.filter { it.book.id != book?.id }
        val spot = others.firstOrNull { it.rect.contains(p) }
            // Between books, or past the last one on a plank: the nearest on the same plank.
            ?: others.filter { p.y in it.rect.top - 24f..it.rect.bottom + 8f }.minByOrNull { abs(it.rect.center.x - p.x) }
            ?: return null
        val after = if (spot.pose == Pose.LIE) p.y < spot.rect.center.y else p.x > spot.rect.center.x
        val b = book ?: return spot to after
        val (id, side) = beside(b, spot.book, after) ?: return null
        // The end of a cycle may be on a row out of sight; the bar then stays by the book under the finger.
        return (spots[id] ?: return spot to after) to side
    }
}

val LocalShelfDrag = staticCompositionLocalOf<ShelfDrag?> { null }

/**
 * A book on the shelf: a tap opens it, a long press picks it up to carry (see [ShelfDrag]) or, where there's
 * nothing to carry it in, is a long press.
 */
fun Modifier.shelfPress(b: Book, pose: Pose, onClick: () -> Unit, onHold: (() -> Unit)?): Modifier = composed {
    val drag = LocalShelfDrag.current?.takeIf { it.books }
    val haptic = LocalHapticFeedback.current
    val click by rememberUpdatedState(onClick)
    val hold by rememberUpdatedState(onHold)
    val book by rememberUpdatedState(b)
    var rect by remember { mutableStateOf(Rect.Zero) }
    // Only its own place is forgotten: the book may already stand on another row, drawn there anew.
    val spot = remember(b.id) { arrayOfNulls<ShelfDrag.Spot>(1) }
    if (drag != null) DisposableEffect(b.id) { onDispose { if (drag.spots[b.id] === spot[0]) drag.spots.remove(b.id) } }
    val carried = drag?.book?.id == b.id
    this
        .graphicsLayer { alpha = if (carried) 0.25f else 1f }
        .onGloballyPositioned { c ->
            rect = c.boundsInRoot()
            if (drag != null) drag.spots[b.id] = ShelfDrag.Spot(book, rect, pose).also { spot[0] = it }
        }
        .semantics {
            role = Role.Button
            onClick(label = b.title) { click(); true }
            if (onHold != null) onLongClick { hold?.invoke(); true }
        }
        .pointerInput(b.id, drag) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // Taken, the plank under it doesn't see a long press of its own.
                down.consume()
                var cancelled = false
                val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    waitForUpOrCancellation().also { if (it == null) cancelled = true }
                }
                when {
                    // Scrolled away, or let go in time: a tap.
                    cancelled -> {}
                    up != null -> { up.consume(); click() }
                    else -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        // The shelf follows the finger from here (see Carrying); without one, it's just a long press.
                        if (drag != null) drag.pick(book, pose, rect, rect.topLeft + down.position)
                        else hold?.invoke()
                    }
                }
            }
        }
}

/**
 * Around the shelf: follows a book picked up anywhere in [content], draws it under the finger and where it
 * would go, and lets it go. [origin] is where this box is in the root; [edge] scrolls the shelf near its ends.
 */
@Composable
fun Carrying(drag: ShelfDrag, modifier: Modifier, zoom: Int, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .onGloballyPositioned { origin = it.boundsInRoot().topLeft }
            .pointerInput(drag) {
                awaitEachGesture {
                    // Before the books themselves: once one is picked up, the finger is the shelf's.
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        if (!drag.active) { if (ev.changes.none { it.pressed }) break else continue }
                        val ch = ev.changes.first()
                        drag.pointer = origin + ch.position
                        ev.changes.forEach { it.consume() }
                        if (!ch.pressed) { drag.release(viewConfiguration.touchSlop); break }
                    }
                }
            }
    ) {
        content()
        val b = drag.book
        val o = drag.thing
        if (b != null || o != null) {
            // Where it would go: a bar beside the book it'd stand by, or over or under one in a pile.
            val t = drag.target()
            val accent = U.c.accent
            val row = drag.room()?.value?.rect?.translate(-origin)
            // No larger than the shelf itself, which needn't fill the screen (the studio).
            Canvas(Modifier.matchParentSize().clipToBounds()) {
                // The row a free figurine would stand on.
                if (row != null) drawRoundRect(accent, row.topLeft, row.size, androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                if (t != null) {
                    val r = t.first.rect.translate(-origin)
                    val w = 3.dp.toPx()
                    if (t.first.pose == Pose.LIE) {
                        val y = if (t.second) r.top - w else r.bottom
                        drawRect(accent, Offset(r.left, y), androidx.compose.ui.geometry.Size(r.width, w))
                    } else {
                        val x = if (t.second) r.right else r.left - w
                        drawRect(accent, Offset(x, r.top), androidx.compose.ui.geometry.Size(w, r.height))
                    }
                }
            }
            Box(
                Modifier
                    .offset { (drag.pointer - drag.grab - origin).let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } }
                    .then(if (o?.free == true) Modifier else Modifier.graphicsLayer { scaleX = 1.06f; scaleY = 1.06f; rotationZ = -3f }.shadow(10.dp))
            ) {
                ShelfZoom(zoom) {
                    if (b != null) CarriedBook(b, drag.pose)
                    // Turned and sized as it stands, so it lands where it's seen.
                    else if (o != null) Box(if (o.free) Modifier.transformed(o) else Modifier) { Ornament(o.key) }
                }
            }
        }
    }
}

/** Tells [LocalShelfDrag] where this row is, by the [key] of its first group, for figurines to be put on it. */
internal fun Modifier.shelfRoom(key: String): Modifier = composed {
    val drag = LocalShelfDrag.current ?: return@composed this
    val density = LocalDensity.current.density
    val room = remember(key) { arrayOfNulls<ShelfDrag.Room>(1) }
    DisposableEffect(key) { onDispose { if (drag.rooms[key] === room[0]) drag.rooms.remove(key) } }
    onGloballyPositioned { c -> drag.rooms[key] = ShelfDrag.Room(Rect(c.positionInRoot(), c.size.toSize()), density).also { room[0] = it } }
}

/** Scrolls what holds the shelf while something is carried near its top or bottom, faster the nearer; [span] is its top and height. */
@Composable
internal fun CarryScroll(drag: ShelfDrag, span: () -> Pair<Float, Float>, scrollBy: suspend (Float) -> Unit) {
    val carrying = drag.active
    LaunchedEffect(carrying) {
        while (drag.active) {
            withFrameNanos { }
            val (top, h) = span()
            val y = drag.pointer.y - top
            val e = h * 0.12f
            val v = when { y < e -> -(e - y) / e * 22f; y > h - e -> (y - (h - e)) / e * 22f; else -> 0f }
            if (v != 0f) scrollBy(v.coerceIn(-40f, 40f))
        }
    }
}

/** A thing among the books: a tap to change it, a long press to carry it (or, let go where it was, to change it). */
fun Modifier.thingPress(o: Decor.Placed, onClick: () -> Unit): Modifier = composed {
    val drag = LocalShelfDrag.current?.takeIf { it.books }
    val haptic = LocalHapticFeedback.current
    val click by rememberUpdatedState(onClick)
    val thing by rememberUpdatedState(o)
    var rect by remember { mutableStateOf(Rect.Zero) }
    val carried = drag?.thing?.id == o.id
    this
        .graphicsLayer { alpha = if (carried) 0.25f else 1f }
        .onGloballyPositioned { rect = it.boundsInRoot() }
        .semantics { role = Role.Button; onClick { click(); true } }
        .pointerInput(o.id, drag) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                var cancelled = false
                val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    waitForUpOrCancellation().also { if (it == null) cancelled = true }
                }
                when {
                    cancelled -> {}
                    up != null -> { up.consume(); click() }
                    else -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (drag != null) drag.pick(thing, rect, rect.topLeft + down.position) else click()
                    }
                }
            }
        }
}
