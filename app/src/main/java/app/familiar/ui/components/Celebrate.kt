package app.familiar.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.familiar.R
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * A moment worth marking: a hatching, a new stage, a familiar found, an achievement. The hero stands on a stage of its
 * own colour, with slow rays turning behind it and a glow, pops in and floats; a burst of sparks in that colour flies out
 * as the window opens, and a few stars keep twinkling round it.
 */
@Composable
fun CelebrateDialog(color: Color, eyebrow: String, title: String, text: String, button: String = stringResource(R.string.nice), onDismiss: () -> Unit, art: @Composable () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        val enter = remember { Animatable(0f) }
        val hero = remember { Animatable(0f) }
        LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 320f)) }
        LaunchedEffect(Unit) { kotlinx.coroutines.delay(120); hero.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 230f)) }
        val loop = rememberInfiniteTransition(label = "celebrate")
        val spin by loop.animateFloat(0f, 360f, infiniteRepeatable(tween(30_000, easing = LinearEasing)), label = "spin")
        val bob by loop.animateFloat(-1f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
        val glow by loop.animateFloat(0.7f, 1f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
        val twinkle by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "twinkle")
        val shape = U.RLg
        // A pale colour (a lilac medal, a silver one) is deepened where white words lie on it, so they still read.
        val deep = run {
            // Darkened step by step until white on it has a contrast of 3:1 at least.
            var c = color
            while (c.luminance() > 0.3f) c = lerp(c, Color.Black, 0.08f)
            c
        }
        Box(Modifier.fillMaxWidth().graphicsLayer {
            val s = 0.88f + 0.12f * enter.value
            scaleX = s; scaleY = s; alpha = enter.value.coerceIn(0f, 1f)
        }) {
            Column(
                Modifier.fillMaxWidth().clip(shape).background(U.c.bg).border(1.5.dp, color.copy(alpha = 0.45f), shape),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The stage.
                Box(
                    Modifier.fillMaxWidth().height(236.dp)
                        .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.42f), color.copy(alpha = 0.14f), U.c.bg))),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2, size.height * 0.5f)
                        rays(c, size.maxDimension, spin, color)
                        val halo = 104.dp.toPx()
                        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.6f * glow), color.copy(alpha = 0.32f * glow), Color.Transparent), c, halo), halo, c)
                        drawCircle(color.copy(alpha = 0.35f), 92.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
                        drawCircle(color.copy(alpha = 0.18f), 100.dp.toPx(), c, style = Stroke(1.dp.toPx()))
                        twinkles(twinkle, color)
                    }
                    Box(
                        Modifier.size(170.dp).graphicsLayer {
                            val s = hero.value
                            scaleX = s; scaleY = s
                            translationY = bob * 5.dp.toPx() + (1f - s.coerceIn(0f, 1f)) * 30.dp.toPx()
                        },
                        contentAlignment = Alignment.Center,
                    ) { art() }
                    Burst(color, Modifier.matchParentSize())
                }
                Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        eyebrow.uppercase(), style = UType.Eyebrow.copy(color = lerp(deep, U.c.ink, 0.2f), textAlign = TextAlign.Center),
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f))
                            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(title, style = UType.Display.copy(fontSize = 31.sp, lineHeight = 35.sp, textAlign = TextAlign.Center))
                    Ornament(color, Modifier.padding(vertical = 12.dp))
                    Text(text, style = UType.Sub.copy(textAlign = TextAlign.Center))
                    Spacer(Modifier.height(22.dp))
                    PrimaryButton(button, onDismiss, Modifier.fillMaxWidth(), color = deep)
                }
            }
        }
    }
}

/** A thin line, a diamond and a line, in the moment's colour, under the title. */
@Composable
private fun Ornament(color: Color, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Box(Modifier.width(44.dp).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, color.copy(alpha = 0.7f)))))
        Canvas(Modifier.padding(horizontal = 8.dp).size(10.dp)) { star(Offset(size.width / 2, size.height / 2), size.width / 2, color) }
        Box(Modifier.width(44.dp).height(1.dp).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), Color.Transparent))))
    }
}

/** Rays of light round [c], turned by [angle] degrees, fading away from the middle. */
private fun DrawScope.rays(c: Offset, reach: Float, angle: Float, color: Color) {
    val n = 16
    val brush = Brush.radialGradient(listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.08f), Color.Transparent), c, reach * 0.62f)
    rotate(angle, c) {
        val path = Path()
        for (i in 0 until n) {
            val a0 = (i * 2 * PI / n).toFloat()
            val a1 = a0 + (PI / n * 0.6).toFloat()
            path.moveTo(c.x, c.y)
            path.lineTo(c.x + reach * cos(a0), c.y + reach * sin(a0))
            path.lineTo(c.x + reach * cos(a1), c.y + reach * sin(a1))
            path.close()
        }
        drawPath(path, brush)
    }
}

/** Seven stars round the stage, each lighting up and going out in its own turn ([t] runs 0 to 1). */
private fun DrawScope.twinkles(t: Float, color: Color) {
    val spots = listOf(0.12f to 0.22f, 0.86f to 0.18f, 0.2f to 0.78f, 0.82f to 0.72f, 0.07f to 0.5f, 0.93f to 0.46f, 0.66f to 0.1f)
    spots.forEachIndexed { i, (x, y) ->
        val phase = (t + i / spots.size.toFloat()) % 1f
        val a = sin(phase * PI).toFloat()
        val r = (4f + 5f * a + (i % 3) * 1.5f) * density
        star(Offset(x * size.width, y * size.height), r, lerp(Color.White, color, 0.35f).copy(alpha = 0.25f + 0.75f * a))
    }
}

/** A four-pointed star of radius [r]. */
private fun DrawScope.star(c: Offset, r: Float, color: Color) {
    val inner = r * 0.3f
    val path = Path()
    for (i in 0 until 8) {
        val a = (i * PI / 4 - PI / 2).toFloat()
        val d = if (i % 2 == 0) r else inner
        val p = Offset(c.x + d * cos(a), c.y + d * sin(a))
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color)
}

private class Piece(val angle: Float, val speed: Float, val spin: Float, val r: Float, val star: Boolean, val tint: Float)

/** Sparks thrown out from the middle once, as the window opens, and falling away: the moment's colour, white and gold. */
@Composable
private fun Burst(color: Color, modifier: Modifier) {
    val pieces = remember {
        val rnd = Random(System.nanoTime())
        List(46) {
            Piece(rnd.nextFloat() * 2 * PI.toFloat(), 0.35f + rnd.nextFloat() * 0.65f, rnd.nextFloat() * 6f - 3f, 2.5f + rnd.nextFloat() * 4.5f, rnd.nextFloat() < 0.45f, rnd.nextFloat())
        }
    }
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(140)
        val start = withFrameMillis { it }
        while (elapsed < 2200) elapsed = withFrameMillis { it } - start
    }
    if (elapsed >= 2200 || elapsed == 0L) return
    Canvas(modifier) {
        val t = elapsed / 1000f
        val c = Offset(size.width / 2, size.height / 2)
        val reach = size.minDimension * 0.75f
        pieces.forEach { p ->
            // Fast at first, slowing, then a little fall.
            val out = reach * p.speed * (1f - 1f / (1f + 3.2f * t))
            val pos = Offset(c.x + out * cos(p.angle), c.y + out * sin(p.angle) + 60f * density * t * t)
            val life = (t / 2.2f).coerceIn(0f, 1f)
            val tint = when {
                p.tint < 0.55f -> color
                p.tint < 0.8f -> Color.White
                else -> Color(0xFFF4C85A)
            }.copy(alpha = (1f - life) * (1f - life))
            val r = p.r * density * (1f - 0.4f * life)
            if (p.star) rotate(p.spin * t * 57f, pos) { star(pos, r * 1.6f, tint) } else drawCircle(tint, r, pos)
        }
    }
}
