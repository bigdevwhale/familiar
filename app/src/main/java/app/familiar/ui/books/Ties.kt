package app.familiar.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.familiar.data.Bond
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType

/** Glyphs for a bond in the reader's own words (#167). The names are kept in [Bond.icon]: add, don't rename. */
enum class TieGlyph(val icon: ImageVector) {
    GROUPS(Icons.Rounded.Groups), PARTNERS(Icons.Rounded.Link), WORK(Icons.Rounded.Work), CROWN(Icons.Rounded.WorkspacePremium),
    MEDAL(Icons.Rounded.MilitaryTech), LAW(Icons.Rounded.Gavel), CARE(Icons.Rounded.VolunteerActivism), HEAL(Icons.Rounded.Healing),
    BROKEN(Icons.Rounded.HeartBroken), CHILD(Icons.Rounded.ChildCare), ELDER(Icons.Rounded.Elderly), HOME(Icons.Rounded.Cottage),
    PET(Icons.Rounded.Pets), MASK(Icons.Rounded.TheaterComedy), EYE(Icons.Rounded.Visibility), LOCK(Icons.Rounded.Lock),
    KEY(Icons.Rounded.VpnKey), DEBT(Icons.Rounded.Paid), MAGIC(Icons.Rounded.AutoFixHigh), STAR(Icons.Rounded.Star),
    BOOK(Icons.Rounded.MenuBook), MUSIC(Icons.Rounded.MusicNote), ROAD(Icons.Rounded.Explore), ANCHOR(Icons.Rounded.Anchor),
    MOON(Icons.Rounded.NightsStay), FIRE(Icons.Rounded.LocalFireDepartment), LEAF(Icons.Rounded.Spa), CUP(Icons.Rounded.LocalCafe);

    companion object { fun of(name: String) = entries.firstOrNull { it.name == name } }
}

/** Colours to choose a bond's from: the kinds' own and a few between them. */
internal val tieInks = listOf(0xFF5DB37E, 0xFF4FA3A0, 0xFF3FB0C9, 0xFF5B82D6, 0xFF8E6BD8, 0xFFC27FD0, 0xFFE2789C, 0xFFD2475A, 0xFFE08A3C, 0xFFE0B04A, 0xFFA4673E, 0xFF8C8AA6)

/** How a bond looks: its own glyph and colour, or its kind's. */
internal val Bond.glyph: ImageVector get() = TieGlyph.of(icon)?.icon ?: Tie.of(kind).icon
internal val Bond.color: Color get() = if (argb != 0L) Color(argb) else Tie.of(kind).color

@Composable
internal fun bondWord(b: Bond): String = b.label.trim().ifBlank { stringResource(Tie.of(b.kind).label) }

/** The bond's glyph on its line. The words under it only when [words]: a glyph of its own says it already (#167). */
@Composable
internal fun BondGlyph(b: Bond, words: Boolean, modifier: Modifier = Modifier, size: Dp = 30.dp) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size).clip(CircleShape).background(b.color).border(2.dp, U.c.surface, CircleShape), contentAlignment = Alignment.Center) {
            Icon(b.glyph, bondWord(b), tint = Color.White, modifier = Modifier.size(size * 0.54f))
        }
        if (words && b.label.isNotBlank()) Text(
            b.label, style = UType.Small.copy(color = b.color, fontSize = 11.sp, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(6.dp)).background(U.c.surface.copy(alpha = 0.9f)).padding(horizontal = 5.dp),
        )
    }
}

/**
 * A bond's line from [a] to [z] bent through [ctrl], stopping short of the faces ([ra], [rz] their radii), with an arrow
 * at its end, and at both when it is mutual (#165).
 */
internal fun DrawScope.bondLine(a: Offset, z: Offset, ctrl: Offset, ra: Float, rz: Float, color: Color, width: Float, arrows: Boolean, mutual: Boolean) {
    val out = (ctrl - a).let { it / it.getDistance().coerceAtLeast(1f) }
    val inn = (z - ctrl).let { it / it.getDistance().coerceAtLeast(1f) }
    val s = a + out * (ra + (if (mutual) 5.dp else 4.dp).toPx())
    val tip = z - inn * (rz + 5.dp.toPx())
    drawPath(Path().apply { moveTo(s.x, s.y); quadraticTo(ctrl.x, ctrl.y, tip.x, tip.y) }, color, style = Stroke(width, cap = StrokeCap.Round))
    if (!arrows) return
    fun head(at: Offset, dir: Offset) {
        val side = Offset(-dir.y, dir.x) * 5.dp.toPx()
        drawLine(color, at, at - dir * 9.dp.toPx() + side, strokeWidth = width, cap = StrokeCap.Round)
        drawLine(color, at, at - dir * 9.dp.toPx() - side, strokeWidth = width, cap = StrokeCap.Round)
    }
    head(tip, inn)
    if (mutual) head(s, -out)
}

/** How far each bond bows aside, in steps: those between the same two bow apart, on a side fixed by the pair. */
internal fun bends(bonds: List<Bond>): Map<Long, Float> =
    bonds.groupBy { minOf(it.fromId, it.toId) to maxOf(it.fromId, it.toId) }.values.flatMap { same ->
        same.mapIndexed { i, b -> b.id to (i - (same.size - 1) / 2f) }
    }.toMap()
