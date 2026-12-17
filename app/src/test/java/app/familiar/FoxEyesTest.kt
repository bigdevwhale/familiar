package app.familiar

import app.familiar.domain.*
import app.familiar.ui.pix.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FoxEyesTest {
    @Test fun blinkingLeavesTheMuzzleIntactAcrossAllForms() {
        val faces = javaClass.getResourceAsStream("/familiars/faces.txt")!!.bufferedReader().useLines {
            it.filter { line -> line.startsWith("kitsune_") }.toList()
        }
        assertEquals(14, faces.size)
        for (line in faces) {
            val name = line.substringBefore(' ')
            val eyes = line.split(' ').drop(1).map { it.toInt() }.chunked(4).map { it.toIntArray() }
            val mask = Drawn.foxMask(eyes)
            val stage = Stage.valueOf(name.split('_')[1].uppercase())
            val form = name.split('_').getOrNull(2)?.let { Form.valueOf(it.uppercase()) } ?: Form.NONE
            val look = Look(Species.KITSUNE, stage, form = form)
            val sprite = requireNotNull(Drawn.of(Species.KITSUNE, stage, form)) { name }
            assertTrue(sprite.c.any { it != 0 })
            fun frame(state: EyeState) = Px(80, 80).also {
                Drawn.paint(it, sprite, Sprites.Ctx(look, 0, 0f, state))
            }
            val open = frame(EyeState.OPEN)
            for (state in listOf(EyeState.BLINK, EyeState.CLOSED, EyeState.HAPPY, EyeState.SQUINT)) {
                val p = frame(state)
                for (eye in eyes) {
                    val (x0, y0, x1, y1) = eye.toList()
                    assertTrue("$name $state", (y0 until y1).any { y ->
                        (x0 until x1).any { x -> p[x, y] != open[x, y] }
                    })
                }
                for (k in p.c.indices) if (!mask[k]) p.under(k) { a ->
                    if (open.fine[a] != p.fine[a]) fail("$name $state changed pixel $k outside eyes")
                }
            }
        }
    }
}
