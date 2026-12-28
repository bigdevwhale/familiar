package app.familiar.ui.books

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.alpha
import app.familiar.domain.Cast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.familiar.R
import app.familiar.container
import app.familiar.data.Bond
import app.familiar.data.Book
import app.familiar.data.Covers
import app.familiar.data.Person
import app.familiar.ui.FamiliarData
import app.familiar.ui.components.PrimaryButton
import app.familiar.ui.components.UTextField
import app.familiar.ui.theme.Cormorant
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** A person's part in the story (#146). */
enum class Role(val icon: ImageVector, val argb: Long, @StringRes val label: Int) {
    HERO(Icons.Rounded.AutoAwesome, 0xFFE0B04A, R.string.role_hero),
    ALLY(Icons.Rounded.Shield, 0xFF5DB37E, R.string.role_ally),
    VILLAIN(Icons.Rounded.Whatshot, 0xFFD2475A, R.string.role_villain),
    SIDE(Icons.Rounded.Person, 0xFF8C8AA6, R.string.role_side),
    MYSTERY(Icons.Rounded.HelpOutline, 0xFF8E6BD8, R.string.role_mystery);

    val color get() = Color(argb)

    companion object { fun of(name: String) = entries.firstOrNull { it.name == name } }
}

/** What kind of bond two people have (#146): each with its glyph and colour on the map. */
enum class Tie(val icon: ImageVector, val argb: Long, @StringRes val label: Int) {
    FRIEND(Icons.Rounded.Handshake, 0xFF5DB37E, R.string.tie_friend),
    LOVE(Icons.Rounded.Favorite, 0xFFE2789C, R.string.tie_love),
    FAMILY(Icons.Rounded.FamilyRestroom, 0xFFE0B04A, R.string.tie_family),
    MENTOR(Icons.Rounded.School, 0xFF3FB0C9, R.string.tie_mentor),
    ALLY(Icons.Rounded.Shield, 0xFF4FA3A0, R.string.tie_ally),
    RIVAL(Icons.Rounded.EmojiEvents, 0xFFE08A3C, R.string.tie_rival),
    ENEMY(Icons.Rounded.FlashOn, 0xFFD2475A, R.string.tie_enemy),
    OTHER(Icons.Rounded.MoreHoriz, 0xFF8C8AA6, R.string.tie_other);

    val color get() = Color(argb)

    companion object { fun of(name: String) = entries.firstOrNull { it.name == name } ?: OTHER }
}

/** Colours for people without a part, given in turn so no two side by side look alike. */
private val inks = listOf(0xFF8E6BD8, 0xFF3FB0C9, 0xFFE2789C, 0xFFE08A3C, 0xFF4E9A69, 0xFFC27FD0, 0xFF4F6C9E, 0xFFA4673E)

internal fun colorOf(p: Person, people: List<Person>): Color =
    partColor(p.role) ?: Color(inks[Math.floorMod(people.indexOfFirst { it.id == p.id }.coerceAtLeast(0), inks.size)])

/** A part of the reader's own making: any words in [Person.role] that aren't one of [Role]'s names. */
private fun custom(role: String) = role.isNotBlank() && Role.of(role) == null

/** The part's colour: [Role]'s own, or for a part of one's own one of [inks] picked by its words, the same in every book. */
private fun partColor(role: String): Color? =
    Role.of(role)?.color ?: if (custom(role)) Color(inks[Math.floorMod(role.trim().lowercase().hashCode(), inks.size)]) else null

private fun partIcon(role: String): ImageVector = Role.of(role)?.icon ?: Icons.AutoMirrored.Rounded.Label

@Composable
private fun partLabel(role: String): String = Role.of(role)?.let { stringResource(it.label) } ?: role.trim()

/**
 * The people of a book (#146): a card for each, with a picture and their part in the story, and a map of who is who to
 * whom, so a long cast doesn't have to live in the notes. With [cycle], only the people of the whole cycle [book] is a
 * volume of (#159). [onWriting] says when someone is being written down, or no longer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeopleTab(book: Book, data: FamiliarData, cycle: Boolean = false, onWriting: (Boolean) -> Unit = {}) {
    val cast = remember(book, data.books, data.characters, data.bonds, cycle) {
        if (cycle) Cast.ofCycle(book, data.books, data.characters, data.bonds) else Cast.of(book, data.books, data.characters, data.bonds)
    }
    val people = cast.people
    val bonds = cast.bonds
    // Someone from the volume before, not here yet, to be carried over (#163).
    val before = remember(book, data.books, data.characters, data.bonds, cycle) { if (cycle) null else Cast.previous(book, data.books, data.characters, data.bonds) }
    var carrying by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Person?>(null) }
    var adding by remember { mutableStateOf(false) }
    var bonding by remember { mutableStateOf<Bond?>(null) }
    var linkFrom by remember { mutableStateOf<Long?>(null) }
    var wide by remember { mutableStateOf(false) }
    val writing = adding || open != null || bonding != null || linkFrom != null || carrying
    val tell by androidx.compose.runtime.rememberUpdatedState(onWriting)
    androidx.compose.runtime.LaunchedEffect(writing) { tell(writing) }

    Spacer(Modifier.height(18.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.people_tab), style = UType.Title.copy(fontSize = 23.sp), modifier = Modifier.weight(1f))
        if (people.size >= 2) Pill(stringResource(R.string.bond_short), Icons.Rounded.AddLink, U.c.gold) { linkFrom = people.first().id }
        Spacer(Modifier.width(8.dp))
        Pill(stringResource(R.string.person_short), Icons.Rounded.PersonAdd, U.c.accent) { adding = true }
    }
    Spacer(Modifier.height(12.dp))

    if (people.isEmpty()) EmptyCast(cycle) { adding = true }
    if (before != null) {
        val (from, who) = before
        // Their faces, looking in from the volume before.
        Row(
            Modifier.fillMaxWidth().padding(top = if (people.isEmpty()) 12.dp else 0.dp, bottom = 14.dp).clip(RoundedCornerShape(16.dp)).background(U.c.goldSoft)
                .clickable { carrying = true }.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-12).dp)) { who.take(3).forEach { Portrait(it, colorOf(it, who), 36.dp, ring = 2.dp) } }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.cast_carry), style = UType.Strong.copy(fontSize = 14.sp))
                Text(stringResource(R.string.cast_carry_from, from.title, who.size), style = UType.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = U.c.gold, modifier = Modifier.size(20.dp))
        }
    }
    if (people.size >= 2) {
        // Arranged by hand, the map is shown as the reader arranged it (#161); a tap opens it wide.
        if (people.any { it.x != null }) CastBoard(
            people, bonds, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)).border(1.dp, U.c.line, RoundedCornerShape(20.dp))
                .clickable(onClickLabel = stringResource(R.string.map_open)) { wide = true },
        )
        // A big cast can't be read as one web: then one person at a time, with those bound to them round about.
        else if (people.size > 12 || bonds.size > 16) EgoMap(people, bonds, { open = it }, { bonding = it })
        else BondMap(people, bonds, { open = it }, { bonding = it })
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1f).padding(top = 6.dp)) { TieLegend(bonds) }
            Spacer(Modifier.width(8.dp))
            Pill(stringResource(R.string.map_open), Icons.Rounded.OpenInFull, U.c.accent) { wide = true }
        }
        Spacer(Modifier.height(16.dp))
    }
    // The cast, two cards to a row.
    people.chunked(2).forEach { pair ->
        // Both cards of a row as tall as the taller one.
        Row(Modifier.padding(bottom = 10.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { p -> CastCard(p, people, bonds, Modifier.weight(1f).fillMaxHeight()) { open = p } }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    // Parts of the reader's own, from every book, commonest first.
    val own = remember(data.characters) {
        data.characters.map { it.role }.filter(::custom).groupingBy { it.trim() }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
    }
    val volumes = remember(book, data.books) { data.books.count { Cast.sameCycle(it, book) } }
    // Kept beneath the sheets: they open over it, and it is still there when they close.
    if (wide && people.size >= 2) WideMap(
        if (cycle) book.series.trim() else book.title, people, bonds, { open = it }, { bonding = it }, { linkFrom = people.first().id }, { adding = true },
    ) { wide = false }
    if (carrying && before != null) CarryCast(book, before.first, before.second, data) { carrying = false }
    if (adding) PersonSheet(book, null, people, bonds, { adding = false }, onLink = {}, onBond = {}, own = own, everyone = data.characters, volumes = volumes, cycle = cycle)
    open?.let { p ->
        PersonSheet(book, p, people, bonds, { open = null }, onLink = { open = null; linkFrom = p.id }, onBond = { open = null; bonding = it }, own = own, everyone = data.characters, volumes = volumes, cycle = cycle)
    }
    linkFrom?.let { from -> BondSheet(book, people, null, from, data.bonds) { linkFrom = null } }
    bonding?.let { b -> BondSheet(book, people, b, b.fromId, data.bonds) { bonding = null } }
}

/** What each glyph on the map stands for: the kinds of bond there are, and the reader's own under their own words. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TieLegend(bonds: List<Bond>, rows: Int = Int.MAX_VALUE) {
    val used = bonds.distinctBy { if (it.icon.isBlank() && it.argb == 0L) it.kind to "" else it.kind to it.label.trim().lowercase() }
    if (used.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), maxLines = rows) {
        used.forEach { b ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(b.glyph, null, tint = b.color, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (b.icon.isBlank() && b.argb == 0L) stringResource(Tie.of(b.kind).label) else bondWord(b), style = UType.Small.copy(color = U.c.muted))
            }
        }
    }
}

/** A small rounded button with a glyph, for the header. */
@Composable
internal fun Pill(text: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f)).border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = UType.Button.copy(color = color, fontSize = 13.sp))
    }
}

/** No one yet: three empty frames waiting on the wall, and a way to hang the first. */
@Composable
private fun EmptyCast(cycle: Boolean, onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(U.c.surface2, U.c.surface)))
            .border(1.dp, U.c.line, RoundedCornerShape(20.dp)).clickable(onClick = onAdd).padding(vertical = 22.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Role.ALLY, Role.HERO, Role.VILLAIN).forEachIndexed { i, r ->
                val s = if (i == 1) 68.dp else 54.dp
                Box(Modifier.size(s).clip(CircleShape).background(Brush.verticalGradient(listOf(r.color.copy(alpha = 0.55f), r.color.copy(alpha = 0.18f)))).border(2.dp, r.color, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(r.icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(s * 0.42f))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(if (cycle) R.string.people_empty_cycle else R.string.people_empty), style = UType.Muted.copy(textAlign = TextAlign.Center))
        Spacer(Modifier.height(14.dp))
        PrimaryButton(stringResource(R.string.person_add), onAdd, Modifier.fillMaxWidth(), icon = Icons.Rounded.PersonAdd)
    }
}

/** A person's picture in a ring of their colour; without a picture, their initial on a wash of that colour. */
@Composable
internal fun Portrait(p: Person, color: Color, size: Dp, modifier: Modifier = Modifier, ring: Dp = 2.5.dp) {
    val context = LocalContext.current
    val img by produceState(if (p.picture.isBlank()) null else Covers.cached(p.picture), p.picture) {
        value = if (p.picture.isBlank()) null else Covers.load(context, p.picture)
    }
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(color.copy(alpha = 0.6f), color.copy(alpha = 0.2f)))).border(ring, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = img
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().padding(ring).clip(CircleShape), contentScale = ContentScale.Crop)
        else Text(p.name.trim().take(1).uppercase().ifBlank { "?" }, style = UType.Title.copy(color = Color.White, fontSize = (size.value * 0.46f).sp, lineHeight = (size.value * 0.5f).sp))
    }
}

/** A card of the cast: a tall picture, the part they play, their name and a line about them, and their bonds as glyphs. */
@Composable
private fun CastCard(p: Person, people: List<Person>, bonds: List<Bond>, modifier: Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val color = colorOf(p, people)
    val role = p.role.takeIf { it.isNotBlank() }
    val img by produceState(if (p.picture.isBlank()) null else Covers.cached(p.picture), p.picture) {
        value = if (p.picture.isBlank()) null else Covers.load(context, p.picture)
    }
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.clip(shape).background(U.c.surface).border(1.dp, color.copy(alpha = 0.35f), shape).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(150.dp).background(Brush.verticalGradient(listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.12f))))) {
            val bmp = img
            if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else {
                // The part's glyph, large and faint, behind the initial.
                Icon(role?.let(::partIcon) ?: Icons.Rounded.Person, null, tint = Color.White.copy(alpha = 0.10f), modifier = Modifier.size(130.dp).align(Alignment.BottomEnd).offset(x = 24.dp, y = 22.dp))
                Text(
                    p.name.trim().take(1).uppercase(), style = UType.Display.copy(color = Color.White, fontSize = 64.sp, lineHeight = 64.sp),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            // A fade at the foot of the picture, so the card reads as one piece.
            Box(Modifier.fillMaxWidth().height(36.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, U.c.surface))))
            if (role != null) Row(
                Modifier.padding(8.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(partIcon(role), null, tint = partColor(role) ?: Color.White, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(partLabel(role), style = UType.Small.copy(color = Color.White, fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            Text(p.name, style = UType.Title.copy(fontSize = 21.sp, lineHeight = 24.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (p.about.isNotBlank()) Text(p.about, style = UType.Muted.copy(fontSize = 12.5.sp, lineHeight = 17.sp), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            val mine = bonds.filter { it.fromId == p.id || it.toId == p.id }
            if (mine.isNotEmpty()) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                mine.take(5).forEach { b ->
                    Box(Modifier.size(24.dp).clip(CircleShape).background(b.color).border(2.dp, U.c.surface, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(b.glyph, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
                if (mine.size > 5) Text("+${mine.size - 5}", style = UType.Small, modifier = Modifier.padding(start = 10.dp).align(Alignment.CenterVertically))
            }
        }
    }
}

/**
 * The cast round an oval, evenly spaced along it, and a coloured line between those who are bound, the bond's glyph on
 * it. Two bonds between the same pair bow apart, so both show. A tap on a face lights up that one's bonds and dims the
 * rest; a second tap opens the person. A tap on a glyph opens the bond.
 */
@Composable
private fun BondMap(people: List<Person>, bonds: List<Bond>, onPerson: (Person) -> Unit, onBond: (Bond) -> Unit) {
    val density = LocalDensity.current
    val shape = RoundedCornerShape(20.dp)
    var focus by remember { mutableStateOf<Long?>(null) }
    if (focus != null && people.none { it.id == focus }) focus = null
    val node = when {
        people.size > 10 -> 42.dp
        people.size > 6 -> 50.dp
        else -> 62.dp
    }
    val label = if (people.size > 8) 76.dp else 96.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = with(density) { maxWidth.toPx() }
        val r = with(density) { node.toPx() } / 2f
        val plate = with(density) { 20.dp.toPx() }
        val rx = w / 2f - r - with(density) { 26.dp.toPx() }
        val step = with(density) { 86.dp.toPx() }
        // Up to twelve stand round one oval; a bigger cast stands on ovals inside one another, the map as tall as they need.
        val many = people.size > 12
        val rings = if (many) (0 until 4).map { rx - it * step }.filter { it >= with(density) { 20.dp.toPx() } } else listOf(rx)
        fun perimeter(a: Float, b: Float) = (PI * (3 * (a + b) - kotlin.math.sqrt(((3 * a + b) * (a + 3 * b)).toDouble()))).toFloat()
        val ry = if (!many) {
            val tall = when {
                people.size <= 3 -> 1.35f
                people.size <= 8 -> 1f
                else -> 0.78f
            }
            w / tall / 2f - r - plate
        } else {
            var y = rx
            while (rings.indices.sumOf { k -> (perimeter(rings[k], y - k * step) / step).toInt() } < people.size) y += step / 4
            y
        }
        // A strip at the top for the line that says what a tap does.
        val top = with(density) { 26.dp.toPx() }
        val h = 2 * (ry + r + plate) + top
        Box(
            Modifier.fillMaxWidth().height(with(density) { h.toDp() }).clip(shape)
                .background(Brush.radialGradient(listOf(U.c.surface2, U.c.surface)))
                .border(1.dp, U.c.line, shape)
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { focus = null },
        ) {
        val cy = top + (h - top) / 2f - plate / 2
        val ovals = rings.mapIndexed { k, x -> x to (ry - k * step) }
        val at = remember(people.map { it.id }, bonds.size, w, h) {
            // The most bound stand on the inner ovals, where their lines are short.
            val order = if (many) people.sortedByDescending { p -> bonds.count { it.fromId == p.id || it.toId == p.id } } else people
            val caps = ovals.map { (a, b) -> perimeter(a, b) }
            val total = caps.sum()
            val counts = ovals.indices.map { k -> (people.size * caps[k] / total).toInt() }.toMutableList()
            counts[0] += people.size - counts.sum()
            val inner = ovals.indices.reversed().toList()
            var next = 0
            val out = mutableMapOf<Long, Offset>()
            inner.forEach { k ->
                val (ax, by) = ovals[k]
                val count = counts[k]
                // Even steps along the oval's length, not its angle: on a tall oval angles crowd the top and bottom.
                val n = 720
                val pts = List(n + 1) { j -> val a = -PI / 2 + 2 * PI * j / n; Offset(w / 2f + (ax * cos(a)).toFloat(), cy + (by * sin(a)).toFloat()) }
                val run = FloatArray(n + 1)
                for (j in 1..n) run[j] = run[j - 1] + (pts[j] - pts[j - 1]).getDistance()
                val length = run[n]
                // Every other oval half a step round, so faces don't stand in a column.
                val shift = if (k % 2 == 1) 0.5f else 0f
                repeat(count) { i ->
                    val want = if (people.size == 2) length / 4 + length / 2 * i else length * ((i + shift) / count)
                    var j = 0
                    while (j < n && run[j] < want) j++
                    out[order[next++].id] = pts[j]
                }
            }
            out
        }
        // Bonds between the same two bow apart: each its own bend, on a side fixed by the pair, not by direction.
        val bend = remember(bonds) { bends(bonds) }
        val gap = with(density) { 34.dp.toPx() }
        fun mid(b: Bond): Pair<Offset, Offset>? {
            val a = at[b.fromId] ?: return null
            val z = at[b.toId] ?: return null
            val lo = at[minOf(b.fromId, b.toId)]!!
            val hi = at[maxOf(b.fromId, b.toId)]!!
            val d = hi - lo
            val len = d.getDistance().coerceAtLeast(1f)
            val normal = Offset(-d.y / len, d.x / len)
            val m = (a + z) / 2f + normal * (gap * (bend[b.id] ?: 0f))
            // The control point that makes the curve pass through m.
            return m to (m * 2f - (a + z) / 2f)
        }
        fun lit(b: Bond) = focus == null || b.fromId == focus || b.toId == focus
        // A crowded map draws its bonds as faint threads; a tap on someone brings theirs out, with their glyphs.
        val dense = people.size > 12 || bonds.size > 16
        fun glyph(b: Bond) = if (dense) focus != null && lit(b) else true
        val ring = U.c.line
        Canvas(Modifier.fillMaxSize()) {
            // A faint ring the cast stands on.
            ovals.forEach { (ax, by) -> drawOval(ring.copy(alpha = 0.6f), topLeft = Offset(w / 2f - ax, cy - by), size = androidx.compose.ui.geometry.Size(ax * 2, by * 2), style = Stroke(1.dp.toPx())) }
            bonds.sortedBy { lit(it) }.forEach { b ->
                val a = at[b.fromId] ?: return@forEach
                val z = at[b.toId] ?: return@forEach
                val (_, ctrl) = mid(b) ?: return@forEach
                val c = b.color.copy(alpha = when {
                    dense && focus == null -> 0.35f
                    lit(b) -> 0.9f
                    dense -> 0.06f
                    else -> 0.15f
                })
                val width = (if (dense && focus == null) 1.5f else if (lit(b) && focus != null) 4f else 3f).dp.toPx()
                bondLine(a, z, ctrl, r, r, c, width, glyph(b), b.mutual)
            }
        }
        // The bond's glyph on its line, and the reader's own word for it under the glyph.
        bonds.sortedBy { lit(it) }.forEach { b ->
            if (!glyph(b)) return@forEach
            val (m, _) = mid(b) ?: return@forEach
            val fade = if (lit(b)) 1f else 0.2f
            BondGlyph(
                b, words = focus != null && lit(b) || TieGlyph.of(b.icon) == null,
                Modifier.offset { IntOffset((m.x - with(density) { 40.dp.toPx() }).roundToInt(), (m.y - with(density) { 15.dp.toPx() }).roundToInt()) }
                    .width(80.dp).graphicsLayer { alpha = fade }.clickable { onBond(b) },
            )
        }
        val near = focus?.let { f -> bonds.filter { it.fromId == f || it.toId == f }.flatMap { listOf(it.fromId, it.toId) }.toSet() + f }
        people.forEach { p ->
            val o = at[p.id] ?: return@forEach
            val c = colorOf(p, people)
            val chosen = p.id == focus
            Column(
                Modifier.offset { IntOffset((o.x - with(density) { label.toPx() } / 2).roundToInt(), (o.y - r).roundToInt()) }.width(label)
                    .graphicsLayer { alpha = if (near == null || p.id in near) 1f else 0.3f }
                    .clickable { if (chosen) onPerson(p) else focus = p.id },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Portrait(p, c, node, ring = if (chosen) 4.dp else 3.dp)
                Text(
                    p.name, style = UType.Small.copy(color = U.c.ink, fontSize = if (people.size > 10) 11.sp else 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(8.dp)).background(if (chosen) c.copy(alpha = 0.35f) else U.c.bg.copy(alpha = 0.75f)).padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
        }
        // What a tap does, and then a second one.
        val chosen = people.firstOrNull { it.id == focus }
        if (chosen != null || dense) {
            Text(
                if (chosen != null) stringResource(R.string.people_focus, chosen.name) else stringResource(R.string.people_focus_hint), style = UType.Small.copy(color = U.c.muted, fontSize = 11.sp, textAlign = TextAlign.Center),
                modifier = Modifier.align(Alignment.TopCenter).padding(vertical = 6.dp).clip(RoundedCornerShape(8.dp)).background(U.c.surface.copy(alpha = 0.9f)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
    }
}

/**
 * One person in the middle and everyone bound to them round about, the bond's glyph on each line, for a cast too big
 * to draw as one web. A tap on someone round about puts them in the middle; a tap on the middle opens them. The strip
 * above picks anyone, the most bound first.
 */
@Composable
private fun EgoMap(people: List<Person>, bonds: List<Bond>, onPerson: (Person) -> Unit, onBond: (Bond) -> Unit) {
    val density = LocalDensity.current
    val shape = RoundedCornerShape(20.dp)
    val degree = remember(people, bonds) { people.associate { p -> p.id to bonds.count { it.fromId == p.id || it.toId == p.id } } }
    val byDegree = remember(people, degree) { people.sortedByDescending { degree[it.id] ?: 0 } }
    var centre by remember { mutableStateOf(byDegree.first().id) }
    val me = people.firstOrNull { it.id == centre } ?: byDegree.first()
    val mine = bonds.filter { it.fromId == me.id || it.toId == me.id }
    val around = mine.map { if (it.fromId == me.id) it.toId else it.fromId }.distinct().mapNotNull { id -> people.firstOrNull { it.id == id } }
    val strip = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(me.id) { byDegree.indexOfFirst { it.id == me.id }.takeIf { it >= 0 }?.let { strip.animateScrollToItem(maxOf(0, it - 2)) } }

    androidx.compose.foundation.lazy.LazyRow(state = strip, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        items(byDegree.size) { i ->
            val p = byDegree[i]
            val on = p.id == me.id
            Column(
                Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).background(if (on) colorOf(p, people).copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { centre = p.id }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Portrait(p, colorOf(p, people), 40.dp, ring = if (on) 3.dp else 2.dp)
                Text(p.name, style = UType.Small.copy(fontSize = 10.5.sp, textAlign = TextAlign.Center, color = if (on) U.c.ink else U.c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp, start = 2.dp, end = 2.dp))
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(if (around.size > 8) 0.82f else 1f).clip(shape)
        .background(Brush.radialGradient(listOf(U.c.surface2, U.c.surface))).border(1.dp, U.c.line, shape)) {
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val node = if (around.size > 10) 44.dp else 52.dp
        val big = 72.dp
        val r = with(density) { node.toPx() } / 2f
        val rb = with(density) { big.toPx() } / 2f
        val plate = with(density) { 20.dp.toPx() }
        val top = with(density) { 26.dp.toPx() }
        val c0 = Offset(w / 2f, top + (h - top) / 2f - plate / 2)
        val rx = w / 2f - r - with(density) { 22.dp.toPx() }
        val ry = (h - top) / 2f - r - plate
        val at = remember(around.map { it.id }, w, h) {
            val n = 720
            val pts = List(n + 1) { j -> val a = -PI / 2 + 2 * PI * j / n; Offset(c0.x + (rx * cos(a)).toFloat(), c0.y + (ry * sin(a)).toFloat()) }
            val run = FloatArray(n + 1)
            for (j in 1..n) run[j] = run[j - 1] + (pts[j] - pts[j - 1]).getDistance()
            around.mapIndexed { i, p ->
                val want = run[n] * i / around.size
                var j = 0
                while (j < n && run[j] < want) j++
                p.id to pts[j]
            }.toMap() + (me.id to c0)
        }
        // Two bonds with the same person bow apart, so both show.
        val bend = remember(mine) {
            mine.groupBy { if (it.fromId == me.id) it.toId else it.fromId }.values.flatMap { same -> same.mapIndexed { i, b -> b.id to (i - (same.size - 1) / 2f) } }.toMap()
        }
        val gap = with(density) { 40.dp.toPx() }
        fun curve(b: Bond): Pair<Offset, Offset>? {
            val other = if (b.fromId == me.id) b.toId else b.fromId
            val o = at[other] ?: return null
            val d = o - c0
            val len = d.getDistance().coerceAtLeast(1f)
            val m = (c0 + o) / 2f + Offset(-d.y / len, d.x / len) * (gap * (bend[b.id] ?: 0f))
            return m to (m * 2f - (c0 + o) / 2f)
        }
        Canvas(Modifier.fillMaxSize()) {
            mine.forEach { b ->
                val a = at[b.fromId] ?: return@forEach
                val z = at[b.toId] ?: return@forEach
                val (_, ctrl) = curve(b) ?: return@forEach
                bondLine(a, z, ctrl, if (b.fromId == me.id) rb else r, if (b.toId == me.id) rb else r, b.color.copy(alpha = 0.9f), 3.dp.toPx(), true, b.mutual)
            }
        }
        mine.forEach { b ->
            val (_, ctrl) = curve(b) ?: return@forEach
            // The glyph nearer the one round about than the middle, where there is room for it.
            val o = at[if (b.fromId == me.id) b.toId else b.fromId] ?: return@forEach
            // Halfway along the free stretch between the two faces; a name under the far one takes its share when it stands above.
            val len = (o - c0).getDistance().coerceAtLeast(1f)
            val name = if (o.y < c0.y) with(density) { 24.dp.toPx() } * ((c0.y - o.y) / len) else 0f
            val k = ((rb + (len - r - name)) / 2f / len).coerceIn(0.3f, 0.7f)
            val m = c0 * ((1 - k) * (1 - k)) + ctrl * (2 * k * (1 - k)) + o * (k * k)
            BondGlyph(
                b, words = true,
                Modifier.offset { IntOffset((m.x - with(density) { 40.dp.toPx() }).roundToInt(), (m.y - with(density) { 15.dp.toPx() }).roundToInt()) }
                    .width(80.dp).clickable { onBond(b) },
            )
        }
        (around + me).forEach { p ->
            val o = at[p.id] ?: return@forEach
            val mid = p.id == me.id
            val size = if (mid) big else node
            val half = with(density) { size.toPx() } / 2f
            Column(
                Modifier.offset { IntOffset((o.x - with(density) { 48.dp.toPx() }).roundToInt(), (o.y - half).roundToInt()) }.width(96.dp)
                    .clickable { if (mid) onPerson(p) else centre = p.id },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Portrait(p, colorOf(p, people), size, ring = if (mid) 4.dp else 3.dp)
                Text(
                    p.name, style = UType.Small.copy(color = U.c.ink, fontSize = if (mid) 13.sp else 11.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(8.dp)).background(U.c.bg.copy(alpha = 0.8f)).padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
        }
        Text(
            if (around.isEmpty()) stringResource(R.string.people_alone, me.name) else stringResource(R.string.people_ego_hint),
            style = UType.Small.copy(color = U.c.muted, fontSize = 11.sp, textAlign = TextAlign.Center),
            modifier = Modifier.align(Alignment.TopCenter).padding(vertical = 6.dp).clip(RoundedCornerShape(8.dp)).background(U.c.surface.copy(alpha = 0.9f)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** A section's small heading inside a sheet. */
@Composable
private fun Heading(text: String) = Text(text.uppercase(), style = UType.Eyebrow, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))

/** A choice with a glyph: a part in the story, a kind of bond. */
@Composable
private fun GlyphChip(text: String, icon: ImageVector, color: Color, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) color.copy(alpha = 0.22f) else U.c.surface)
            .border(1.dp, if (on) color else U.c.line, RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (on) color else U.c.muted, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = UType.Button.copy(color = if (on) U.c.ink else U.c.muted, fontSize = 13.sp))
    }
}

/**
 * A person of [book], new or [person] to mend: a big picture to tap, the name, their part, a few words, and (for one
 * already there) their bonds.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PersonSheet(book: Book, person: Person?, people: List<Person>, bonds: List<Bond>, onDismiss: () -> Unit, onLink: () -> Unit, onBond: (Bond) -> Unit, own: List<String> = emptyList(),
    /** Everyone in every book: a part of one's own is renamed and deleted for all of them (#164). */
    everyone: List<Person> = emptyList(),
    /** How many volumes the book's cycle has, 0 without one; and whether the sheet is open from the cycle itself. */
    volumes: Int = 0, cycle: Boolean = false,
) {
    val context = LocalContext.current
    val container = context.container
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(person?.name.orEmpty()) }
    var about by remember { mutableStateOf(person?.about.orEmpty()) }
    var picture by remember { mutableStateOf(person?.picture.orEmpty()) }
    var role by remember { mutableStateOf(person?.role.orEmpty()) }
    var asking by remember { mutableStateOf(false) }
    var shared by remember { mutableStateOf(person?.shared ?: cycle) }
    // The part being renamed, and the one being taken away.
    var renaming by remember { mutableStateOf<String?>(null) }
    var dropping by remember { mutableStateOf(false) }
    // Everyone with this part, in every book.
    fun holders(r: String) = everyone.filter { custom(it.role) && it.role.trim().equals(r.trim(), true) }
    // A part of one's own being written: null while it isn't.
    var making by remember { mutableStateOf<String?>(null) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { Covers.importPicked(context, uri)?.let { picture = it } }
    }
    fun choose() = pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
    val draft = (person ?: Person(bookId = book.id, name = "", at = 0)).copy(name = name.ifBlank { "?" }, picture = picture, role = role)
    val color = partColor(role) ?: if (person != null) colorOf(person, people) else Color(inks[people.size % inks.size])
    fun save() {
        if (name.isBlank()) return
        val p = (person ?: Person(bookId = book.id, name = "", at = System.currentTimeMillis())).copy(name = name.trim(), about = about.trim(), picture = picture, role = role, shared = shared)
        container.write { if (person == null) dao().insertCharacter(p) else dao().updateCharacter(p) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = U.c.bg) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Text(if (cycle) book.series.trim() else book.title, style = UType.Small.copy(color = U.c.muted), maxLines = 1, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(12.dp))
            // The picture, large: a tap puts one in or changes it.
            Box(Modifier.align(Alignment.CenterHorizontally).clickable { choose() }) {
                Portrait(draft, color, 120.dp, ring = 4.dp)
                Box(Modifier.size(38.dp).align(Alignment.BottomEnd).clip(CircleShape).background(color).border(3.dp, U.c.bg, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PhotoCamera, stringResource(R.string.note_picture_add), tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }
            if (picture.isNotBlank()) TextButton(onClick = { picture = "" }, Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.note_picture_remove), color = U.c.muted, style = UType.Small)
            }
            Spacer(Modifier.height(10.dp))
            UTextField(name, { name = it.take(60) }, placeholder = stringResource(R.string.person_name))

            Heading(stringResource(R.string.person_role))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Role.entries.forEach { r -> GlyphChip(stringResource(r.label), r.icon, r.color, role == r.name) { role = if (role == r.name) "" else r.name } }
                // Parts the reader made up, for this person or any other in any book; one nobody holds any more is gone.
                (own + listOf(role)).filter(::custom).distinctBy { it.trim().lowercase() }.forEach { r ->
                    GlyphChip(r.trim(), partIcon(r), partColor(r)!!, role == r) { role = if (role == r) "" else r; making = null; renaming = null }
                }
                if (making == null) Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, U.c.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable { making = "" }.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = U.c.accent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.role_own), style = UType.Button.copy(color = U.c.accent, fontSize = 13.sp))
                }
            }
            // The chosen part, when it's the reader's own, can be put in other words or taken away, everywhere at once (#164).
            if (custom(role) && making == null) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val words = renaming
                if (words == null) {
                    TextButton(onClick = { renaming = role.trim() }) { Text(stringResource(R.string.role_rename), color = U.c.accent, style = UType.Button.copy(fontSize = 13.sp)) }
                    TextButton(onClick = { dropping = true }) { Text(stringResource(R.string.role_delete), color = U.c.danger, style = UType.Button.copy(fontSize = 13.sp)) }
                } else {
                    UTextField(words, { renaming = it.replace("\n", "").take(30) }, Modifier.weight(1f), placeholder = stringResource(R.string.role_own_hint))
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(if (words.isBlank()) U.c.surface2 else U.c.accent).clickable(enabled = words.isNotBlank()) {
                            // Words of a part already there join it to that one.
                            val to = Role.entries.firstOrNull { context.getString(it.label).equals(words.trim(), true) }?.name
                                ?: own.firstOrNull { it.trim().equals(words.trim(), true) && !it.trim().equals(role.trim(), true) } ?: words.trim()
                            val all = holders(role)
                            if (all.isNotEmpty()) container.write { dao().updateCharacters(all.map { it.copy(role = to) }) }
                            role = to; renaming = null
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Check, stringResource(R.string.save), tint = if (words.isBlank()) U.c.muted else U.c.onAccent) }
                }
            }
            making?.let { words ->
                fun done() {
                    val r = words.trim()
                    // The same words as a part already there choose that one, not a twin.
                    if (r.isNotEmpty()) role = Role.entries.firstOrNull { context.getString(it.label).equals(r, true) }?.name
                        ?: own.firstOrNull { it.trim().equals(r, true) } ?: r
                    making = null
                }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    UTextField(words, { making = it.replace("\n", "").take(30) }, Modifier.weight(1f), placeholder = stringResource(R.string.role_own_hint))
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(if (words.isBlank()) U.c.surface2 else U.c.accent).clickable { done() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Check, stringResource(R.string.role_own_done), tint = if (words.isBlank()) U.c.muted else U.c.onAccent) }
                }
            }

            // In every volume of the cycle, or in this book alone (#159).
            if (volumes >= 2 || shared) Row(
                Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(14.dp)).background(U.c.surface).border(1.dp, if (shared) U.c.gold else U.c.line, RoundedCornerShape(14.dp))
                    .clickable { shared = !shared }.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.person_shared), style = UType.Strong.copy(fontSize = 14.sp))
                    Text(stringResource(if (shared) R.string.person_shared_on else R.string.person_shared_off, book.series.trim()), style = UType.Muted)
                }
                androidx.compose.material3.Switch(shared, { shared = it }, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = U.c.gold))
            }

            Heading(stringResource(R.string.person_about_title))
            UTextField(about, { about = it.take(2000) }, placeholder = stringResource(R.string.person_about), minLines = 4)

            // Their bonds, each a tap from being mended, and a new one.
            if (person != null && people.size >= 2) {
                Heading(stringResource(R.string.person_bonds))
                bonds.filter { it.fromId == person.id || it.toId == person.id }.forEach { b ->
                    val other = people.firstOrNull { it.id == (if (b.fromId == person.id) b.toId else b.fromId) } ?: return@forEach
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(U.c.surface).border(1.dp, U.c.line, RoundedCornerShape(14.dp))
                            .clickable { save(); onBond(b) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(b.color), contentAlignment = Alignment.Center) { Icon(b.glyph, null, tint = Color.White, modifier = Modifier.size(17.dp)) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(bondWord(b), style = UType.Strong.copy(fontSize = 14.sp))
                            Text(if (b.mutual) "↔ ${other.name}" else if (b.fromId == person.id) "→ ${other.name}" else "← ${other.name}", style = UType.Small.copy(color = U.c.muted))
                        }
                        Portrait(other, colorOf(other, people), 34.dp)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, U.c.gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp)).clickable { save(); onLink() }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.AddLink, null, tint = U.c.gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.bond_add), style = UType.Button.copy(color = U.c.gold, fontSize = 14.sp))
                }
            }

            Spacer(Modifier.height(20.dp))
            PrimaryButton(stringResource(R.string.save), { save(); onDismiss() }, Modifier.fillMaxWidth(), enabled = name.isNotBlank(), color = color)
            if (person != null) TextButton(onClick = { asking = true }, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) {
                Text(stringResource(R.string.person_delete), color = U.c.danger, style = UType.Button)
            }
        }
    }
    if (dropping) {
        val all = holders(role)
        app.familiar.ui.components.ConfirmDialog(
            title = stringResource(R.string.role_delete),
            text = stringResource(R.string.role_delete_q, role.trim()),
            confirm = stringResource(R.string.delete),
            danger = true,
            onConfirm = { if (all.isNotEmpty()) container.write { dao().updateCharacters(all.map { it.copy(role = "") }) }; role = ""; dropping = false },
            onDismiss = { dropping = false },
        )
    }
    if (asking && person != null) app.familiar.ui.components.ConfirmDialog(
        title = stringResource(R.string.person_delete),
        text = stringResource(R.string.person_delete_q, person.name),
        confirm = stringResource(R.string.delete),
        danger = true,
        onConfirm = { container.write { dao().deleteCharacter(person) }; asking = false; onDismiss() },
        onDismiss = { asking = false },
    )
}

/** People of the volume [from], to be written into [book] too, with the bonds between them (#163): all of them, or those tapped. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CarryCast(book: Book, from: Book, people: List<Person>, data: FamiliarData, onDismiss: () -> Unit) {
    val container = LocalContext.current.container
    var off by remember { mutableStateOf(emptySet<Long>()) }
    val going = people.filter { it.id !in off }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = U.c.bg) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Text(stringResource(R.string.cast_carry), style = UType.Title)
            Text(stringResource(R.string.cast_carry_text, from.title), style = UType.Sub, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            FlowRow(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                people.forEach { p ->
                    val on = p.id !in off
                    val c = colorOf(p, people)
                    Column(
                        Modifier.width(78.dp).clip(RoundedCornerShape(12.dp)).background(if (on) c.copy(alpha = 0.18f) else Color.Transparent)
                            .toggleable(on, role = androidx.compose.ui.semantics.Role.Checkbox) { off = if (on) off + p.id else off - p.id }.padding(vertical = 8.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Portrait(p, if (on) c else U.c.faint, 54.dp, Modifier.alpha(if (on) 1f else 0.45f), ring = if (on) 3.dp else 1.5.dp)
                        Text(p.name, style = UType.Small.copy(color = if (on) U.c.ink else U.c.muted, textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(stringResource(R.string.cast_carry_do, going.size), {
                val at = System.currentTimeMillis()
                container.write { dao().copyCast(going, data.bonds.filter { it.bookId == from.id }, book.id, at) }
                onDismiss()
            }, Modifier.fillMaxWidth(), enabled = going.isNotEmpty())
        }
    }
}

/** A row of faces to pick one from; [except] can't be picked. */
@Composable
private fun FacePicker(people: List<Person>, chosen: Long, except: Long?, onPick: (Long) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        people.forEach { p ->
            val off = p.id == except
            val on = p.id == chosen
            val c = colorOf(p, people)
            Column(
                Modifier.width(66.dp).clip(RoundedCornerShape(12.dp)).background(if (on) c.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable(enabled = !off) { onPick(p.id) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.then(if (off) Modifier.background(Color.Transparent) else Modifier)) {
                    Portrait(p, if (off) U.c.faint else c, 50.dp, ring = if (on) 3.dp else 1.5.dp)
                }
                Text(p.name, style = UType.Small.copy(color = if (on) U.c.ink else if (off) U.c.faint else U.c.muted, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

/** Kinds of bond that mostly go both ways: a new one of these starts mutual (#165). */
private val both = setOf(Tie.FRIEND, Tie.FAMILY, Tie.ALLY, Tie.RIVAL, Tie.ENEMY)

/**
 * Two people and what the first is to the second, or both to each other: the pair at the top as it will read, the faces
 * and kinds to pick below. The reader's own kinds, from [every] book, stand among the others (#166), each with the glyph
 * and colour it was given (#167).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BondSheet(book: Book, people: List<Person>, bond: Bond?, start: Long, every: List<Bond>, onDismiss: () -> Unit) {
    val container = LocalContext.current.container
    var from by remember { mutableStateOf(bond?.fromId ?: start) }
    var to by remember { mutableStateOf(bond?.toId ?: people.first { it.id != start }.id) }
    var kind by remember { mutableStateOf(Tie.of(bond?.kind.orEmpty()).takeIf { bond != null } ?: Tie.FRIEND) }
    var label by remember { mutableStateOf(bond?.label.orEmpty()) }
    var glyph by remember { mutableStateOf(bond?.icon.orEmpty()) }
    var argb by remember { mutableStateOf(bond?.argb ?: 0L) }
    // Said by the reader, or what the kind mostly is.
    var said by remember { mutableStateOf(bond?.mutual) }
    val mutual = said ?: (kind in both)
    var looking by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var dropping by remember { mutableStateOf(false) }
    val a = people.firstOrNull { it.id == from } ?: people.first()
    val z = people.firstOrNull { it.id == to } ?: people.first { it.id != a.id }
    val draft = (bond ?: Bond(bookId = book.id, fromId = from, toId = to)).copy(fromId = from, toId = to, kind = kind.name, label = label.trim(), mutual = mutual, icon = glyph, argb = argb)
    val color = draft.color
    val own = remember(every) { Cast.ownTies(every) }
    val mine = own.firstOrNull { label.isNotBlank() && Cast.sameTie(it, draft) }
    fun take(o: Bond) { kind = Tie.of(o.kind); label = o.label.trim(); glyph = o.icon; argb = o.argb; renaming = null }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = U.c.bg) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            // The pair as the map will show it.
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(colorOf(a, people).copy(alpha = 0.16f), color.copy(alpha = 0.16f), colorOf(z, people).copy(alpha = 0.16f))))
                    .padding(vertical = 16.dp, horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Portrait(a, colorOf(a, people), 68.dp, ring = 3.dp)
                    Text(a.name, style = UType.Strong.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) { Icon(draft.glyph, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                    Text(bondWord(draft), style = UType.Small.copy(color = color, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    Icon(if (mutual) Icons.Rounded.SyncAlt else Icons.AutoMirrored.Rounded.ArrowForward, null, tint = color, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Portrait(z, colorOf(z, people), 68.dp, ring = 3.dp)
                    Text(z.name, style = UType.Strong.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
            // Both ways with one line, not two drawn apart (#165).
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(U.c.surface).border(1.dp, if (mutual) color else U.c.line, RoundedCornerShape(14.dp))
                    .toggleable(mutual, role = androidx.compose.ui.semantics.Role.Switch) { said = it }.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.bond_mutual), style = UType.Strong.copy(fontSize = 14.sp))
                    Text(stringResource(if (mutual) R.string.bond_mutual_on else R.string.bond_mutual_off, a.name, z.name), style = UType.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                androidx.compose.material3.Switch(mutual, null, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = color))
            }
            Heading(stringResource(R.string.bond_from))
            FacePicker(people, from, null) { from = it; if (to == it) to = people.first { p -> p.id != it }.id }
            Heading(stringResource(R.string.bond_label))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Tie.entries.forEach { t ->
                    GlyphChip(stringResource(t.label), t.icon, t.color, mine == null && kind == t) {
                        // Off one of the reader's own: its words and glyph go with it.
                        if (mine != null) { label = ""; glyph = ""; argb = 0L }
                        kind = t; renaming = null
                    }
                }
                own.forEach { o -> GlyphChip(o.label.trim(), o.glyph, o.color, mine === o) { take(o) } }
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, U.c.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable { kind = Tie.OTHER; label = ""; glyph = ""; argb = 0L; looking = true; renaming = null }.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = U.c.accent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.tie_own), style = UType.Button.copy(color = U.c.accent, fontSize = 13.sp))
                }
            }
            // One of the reader's own can be put in other words or taken off the list, for everyone at once (#166).
            if (mine != null) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val words = renaming
                if (words == null) {
                    TextButton(onClick = { renaming = mine.label.trim() }) { Text(stringResource(R.string.tie_rename), color = U.c.accent, style = UType.Button.copy(fontSize = 13.sp)) }
                    TextButton(onClick = { dropping = true }) { Text(stringResource(R.string.tie_delete), color = U.c.danger, style = UType.Button.copy(fontSize = 13.sp)) }
                } else {
                    UTextField(words, { renaming = it.replace("\n", "").take(30) }, Modifier.weight(1f), placeholder = stringResource(R.string.bond_word))
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(if (words.isBlank()) U.c.surface2 else U.c.accent).clickable(enabled = words.isNotBlank()) {
                            // Words of one already there join it, glyph and all.
                            val into = own.firstOrNull { it !== mine && Cast.sameTie(it, mine.copy(label = words)) }
                            val new = into?.label?.trim() ?: words.trim()
                            val g = into?.icon ?: glyph
                            val c = into?.argb ?: argb
                            container.write { dao().updateBonds(every.filter { Cast.sameTie(it, mine) }.map { it.copy(label = new, icon = g, argb = c) }) }
                            label = new; glyph = g; argb = c; renaming = null
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Check, stringResource(R.string.save), tint = if (words.isBlank()) U.c.muted else U.c.onAccent) }
                }
            }
            if (mine == null || renaming == null) {
                Spacer(Modifier.height(10.dp))
                UTextField(label, {
                    label = it.replace("\n", "").take(30)
                    // The words of one of the reader's own bring its glyph with them.
                    if (glyph.isBlank() && argb == 0L) own.firstOrNull { o -> o.kind == kind.name && o.label.trim().equals(label.trim(), true) }?.let { o -> glyph = o.icon; argb = o.argb }
                }, placeholder = stringResource(R.string.bond_word))
            }
            if (label.isNotBlank() || looking) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).clickable { looking = !looking }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) { Icon(draft.glyph, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.tie_look), style = UType.Strong.copy(fontSize = 14.sp), modifier = Modifier.weight(1f))
                    Icon(if (looking) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = U.c.muted)
                }
                if (looking) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        @Composable
                        fun pick(icon: ImageVector, word: String?, on: Boolean, onPick: () -> Unit) = Box(
                            Modifier.size(42.dp).clip(CircleShape).background(if (on) color else U.c.surface).border(1.dp, if (on) color else U.c.line, CircleShape).clickable(onClick = onPick),
                            contentAlignment = Alignment.Center,
                        ) { Icon(icon, word, tint = if (on) Color.White else U.c.muted, modifier = Modifier.size(21.dp)) }
                        pick(kind.icon, stringResource(R.string.tie_default), glyph.isBlank()) { glyph = "" }
                        TieGlyph.entries.forEach { g -> pick(g.icon, g.name.lowercase(), glyph == g.name) { glyph = g.name } }
                    }
                    FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tieInks.forEach { ink ->
                            val on = color == Color(ink)
                            Box(Modifier.size(34.dp).clip(CircleShape).background(Color(ink)).border(if (on) 3.dp else 0.dp, if (on) U.c.ink else Color.Transparent, CircleShape).clickable { argb = ink })
                        }
                    }
                }
            }
            Heading(stringResource(R.string.bond_to))
            FacePicker(people, to, from) { to = it }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(stringResource(R.string.save), {
                container.write { dao().saveBond(draft) }
                onDismiss()
            }, Modifier.fillMaxWidth(), enabled = from != to, color = color)
            if (bond != null) TextButton(onClick = { container.write { dao().deleteBond(bond) }; onDismiss() }, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) {
                Text(stringResource(R.string.bond_delete), color = U.c.danger, style = UType.Button)
            }
        }
    }
    if (dropping && mine != null) app.familiar.ui.components.ConfirmDialog(
        title = stringResource(R.string.tie_delete), text = stringResource(R.string.tie_delete_q, mine.label.trim()), confirm = stringResource(R.string.delete), danger = true,
        onConfirm = {
            container.write { dao().updateBonds(every.filter { Cast.sameTie(it, mine) }.map { it.copy(label = "", icon = "", argb = 0) }) }
            label = ""; glyph = ""; argb = 0L; dropping = false
        },
        onDismiss = { dropping = false },
    )
}
