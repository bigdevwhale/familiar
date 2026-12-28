package app.familiar.ui.books

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.familiar.R
import app.familiar.container
import app.familiar.data.Bond
import app.familiar.data.Person
import app.familiar.domain.Web
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** The map of who is who on the whole screen (#172): zoomed with a pinch, each portrait put where the reader likes (#161). */
@Composable
internal fun WideMap(title: String, people: List<Person>, bonds: List<Bond>, onPerson: (Person) -> Unit, onBond: (Bond) -> Unit, onLink: () -> Unit, onAdd: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val container = context.container
    var fit by remember { mutableStateOf(0) }
    var closer by remember { mutableStateOf(0) }
    var whole by remember { mutableStateOf(true) }
    var tidying by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(U.c.bg).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.map_title), style = UType.Title.copy(fontSize = 23.sp))
                    Text(title, style = UType.Small.copy(color = U.c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // One button there and back, so that a tap always does something: closer while everyone is in sight, everyone otherwise.
                IconButton(onClick = { if (whole) closer++ else fit++ }) {
                    Icon(if (whole) Icons.Rounded.ZoomIn else Icons.Rounded.FitScreen, stringResource(if (whole) R.string.map_closer else R.string.map_fit), tint = U.c.ink)
                }
                // Always alive: with nobody moved yet it says so and shows everyone, rather than ignoring the finger.
                IconButton(onClick = {
                    if (people.any { it.x != null }) tidying = true
                    else { fit++; android.widget.Toast.makeText(context, R.string.map_tidy_none, android.widget.Toast.LENGTH_SHORT).show() }
                }) { Icon(Icons.Rounded.AutoFixHigh, stringResource(R.string.map_tidy), tint = U.c.ink) }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.map_close), tint = U.c.ink) }
            }
            Text(stringResource(R.string.map_hint), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
            CastBoard(people, bonds, Modifier.weight(1f).fillMaxWidth(), fit, closer, { whole = it }, onPerson, onBond) { at ->
                // Everyone keeps the place they had when the first of them was moved, so the rest don't wander off.
                container.write { dao().updateCharacters(at) }
            }
            Column(Modifier.fillMaxWidth().background(U.c.surface).padding(horizontal = 16.dp, vertical = 10.dp)) {
                TieLegend(bonds, rows = 3)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (people.size >= 2) Pill(stringResource(R.string.bond_short), Icons.Rounded.AddLink, U.c.gold, onLink)
                    Pill(stringResource(R.string.person_short), Icons.Rounded.PersonAdd, U.c.accent, onAdd)
                }
            }
        }
        if (tidying) app.familiar.ui.components.ConfirmDialog(
            title = stringResource(R.string.map_tidy), text = stringResource(R.string.map_tidy_q), confirm = stringResource(R.string.map_tidy_do),
            onConfirm = { container.write { dao().updateCharacters(people.map { it.copy(x = null, y = null) }) }; tidying = false; fit++ },
            onDismiss = { tidying = false },
        )
    }
}

/**
 * The cast where [Web.places] or the reader put them. With [onMove] it is alive: dragged, pinched, a portrait taken up
 * and put down; a tap lights someone's bonds, a second one opens them, a tap on a glyph opens the bond. Without it, a
 * still picture of the same map that fits its box. A new [fit] shows everyone again, a new [closer] comes up to the one
 * whose bonds are lit, or to whoever has the most of them; [onWhole] tells whether everyone is in sight.
 */
@Composable
internal fun CastBoard(
    people: List<Person>, bonds: List<Bond>, modifier: Modifier, fit: Int = 0, closer: Int = 0, onWhole: (Boolean) -> Unit = {},
    onPerson: (Person) -> Unit = {}, onBond: (Bond) -> Unit = {}, onMove: ((List<Person>) -> Unit)? = null,
) {
    val dp = LocalDensity.current.density
    val spots = remember(people, bonds) { Web.places(people, bonds) }
    val held = remember { mutableStateMapOf<Long, Offset>() }
    // Moved ones are where the finger left them until the saved places come back; after «arrange anew» nothing holds them.
    LaunchedEffect(people) { held.keys.toList().forEach { id -> if (people.none { it.id == id && it.x == null }) held.remove(id) } }
    fun at(id: Long): Offset? = held[id] ?: spots[id]?.let { Offset(it.x * dp, it.y * dp) }
    var focus by remember { mutableStateOf<Long?>(null) }
    if (focus != null && people.none { it.id == focus }) focus = null
    val bend = remember(bonds) { bends(bonds) }
    fun curve(b: Bond): Pair<Offset, Offset>? {
        val a = at(b.fromId) ?: return null
        val z = at(b.toId) ?: return null
        val d = if (b.fromId < b.toId) z - a else a - z
        val len = d.getDistance().coerceAtLeast(1f)
        val m = (a + z) / 2f + Offset(-d.y / len, d.x / len) * (36 * dp * (bend[b.id] ?: 0f))
        // The badge sits a little towards the lower of the two: the upper one's name hangs into the line.
        val low = if (z.y > a.y) z - a else a - z
        return m + low / len * (7 * dp * low.y / len) to (m * 2f - (a + z) / 2f)
    }
    fun lit(b: Bond) = focus == null || b.fromId == focus || b.toId == focus
    BoxWithConstraints(modifier.clipToBounds().background(Brush.radialGradient(listOf(U.c.surface2, U.c.bg)))) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        // Everyone in sight, names and all; two people aren't blown up to fill the screen.
        fun whole(who: Collection<Long> = people.map { it.id }, most: Float = 1.35f): Sight {
            val all = who.mapNotNull { at(it) }
            if (all.isEmpty()) return Sight(1f, Offset(w / 2, h / 2))
            // The margin grows with the faces, and the faces grow as the map shrinks: a few rounds settle both.
            var k = 1f
            var pan = Offset.Zero
            repeat(6) {
                val g = grownAt(k)
                val left = all.minOf { it.x } - 58 * dp * g; val right = all.maxOf { it.x } + 58 * dp * g
                val top = all.minOf { it.y } - 38 * dp * g; val bottom = all.maxOf { it.y } + 60 * dp * g
                k = minOf(w / (right - left), h / (bottom - top)).coerceIn(0.15f, most)
                pan = Offset(w / 2 - (left + right) / 2 * k, h / 2 - (top + bottom) / 2 * k)
            }
            return Sight(k, pan)
        }
        val alive = onMove != null
        // «Arrange anew» comes back from the database a moment later: everyone is shown again once they are in their places.
        val byHand = people.any { it.x != null }
        var settled by remember { mutableStateOf(0) }
        LaunchedEffect(byHand) { if (!byHand) { held.clear(); settled++ } }
        // Only a new size or someone coming or going moves the whole map under the reader's fingers.
        val start = remember(w, h, people.size, settled, if (alive) 0 else spots) { whole() }
        var zoom by remember(start) { mutableFloatStateOf(start.zoom) }
        var pan by remember(start) { mutableStateOf(start.pan) }
        // The map glides to where a button sends it; a finger put down stops it there.
        val scope = rememberCoroutineScope()
        var flight by remember { mutableStateOf<Job?>(null) }
        fun fly(to: Sight) {
            flight?.cancel()
            val (z, p) = zoom to pan
            flight = scope.launch { animate(0f, 1f, animationSpec = tween(380)) { t, _ -> zoom = z + (to.zoom - z) * t; pan = p + (to.pan - p) * t } }
        }
        LaunchedEffect(fit) { if (fit > 0) fly(whole()) }
        LaunchedEffect(closer) {
            if (closer > 0) {
                val hero = focus ?: people.maxByOrNull { p -> bonds.count { it.fromId == p.id || it.toId == p.id } }?.id
                val k = (whole().zoom * 2f).coerceAtMost(2.4f)
                // Someone chosen comes with everyone they are tied to, when that is closer than now.
                val company = focus?.let { f -> whole(bonds.filter { it.fromId == f || it.toId == f }.flatMap { listOf(it.fromId, it.toId) }.toSet() + f, k) }
                if (company != null && company.zoom > whole().zoom * 1.2f) fly(company)
                else hero?.let { at(it) }?.let { fly(Sight(k, Offset(w / 2, h / 2) - it * k)) }
            }
        }
        if (alive) {
            val told by rememberUpdatedState(onWhole)
            val all = whole()
            val seen = abs(zoom / all.zoom - 1f) < 0.03f && (pan - all.pan).getDistance() < 12 * dp
            LaunchedEffect(seen) { told(seen) }
        }
        // Seen from afar the faces and names are drawn larger, to be told apart still.
        val grown = grownAt(zoom)
        val node = 58.dp * grown
        val r = node.value * dp / 2f
        val reach by rememberUpdatedState(r)
        val now by rememberUpdatedState(people)
        val lines by rememberUpdatedState(bonds)
        val curved by rememberUpdatedState(::curve)
        val placed by rememberUpdatedState(::at)
        val moved by rememberUpdatedState(onMove)
        val opened by rememberUpdatedState(onPerson)
        val tied by rememberUpdatedState(onBond)
        fun tap(p: Person) { if (focus == p.id) opened(p) else focus = p.id }
        val hand = if (!alive) Modifier else Modifier.pointerInput(start) {
            awaitEachGesture {
                val down = awaitFirstDown()
                flight?.cancel()
                fun board(o: Offset) = (o - pan) / zoom
                val from = board(down.position)
                val who = now.filter { p -> placed(p.id)?.let { (it - from).getDistance() < reach + 8 * dp } == true }.minByOrNull { (placed(it.id)!! - from).getDistance() }
                var travelled = Offset.Zero
                var going = false
                var many = false
                var carried = false
                while (true) {
                    val e = awaitPointerEvent()
                    if (e.changes.count { it.pressed } > 1) many = true
                    if (many) {
                        val c = e.calculateCentroid(useCurrent = false)
                        if (c != Offset.Unspecified) {
                            val to = (zoom * e.calculateZoom()).coerceIn(0.15f, 3f)
                            pan = c + e.calculatePan() - (c - pan) * (to / zoom)
                            zoom = to
                        }
                    } else {
                        val step = e.calculatePan()
                        travelled += step
                        if (!going && travelled.getDistance() > viewConfiguration.touchSlop) going = true
                        if (going) {
                            if (who != null) { placed(who.id)?.let { held[who.id] = it + step / zoom }; carried = true } else pan += step
                        }
                    }
                    if (going || many) e.changes.forEach { if (it.positionChanged()) it.consume() }
                    if (e.changes.all { !it.pressed || it.changedToUp() }) break
                }
                if (carried) moved?.invoke(now.map { p -> placed(p.id)?.let { p.copy(x = it.x / dp, y = it.y / dp) } ?: p })
                else if (!going && !many) {
                    val tie = if (who != null) null else lines.filter { lit(it) }.minByOrNull { b -> curved(b)?.let { (it.first - from).getDistance() } ?: Float.MAX_VALUE }
                        ?.takeIf { b -> curved(b)!!.first.let { (it - from).getDistance() } < maxOf(20 * dp, 22 * dp / zoom) }
                    when {
                        who != null -> tap(who)
                        tie != null -> tied(tie)
                        else -> focus = null
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize().then(hand)) {
            Box(Modifier.fillMaxSize().graphicsLayer { translationX = pan.x; translationY = pan.y; scaleX = zoom; scaleY = zoom; transformOrigin = TransformOrigin(0f, 0f) }) {
                Canvas(Modifier.fillMaxSize()) {
                    bonds.sortedBy { lit(it) }.forEach { b ->
                        val a = at(b.fromId) ?: return@forEach
                        val z = at(b.toId) ?: return@forEach
                        val (_, ctrl) = curve(b) ?: return@forEach
                        bondLine(a, z, ctrl, r, r, b.color.copy(alpha = if (lit(b)) 0.9f else 0.12f), (if (focus != null && lit(b)) 4.dp else 3.dp).toPx(), true, b.mutual)
                    }
                }
                bonds.sortedBy { lit(it) }.forEach { b ->
                    val lit = lit(b)
                    BondGlyph(
                        b, words = focus != null && lit || TieGlyph.of(b.icon) == null,
                        Modifier.offset { curve(b)?.first?.let { IntOffset((it.x - 40 * dp).roundToInt(), (it.y - 15 * dp * grown).roundToInt()) } ?: IntOffset.Zero }.width(80.dp)
                            .graphicsLayer { alpha = if (lit) 1f else 0.15f }
                            .then(if (alive) Modifier.semantics { onClick { tied(b); true } } else Modifier),
                        size = 30.dp * grown,
                    )
                }
                val near = focus?.let { f -> bonds.filter { it.fromId == f || it.toId == f }.flatMap { listOf(it.fromId, it.toId) }.toSet() + f }
                people.forEach { p ->
                    val c = colorOf(p, people)
                    val chosen = p.id == focus
                    Column(
                        Modifier.offset { at(p.id)?.let { IntOffset((it.x - 56 * dp * grown).roundToInt(), (it.y - r).roundToInt()) } ?: IntOffset.Zero }.width(112.dp * grown)
                            .graphicsLayer { alpha = if (near == null || p.id in near) 1f else 0.3f }
                            .then(if (alive) Modifier.semantics { onClick { tap(p); true } } else Modifier),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Portrait(p, c, node, ring = if (chosen) 4.dp else 3.dp)
                        Text(
                            p.name, style = UType.Small.copy(color = U.c.ink, fontSize = 12.sp * grown, lineHeight = 15.sp * grown, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(8.dp)).background(if (chosen) c.copy(alpha = 0.35f) else U.c.bg.copy(alpha = 0.8f)).padding(horizontal = 7.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
        val chosen = people.firstOrNull { it.id == focus }
        if (chosen != null) Text(
            stringResource(R.string.people_focus, chosen.name), style = UType.Small.copy(color = U.c.ink, textAlign = TextAlign.Center),
            modifier = Modifier.align(Alignment.TopCenter).padding(8.dp).clip(RoundedCornerShape(10.dp)).background(U.c.surface.copy(alpha = 0.95f)).clickable { focus = null }.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * How the whole map is seen at the start. Not a data class on purpose: «arrange anew» may give the same
 * numbers again, and only a new object takes the zoom and the place back from the reader's fingers.
 */
private class Sight(val zoom: Float, val pan: Offset)

/** How much larger the faces and names are drawn on a map shrunk to [zoom]. */
private fun grownAt(zoom: Float) = (0.85f / zoom).coerceIn(1f, 1.6f)
