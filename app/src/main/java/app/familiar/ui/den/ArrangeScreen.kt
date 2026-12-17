package app.familiar.ui.den

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.familiar.R
import app.familiar.container
import app.familiar.domain.Item
import app.familiar.ui.FamiliarData
import app.familiar.ui.Go
import app.familiar.ui.components.SoftButton
import app.familiar.ui.components.TopBar
import app.familiar.ui.pix.Moves
import app.familiar.ui.pix.Room
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/** A piece as the arranging screen holds it: its picture, the box its pixels fill where it was drawn, and those pixels. */
private class Held(val key: String, val image: ImageBitmap, val left: Int, val top: Int, val right: Int, val bottom: Int, val solid: (Int, Int) -> Boolean)

/**
 * The den's pieces, each picked up and put where the reader likes it (#96): a finger drags a piece along the
 * room's pixels, and it stays where it is let go. The den itself stays put; so does the familiar, in the middle.
 */
@Composable
fun ArrangeScreen(data: FamiliarData, go: Go) {
    val container = LocalContext.current.container
    val placed = data.settings.placed.mapNotNull { Item.of(it) }.toSet()
    val hour = Instant.ofEpochMilli(app.familiar.ui.components.rememberNow(30_000)).atZone(ZoneId.systemDefault()).hour
    val daylight = app.familiar.domain.Daylight.at(hour)
    val night = hour < 6 || hour >= 20
    val season = data.season
    val saved = data.moves
    // Moves made here show at once; they are written when the finger lifts.
    var moves by remember { mutableStateOf(saved) }
    var picked by remember { mutableStateOf<String?>(null) }
    val bare by produceState(null as ImageBitmap?, placed, night) { value = withContext(Dispatchers.Default) { Room.bare(placed, night).bitmap() } }
    val pieces by produceState(emptyList<Held>(), placed, night, season, daylight) {
        value = withContext(Dispatchers.Default) {
            Room.pieces(placed, season, night, daylight).mapNotNull { p ->
                val l = Room.picture(p.path) ?: return@mapNotNull null
                Held(p.key, l.px.bitmap(), l.left, l.top, l.right, l.bottom) { x, y -> l.px.has(x, y) }
            }
        }
    }
    fun save(m: Moves) {
        moves = m
        container.scope.launch { container.settings.update { it.copy(denMoves = m.encode()) } }
    }
    /** How far [h] may go: its pixels stay inside the room. */
    fun clamp(h: Held, at: Pair<Int, Int>) = at.first.coerceIn(-h.left, Room.W - 1 - h.right) to at.second.coerceIn(-h.top, Room.H - 1 - h.bottom)
    /** The topmost piece under the room's pixel ([x], [y]), with a pixel or two to spare round thin ones. */
    fun under(x: Int, y: Int): Held? = pieces.lastOrNull { h ->
        val (dx, dy) = moves[h.key] ?: (0 to 0)
        (-2..2).any { oy -> (-2..2).any { ox -> h.solid(x - dx + ox, y - dy + oy) } }
    }

    Column(Modifier.fillMaxSize().background(U.screen).statusBarsPadding()) {
        TopBar(stringResource(R.string.arrange), { go.back() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Text(stringResource(R.string.arrange_text), style = UType.Sub)
            Spacer(Modifier.height(12.dp))
            // The scale of the picture on screen, to turn a finger's way into the room's pixels.
            val scale = remember { floatArrayOf(1f) }
            val ink = U.c.accent
            Canvas(
                Modifier.fillMaxWidth().aspectRatio(Room.W / Room.H.toFloat()).clip(U.RXl).background(Color(0xFF2A2030))
                    .pointerInput(pieces) {
                        detectTapGestures { o -> picked = under((o.x / scale[0]).toInt(), (o.y / scale[0]).toInt())?.key }
                    }
                    .pointerInput(pieces) {
                        var held: Held? = null
                        var from = 0 to 0
                        var way = Offset.Zero
                        detectDragGestures(
                            onDragStart = { o ->
                                held = under((o.x / scale[0]).toInt(), (o.y / scale[0]).toInt())
                                picked = held?.key
                                from = held?.let { moves[it.key] } ?: (0 to 0)
                                way = Offset.Zero
                            },
                            onDragEnd = { held?.let { save(moves) }; held = null },
                            onDragCancel = { held = null; moves = data.moves },
                        ) { change, amount ->
                            val h = held ?: return@detectDragGestures
                            change.consume()
                            way += amount
                            val at = clamp(h, from.first + (way.x / scale[0]).toInt() to from.second + (way.y / scale[0]).toInt())
                            if (at != moves[h.key]) moves = moves.with(h.key, at)
                        }
                    },
            ) {
                val k = minOf(size.width / Room.W, size.height / Room.H)
                scale[0] = k
                val whole = IntSize((Room.W * k).toInt(), (Room.H * k).toInt())
                bare?.let { drawImage(it, dstOffset = IntOffset.Zero, dstSize = whole, filterQuality = FilterQuality.None) }
                pieces.forEach { h ->
                    val (dx, dy) = moves[h.key] ?: (0 to 0)
                    drawImage(h.image, dstOffset = IntOffset((dx * k).toInt(), (dy * k).toInt()), dstSize = whole, filterQuality = FilterQuality.None)
                }
                // Where the familiar stands, so the pieces can be set round it.
                drawOval(Color.Black.copy(alpha = 0.25f), Offset((Room.W / 2 - 18) * k, (Room.FLOOR_Y - 3) * k), Size(36 * k, 5 * k))
                pieces.firstOrNull { it.key == picked }?.let { h ->
                    val (dx, dy) = moves[h.key] ?: (0 to 0)
                    drawRect(
                        ink, Offset((h.left + dx - 1) * k, (h.top + dy - 1) * k), Size((h.right - h.left + 3) * k, (h.bottom - h.top + 3) * k),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val selected = picked
            when {
                pieces.isEmpty() -> Text(stringResource(R.string.arrange_empty), style = UType.Muted)
                selected == null -> Text(stringResource(R.string.arrange_pick), style = UType.Muted)
                else -> {
                    val item = Item.of(selected)
                    Text(if (item == null) stringResource(R.string.season_decor) else app.familiar.ui.itemName(item), style = UType.Strong)
                    Text(stringResource(R.string.arrange_move), style = UType.Muted)
                }
            }
        }
        if (moves.by.isNotEmpty()) Row(Modifier.navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val one = picked?.takeIf { moves[it] != null }
            if (one != null) SoftButton(
                stringResource(R.string.arrange_back), { save(moves.with(one, null)) }, Modifier.weight(1f),
            )
            SoftButton(
                stringResource(R.string.arrange_reset), { save(Moves.NONE) }, Modifier.weight(1f),
                color = U.c.gold, soft = U.c.goldSoft, icon = Icons.Rounded.Replay,
            )
        }
    }
}
