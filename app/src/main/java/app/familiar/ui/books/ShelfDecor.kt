package app.familiar.ui.books

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.familiar.R
import app.familiar.domain.Trinket
import app.familiar.ui.components.TrinketArt
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout

/**
 * What the planks are made of. [OAK] takes its colour from the theme. Each has a drawn face, resources/shelf/wood_<art>
 * (art/woods, cut by tools/garlands.py); the colour stays for the lit top edge and for while the picture is missing.
 */
enum class Wood(val art: String) {
    OAK("oak"), WALNUT("walnut"), EBONY("ebony"), BIRCH("birch"), WHITE("painted"),
    CHERRY("cherry"), DRIFTWOOD("driftwood"), CARVED("carved"),
}

/**
 * What runs along the front of every plank. Those with [art] are drawn garlands, resources/shelf/garland_<art>
 * (art/garlands, cut by tools/garlands.py); the rest, and those while their picture is missing, are drawn in code.
 */
enum class Trim(val art: String? = null) {
    NONE, BRASS, LIGHTS("lights"), IVY("ivy"), LACE,
    BUNTING("bunting"), AUTUMN("autumn"), WINTER("winter"), LAVENDER("lavender"),
    STARS("stars"), LANTERNS("lanterns"), MOSS("moss"), CRANES("cranes"),
}

class PlankLook(
    val wood: Wood = Wood.OAK, val trim: Trim = Trim.NONE, val wall: String = "", val texture: String = "",
    val alignment: String = "auto", val slice: Int = 0, val slices: Int = 1,
) {
    companion object {
        fun of(wood: String, trim: String, wall: String = "", texture: String = "") = PlankLook(
            Wood.entries.firstOrNull { it.name == wood } ?: Wood.OAK,
            Trim.entries.firstOrNull { it.name == trim } ?: Trim.NONE, wall, texture,
        )
    }
}

/**
 * Things to stand among the books, with how tall they stand (dp); the familiar's finds stand there too
 * ("T:<trinket>"). Each is an illustration in art/studio, packed by tools/StudioAssets.java. The first six are also drawn
 * in code, for while a picture is missing. One that has neither isn't offered.
 */
enum class Ornament(val tall: Int, val inCode: Boolean = false) {
    PLANT(92, true), CANDLES(78, true), CRYSTAL(60, true), HOURGLASS(70, true), GLOBE(84, true), BOOKEND(96, true),
    TEAPOT(52), POTIONS(70), OWL(66), DRAGON(64), LAMP(90), CACTUS(72), SKULL(56), TERRARIUM(70),
    VIXEN(82), TEACAT(82), READER(82), WIZARD(82),
    COTTAGE(82), ARMILLARY(82), GRAMOPHONE(82), PHONE(82),
    CRESCENT(82), SHIP(82), TYPEWRITER(82), SNOWBALL(82),
    ORCHID(82), BUST(82), COPPER(82), RUBIES(82);

    /** It can be shown: drawn, or drawn in code. */
    val ready: Boolean get() = inCode || ShelfArt.of(this) != null
}

/** The drawn ornaments, loaded once each from resources/shelf (the twice finer picture, shown crisp). */
object ShelfArt {
    private val cache = HashMap<Ornament, androidx.compose.ui.graphics.ImageBitmap?>()

    private val named = HashMap<String, androidx.compose.ui.graphics.ImageBitmap?>()

    /** A picture of resources/shelf by its [name] (a garland, a wood), or null when there is none. */
    fun named(name: String): androidx.compose.ui.graphics.ImageBitmap? = synchronized(named) {
        named.getOrPut(name) {
            ShelfArt::class.java.getResourceAsStream("/shelf/$name.png")
                ?.use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }
    }

    fun of(o: Ornament): androidx.compose.ui.graphics.ImageBitmap? = synchronized(cache) {
        cache.getOrPut(o) {
            val name = "/shelf/" + o.name.lowercase()
            (ShelfArt::class.java.getResourceAsStream("$name@2x.png") ?: ShelfArt::class.java.getResourceAsStream("$name.png"))
                ?.use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }
    }
}

/**
 * What stands among the books: each thing ([key], an [Ornament] name or "T:<trinket>") right after the book
 * [after] (0: before them all), so it moves with that book. The original three fields are followed by optional transforms.
 */
object Decor {
    const val FIND = "T:"
    // x < 0 is an old-style bookend. Otherwise x and y are fractions of the available
    // space in thousandths, measured from the left edge and the board respectively.
    data class Placed(
        val id: Long, val after: Long, val key: String,
        val x: Int = -1, val y: Int = 0, val scale: Int = 100, val angle: Int = 0, val mirror: Boolean = false,
    ) {
        val free get() = x >= 0
    }

    /**
     * What stands on the shelf. Each thing stands in one place only: if the same one was saved twice (the "+" once
     * always added a new one, so a thing could stand twice and seem impossible to take away), the first is kept.
     */
    fun parse(saved: String): List<Placed> = saved.split('\n').mapNotNull { l ->
        val p = l.split('|')
        fun field(i: Int, default: Int, range: IntRange) =
            p.getOrNull(i)?.toIntOrNull()?.coerceIn(range) ?: default
        if ((p.size != 3 && p.size != 8) || p[2].isEmpty()) null else Placed(
            p[0].toLongOrNull() ?: return@mapNotNull null, p[1].toLongOrNull() ?: 0L, p[2],
            field(3, -1, -1..1000), field(4, 0, 0..1000), field(5, 100, 40..180),
            field(6, 0, -180..180), p.getOrNull(7) == "1",
        )
    }.distinctBy { it.key }.distinctBy { it.id }

    /**
     * [saved] with [key] put in the place of [target] ("" takes whatever stands there away). A thing that already
     * stands elsewhere moves here instead of standing twice.
     */
    fun put(saved: String, target: Placed, key: String): String {
        val rest = parse(saved).filter { it.id != target.id && (key.isEmpty() || it.key != key) }
        return encode(if (key.isEmpty()) rest else rest + target.copy(key = key))
    }

    fun encode(l: List<Placed>) = l.joinToString("\n") { "${it.id}|${it.after}|${it.key}|${it.x}|${it.y}|${it.scale}|${it.angle}|${if (it.mirror) 1 else 0}" }

    fun width(key: String): Int = when {
        key.startsWith(FIND) -> 40
        key.startsWith("shelf:") -> 64
        Ornament.entries.any { it.ordinal >= Ornament.VIXEN.ordinal && it.name == key } -> 60
        key == Ornament.CANDLES.name || key == Ornament.PLANT.name || key == Ornament.TEAPOT.name || key == Ornament.DRAGON.name || key == Ornament.TERRARIUM.name -> 52
        else -> 44
    }
}

/** The plank itself: a lit top edge, the front with its grain, its shadow on the wall, and the trim. */
@Composable
fun Board(look: PlankLook) {
    val wood = when (look.wood) {
        Wood.OAK -> lerp(U.c.gold, U.c.denDark, 0.45f)
        Wood.WALNUT -> Color(0xFF6B4226)
        Wood.EBONY -> Color(0xFF2E2724)
        Wood.BIRCH -> Color(0xFFDCC195)
        Wood.WHITE -> Color(0xFFEDE8DE)
        Wood.CHERRY -> Color(0xFF8E4A32)
        Wood.DRIFTWOOD -> Color(0xFFA9A398)
        Wood.CARVED -> Color(0xFF4A3426)
    }
    val garland = remember(look.trim) { look.trim.art?.let { ShelfArt.named("garland_$it") } }
    val trim = if (garland != null) Trim.NONE else look.trim
    val hangs = trim == Trim.LIGHTS || trim == Trim.IVY
    // A picture of the user's own over the drawn wood.
    val texture = shelfImage(look.texture) ?: remember(look.texture, look.wood) {
        if (look.texture.isEmpty()) ShelfArt.named("wood_" + look.wood.art) else null
    }
    if (garland == null) {
        Canvas(Modifier.fillMaxWidth().height(17.dp)) { board(wood, trim, texture) }
        if (hangs) Spacer(Modifier.height(10.dp))
        return
    }
    // The garland hangs from under the front edge, as long as the picture is, up to GARLAND_MOST.
    Canvas(Modifier.fillMaxWidth().layout { measurable, constraints ->
        // Asked for its height with no width given (a FlowRow measuring), it answers as for a plank of 300dp.
        val w = if (constraints.hasBoundedWidth) constraints.maxWidth else 300.dp.roundToPx()
        val h = (17.dp.toPx() + garlandHeight(garland, w.toFloat(), this) - 3.dp.toPx()).roundToInt()
        val p = measurable.measure(Constraints.fixed(w, h))
        layout(w, h) { p.place(0, 0) }
    }) {
        board(wood, Trim.NONE, texture)
        val gh = garlandHeight(garland, size.width, this)
        clipRect { garland(garland, top = 11.dp.toPx() - 3.dp.toPx(), height = gh) }
    }
}

/** How long a garland hangs: drawn at [GARLAND_SPAN] of its picture's width across the plank, at most [GARLAND_MOST]. */
private fun garlandHeight(img: androidx.compose.ui.graphics.ImageBitmap, width: Float, density: androidx.compose.ui.unit.Density): Float =
    minOf(width * GARLAND_SPAN * img.height / img.width, with(density) { GARLAND_MOST.dp.toPx() })

private const val GARLAND_SPAN = 0.8f
private const val GARLAND_MOST = 34

/** The garland along the whole plank: copies side by side, every other one mirrored, so their ends always meet. */
private fun DrawScope.garland(img: androidx.compose.ui.graphics.ImageBitmap, top: Float, height: Float) {
    val w = img.width * height / img.height
    // Centred, so a plank shows the middle of the picture rather than its cut end.
    var x = (size.width - w) / 2
    var k = 0
    while (x > 0) { x -= w; k++ }
    while (x < size.width) {
        scale(if (k % 2 == 1) -1f else 1f, 1f, Offset(x + w / 2, top + height / 2)) {
            drawImage(img, dstOffset = androidx.compose.ui.unit.IntOffset(x.roundToInt(), top.roundToInt()),
                dstSize = androidx.compose.ui.unit.IntSize(w.roundToInt() + 1, height.roundToInt()))
        }
        x += w
        k++
    }
}

private fun DrawScope.board(wood: Color, trim: Trim, texture: androidx.compose.ui.graphics.ImageBitmap?) {
    val w = size.width
    val top = 3.dp.toPx()
    val front = 8.dp.toPx()
    val y1 = top + front
    drawRect(lerp(wood, Color.White, 0.25f), size = Size(w, top))
    drawRect(Brush.verticalGradient(listOf(wood, lerp(wood, Color.Black, 0.3f)), startY = top, endY = y1), Offset(0f, top), Size(w, front))
    texture?.let {
        val slice = (it.width * y1 / w).toInt().coerceIn(1, it.height)
        drawImage(it, srcOffset = androidx.compose.ui.unit.IntOffset(0, (it.height - slice) / 2),
            srcSize = androidx.compose.ui.unit.IntSize(it.width, slice),
            dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), y1.toInt()), alpha = 0.94f)
        drawRect(Color.White.copy(alpha = 0.25f), size = Size(w, top))
    }
    // The grain: a few long darker streaks, the same on every plank.
    val rnd = java.util.Random(11)
    repeat(4) {
        val y = top + front * (0.2f + rnd.nextFloat() * 0.6f)
        val x0 = rnd.nextFloat() * w * 0.5f
        drawLine(Color.Black.copy(alpha = 0.1f), Offset(x0, y), Offset(x0 + w * (0.3f + rnd.nextFloat() * 0.4f), y + rnd.nextFloat() * 2f), 1f)
    }
    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent), startY = y1, endY = y1 + 6.dp.toPx()), Offset(0f, y1), Size(w, 6.dp.toPx()))
    val gold = Color(0xFFE2BE6A)
    when (trim) {
        Trim.NONE -> {}
        Trim.BRASS -> {
            // A brass strip on the front edge and brackets holding the plank up.
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF6DE9A), Color(0xFFB08A3E)), startY = y1 - 3.dp.toPx(), endY = y1), Offset(0f, y1 - 3.dp.toPx()), Size(w, 3.dp.toPx()))
            listOf(0.08f, 0.5f, 0.92f).forEach { f ->
                val x = w * f
                val path = Path().apply { moveTo(x - 5.dp.toPx(), y1); lineTo(x + 5.dp.toPx(), y1); lineTo(x, y1 + 9.dp.toPx()); close() }
                drawPath(path, gold)
                drawCircle(Color(0xFF8A6A2E), 1.5.dp.toPx(), Offset(x, y1 + 2.5.dp.toPx()))
            }
        }
        Trim.LIGHTS -> {
            // A string of little bulbs sagging under the front.
            val span = 46.dp.toPx()
            val sag = 9.dp.toPx()
            val wire = Path()
            var x = 0f
            wire.moveTo(0f, y1)
            while (x < w) { wire.quadraticTo(x + span / 2, y1 + sag * 2, x + span, y1); x += span }
            drawPath(wire, Color(0xFF2F3B2A), style = Stroke(1.2f))
            val colours = listOf(Color(0xFFFFD36B), Color(0xFFFF8FA8), Color(0xFF8FE3FF), Color(0xFFB8FF8F))
            var i = 0
            x = 0f
            while (x < w) {
                // On the curve: half way along each span, and a quarter in from each end.
                listOf(0.25f, 0.5f, 0.75f).forEach { t ->
                    val px = x + span * t
                    val py = y1 + 2 * sag * 2 * t * (1 - t)
                    val c = colours[i++ % colours.size]
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.55f), Color.Transparent), Offset(px, py + 2.dp.toPx()), 7.dp.toPx()), 7.dp.toPx(), Offset(px, py + 2.dp.toPx()))
                    drawCircle(c, 2.2.dp.toPx(), Offset(px, py + 2.dp.toPx()))
                }
                x += span
            }
        }
        Trim.IVY -> {
            // Ivy trailing over the front edge, longer here and shorter there.
            val leaf = Color(0xFF4E8A3E)
            val dark = Color(0xFF2F5E27)
            var x = 6.dp.toPx()
            while (x < w) {
                val len = (6 + rnd.nextInt(14)).dp.toPx()
                drawLine(dark, Offset(x, top), Offset(x + 2.dp.toPx(), y1 + len), 1.2f)
                var y = top + 2.dp.toPx()
                var side = if (rnd.nextBoolean()) 1 else -1
                while (y < y1 + len) {
                    val c = Offset(x + side * 3.dp.toPx() + (y - top) / (y1 + len) * 2.dp.toPx(), y)
                    rotate(side * 35f, c) { drawOval(if (side > 0) leaf else lerp(leaf, dark, 0.4f), Offset(c.x - 3.dp.toPx(), c.y - 2.dp.toPx()), Size(6.dp.toPx(), 4.dp.toPx())) }
                    side = -side
                    y += 4.5.dp.toPx()
                }
                x += (18 + rnd.nextInt(26)).dp.toPx()
            }
        }
        else -> if (trim == Trim.LACE) {
            // A lace edge: little scallops, each with a hole.
            val r = 4.dp.toPx()
            var x = r
            val lace = Color(0xFFF8F3E8)
            while (x < w) {
                drawCircle(lace, r, Offset(x, y1))
                drawCircle(lerp(wood, Color.Black, 0.25f), r * 0.3f, Offset(x, y1 + r * 0.35f))
                x += r * 2
            }
            drawRect(lace, Offset(0f, y1 - 1.5.dp.toPx()), Size(w, 1.5.dp.toPx()))
        }
    }
}

/** What stands at the end of a plank. */
@Composable
fun Ornament(key: String) {
    val w = Decor.width(key)
    if (app.familiar.data.Covers.isShelfImage(key)) {
        val bitmap = shelfImage(key)
        Box(Modifier.size(w.dp)) {
            if (bitmap != null) androidx.compose.foundation.Image(bitmap, null, Modifier.size(w.dp), alignment = Alignment.BottomCenter)
        }
        return
    }
    if (key.startsWith(Decor.FIND)) {
        val t = Trinket.of(key.removePrefix(Decor.FIND)) ?: return
        TrinketArt(t, Modifier.size(w.dp))
        return
    }
    val o = Ornament.entries.firstOrNull { it.name == key } ?: return
    val art = ShelfArt.of(o)
    if (art != null) {
        // The picture, crisp, standing on the plank at the bottom of its place.
        Canvas(Modifier.size(w.dp, o.tall.dp)) {
            val k = minOf(size.width / art.width, size.height / art.height)
            val dw = (art.width * k).toInt(); val dh = (art.height * k).toInt()
            drawImage(
                art, dstOffset = androidx.compose.ui.unit.IntOffset(((size.width - dw) / 2).toInt(), (size.height - dh).toInt()),
                dstSize = androidx.compose.ui.unit.IntSize(dw, dh), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium,
            )
        }
        return
    }
    if (o.inCode) Canvas(Modifier.size(w.dp, o.tall.dp)) { ornament(o) }
}

private fun DrawScope.ornament(o: Ornament) {
    val w = size.width
    val h = size.height
    val d = 1.dp.toPx()
    when (o) {
        Ornament.PLANT -> {
            // A terracotta pot with a leafy plant.
            val potTop = h * 0.62f
            val pot = Path().apply { moveTo(w * 0.2f, potTop); lineTo(w * 0.8f, potTop); lineTo(w * 0.7f, h); lineTo(w * 0.3f, h); close() }
            drawPath(pot, Brush.horizontalGradient(listOf(Color(0xFFC2643C), Color(0xFF8E3F22))))
            drawRect(Color(0xFFD27850), Offset(w * 0.16f, potTop - 4 * d), Size(w * 0.68f, 6 * d))
            val leaves = listOf(-55f to 0.9f, -30f to 1f, -8f to 1.1f, 15f to 1f, 40f to 0.9f, 62f to 0.75f, -70f to 0.7f)
            leaves.forEachIndexed { i, (a, l) ->
                val base = Offset(w / 2, potTop - 2 * d)
                rotate(a, base) {
                    val len = h * 0.5f * l
                    drawLine(Color(0xFF2F5E27), base, Offset(base.x, base.y - len * 0.7f), 1.5f * d)
                    drawOval(if (i % 2 == 0) Color(0xFF5E9E48) else Color(0xFF477F36), Offset(base.x - 6 * d, base.y - len), Size(12 * d, len * 0.6f))
                }
            }
        }
        Ornament.CANDLES -> {
            // Three candles on a brass dish, the flames glowing.
            drawRoundRect(Color(0xFFC9A253), Offset(0f, h - 5 * d), Size(w, 5 * d), CornerRadius(3 * d))
            listOf(Triple(0.08f, 0.55f, 0.26f), Triple(0.38f, 0.8f, 0.26f), Triple(0.68f, 0.42f, 0.26f)).forEach { (x, tall, cw) ->
                val left = w * x
                val cwPx = w * cw
                val top = h - 5 * d - (h - 22 * d) * tall
                drawRect(Brush.horizontalGradient(listOf(Color(0xFFFFF4DC), Color(0xFFE6D3AE)), startX = left, endX = left + cwPx), Offset(left, top), Size(cwPx, h - 5 * d - top))
                val c = Offset(left + cwPx / 2, top - 7 * d)
                drawCircle(Brush.radialGradient(listOf(Color(0x66FFC24A), Color.Transparent), c, 14 * d), 14 * d, c)
                drawOval(Color(0xFFFFB22E), Offset(c.x - 3 * d, c.y - 5 * d), Size(6 * d, 10 * d))
                drawOval(Color(0xFFFFF0B0), Offset(c.x - 1.5f * d, c.y - 1 * d), Size(3 * d, 5 * d))
                drawLine(Color(0xFF3A2A1A), Offset(c.x, top), Offset(c.x, top - 2 * d), 1f * d)
            }
        }
        Ornament.CRYSTAL -> {
            // A cluster of violet crystals.
            listOf(Triple(0.5f, 1f, 0f), Triple(0.28f, 0.7f, -18f), Triple(0.74f, 0.65f, 20f), Triple(0.4f, 0.45f, -35f)).forEach { (x, tall, a) ->
                val base = Offset(w * x, h)
                rotate(a, base) {
                    val cw = w * 0.22f
                    val t = h * tall
                    val p = Path().apply { moveTo(base.x - cw / 2, base.y); lineTo(base.x - cw / 2, base.y - t * 0.8f); lineTo(base.x, base.y - t); lineTo(base.x + cw / 2, base.y - t * 0.8f); lineTo(base.x + cw / 2, base.y); close() }
                    drawPath(p, Brush.horizontalGradient(listOf(Color(0xFFD9B8FF), Color(0xFF8D5BD6), Color(0xFF5B2E9E)), startX = base.x - cw / 2, endX = base.x + cw / 2))
                    drawLine(Color.White.copy(alpha = 0.6f), Offset(base.x - cw * 0.2f, base.y - t * 0.1f), Offset(base.x - cw * 0.2f, base.y - t * 0.75f), 1f * d)
                }
            }
        }
        Ornament.HOURGLASS -> {
            // Wooden ends, the glass between, sand running down.
            val wood = Color(0xFF7A4B28)
            drawRoundRect(wood, Offset(0f, 0f), Size(w, 6 * d), CornerRadius(2 * d))
            drawRoundRect(wood, Offset(0f, h - 6 * d), Size(w, 6 * d), CornerRadius(2 * d))
            drawRect(wood, Offset(3 * d, 6 * d), Size(3 * d, h - 12 * d))
            drawRect(wood, Offset(w - 6 * d, 6 * d), Size(3 * d, h - 12 * d))
            val m = h / 2
            val glass = Path().apply {
                moveTo(w * 0.22f, 6 * d); lineTo(w * 0.78f, 6 * d); lineTo(w * 0.53f, m); lineTo(w * 0.78f, h - 6 * d)
                lineTo(w * 0.22f, h - 6 * d); lineTo(w * 0.47f, m); close()
            }
            drawPath(glass, Color(0x55CFE9F5))
            drawPath(glass, Color(0xAAFFFFFF), style = Stroke(1f * d))
            val sand = Color(0xFFE2B866)
            drawPath(Path().apply { moveTo(w * 0.32f, m * 0.55f); lineTo(w * 0.68f, m * 0.55f); lineTo(w * 0.5f, m * 0.95f); close() }, sand)
            drawLine(sand, Offset(w / 2, m), Offset(w / 2, h - 12 * d), 1f * d)
            drawPath(Path().apply { moveTo(w * 0.25f, h - 6 * d); lineTo(w * 0.5f, h - 18 * d); lineTo(w * 0.75f, h - 6 * d); close() }, sand)
        }
        Ornament.GLOBE -> {
            // A globe on a brass stand.
            val r = w * 0.46f
            val c = Offset(w / 2, r + 4 * d)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF7FC4E8), Color(0xFF2E6C9A)), Offset(c.x - r * 0.3f, c.y - r * 0.3f), r * 1.4f), r, c)
            val land = Color(0xFF6FA35A)
            drawOval(land, Offset(c.x - r * 0.6f, c.y - r * 0.5f), Size(r * 0.7f, r * 0.5f))
            drawOval(land, Offset(c.x + r * 0.05f, c.y - r * 0.1f), Size(r * 0.55f, r * 0.75f))
            drawOval(land, Offset(c.x - r * 0.5f, c.y + r * 0.35f), Size(r * 0.4f, r * 0.3f))
            drawArc(Color(0xFFC9A253), 100f, 250f, false, Offset(c.x - r - 3 * d, c.y - r - 3 * d), Size((r + 3 * d) * 2, (r + 3 * d) * 2), style = Stroke(2 * d))
            drawLine(Color(0xFFC9A253), Offset(w / 2, c.y + r + 3 * d), Offset(w / 2, h - 5 * d), 3 * d)
            drawRoundRect(Color(0xFF8A6A2E), Offset(w * 0.15f, h - 5 * d), Size(w * 0.7f, 5 * d), CornerRadius(2 * d))
        }
        Ornament.BOOKEND -> {
            // A stone bookend, an arch with a crescent moon in it.
            val p = Path().apply {
                moveTo(0f, h); lineTo(0f, w * 0.5f)
                arcTo(androidx.compose.ui.geometry.Rect(0f, 0f, w, w), 180f, 180f, false)
                lineTo(w, h); close()
            }
            drawPath(p, Brush.horizontalGradient(listOf(Color(0xFF8C8577), Color(0xFF5E584E))))
            drawPath(p, Color.Black.copy(alpha = 0.25f), style = Stroke(1f * d))
            val c = Offset(w / 2, w * 0.55f)
            drawCircle(Color(0xFFF2D58A), w * 0.2f, c)
            drawCircle(Color(0xFF746D61), w * 0.17f, Offset(c.x + w * 0.09f, c.y - w * 0.04f))
            listOf(0.62f, 0.72f).forEach { f -> drawCircle(Color(0xFFF2D58A), 1.2f * d, Offset(w * (0.3f + f * 0.4f), h * f)) }
        }
        else -> Unit // The remaining ornaments are supplied as images.
    }
}

/** One thing to put on the plank, ringed while it's the one there; [moves]: it stands elsewhere and would move here. */
@Composable
internal fun Tile(name: String?, on: Boolean, onClick: () -> Unit, moves: Boolean = false, art: @Composable () -> Unit) {
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(10.dp))
            .border(2.dp, if (on) U.c.accent else U.c.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Every tile the same size, whatever stands in it and however long its name.
        Box(Modifier.fillMaxWidth().height(if (name == null) 44.dp else 100.dp), contentAlignment = Alignment.BottomCenter) {
            art()
            // It stands elsewhere on the shelf: a mark over the picture, not a line that makes the tile taller.
            if (moves) Text(
                stringResource(R.string.decor_elsewhere),
                style = UType.Small.copy(color = U.c.bg, fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp)),
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopCenter).clip(RoundedCornerShape(6.dp)).background(U.c.gold).padding(horizontal = 4.dp),
            )
        }
        if (name != null) Text(
            name, style = UType.Small.copy(color = if (on) U.c.accent else U.c.muted), textAlign = TextAlign.Center,
            minLines = 2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

internal fun woodName(w: Wood) = when (w) {
    Wood.OAK -> R.string.wood_oak; Wood.WALNUT -> R.string.wood_walnut; Wood.EBONY -> R.string.wood_ebony
    Wood.BIRCH -> R.string.wood_birch; Wood.WHITE -> R.string.wood_white
    Wood.CHERRY -> R.string.wood_cherry; Wood.DRIFTWOOD -> R.string.wood_driftwood; Wood.CARVED -> R.string.wood_carved
}

internal fun trimName(t: Trim) = when (t) {
    Trim.NONE -> R.string.trim_none; Trim.BRASS -> R.string.trim_brass; Trim.LIGHTS -> R.string.trim_lights
    Trim.IVY -> R.string.trim_ivy; Trim.LACE -> R.string.trim_lace
    Trim.BUNTING -> R.string.trim_bunting; Trim.AUTUMN -> R.string.trim_autumn; Trim.WINTER -> R.string.trim_winter
    Trim.LAVENDER -> R.string.trim_lavender; Trim.STARS -> R.string.trim_stars; Trim.LANTERNS -> R.string.trim_lanterns
    Trim.MOSS -> R.string.trim_moss; Trim.CRANES -> R.string.trim_cranes
}

internal fun ornamentName(o: Ornament) = when (o) {
    Ornament.VIXEN -> R.string.decor_vixen
    Ornament.TEACAT -> R.string.decor_teacat
    Ornament.READER -> R.string.decor_reader
    Ornament.WIZARD -> R.string.decor_wizard
    Ornament.COTTAGE -> R.string.decor_cottage
    Ornament.ARMILLARY -> R.string.decor_armillary
    Ornament.GRAMOPHONE -> R.string.decor_gramophone
    Ornament.PHONE -> R.string.decor_phone
    Ornament.CRESCENT -> R.string.decor_crescent
    Ornament.SHIP -> R.string.decor_ship
    Ornament.TYPEWRITER -> R.string.decor_typewriter
    Ornament.SNOWBALL -> R.string.decor_snowball
    Ornament.ORCHID -> R.string.decor_orchid
    Ornament.BUST -> R.string.decor_bust
    Ornament.COPPER -> R.string.decor_copper
    Ornament.RUBIES -> R.string.decor_rubies
    Ornament.PLANT -> R.string.decor_plant; Ornament.CANDLES -> R.string.decor_candles; Ornament.CRYSTAL -> R.string.decor_crystal
    Ornament.HOURGLASS -> R.string.decor_hourglass; Ornament.GLOBE -> R.string.decor_globe; Ornament.BOOKEND -> R.string.decor_bookend
    Ornament.TEAPOT -> R.string.decor_teapot; Ornament.POTIONS -> R.string.decor_potions; Ornament.OWL -> R.string.decor_owl
    Ornament.DRAGON -> R.string.decor_dragon; Ornament.LAMP -> R.string.decor_lamp; Ornament.CACTUS -> R.string.decor_cactus
    Ornament.SKULL -> R.string.decor_skull; Ornament.TERRARIUM -> R.string.decor_terrarium
}
