package app.familiar

import app.familiar.domain.Form
import app.familiar.domain.Species
import app.familiar.domain.Stage
import app.familiar.ui.pix.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DrawnEyesTest {
    @Test fun sageSpectaclesStayVisibleOverClosedEyes() {
        // Sample real points along the top, side and bridge of the frames.
        fun check(sp: Species, stage: Stage, vararg rim: Pair<Int, Int>) {
            val look = Look(sp, stage, form = Form.SAGE)
            val sprite = requireNotNull(Drawn.of(sp, stage, look.form))
            fun frame(state: EyeState) = Px(Sprites.SIZE, Sprites.SIZE).also {
                Drawn.paint(it, sprite, Sprites.Ctx(look, 0, 0f, state))
            }
            val open = frame(EyeState.OPEN)
            for (state in listOf(EyeState.BLINK, EyeState.CLOSED, EyeState.HAPPY, EyeState.SQUINT)) {
                val closed = frame(state)
                for ((x, y) in rim) {
                    val i = y * open.fw + x
                    assertEquals("$sp $stage $state ($x, $y)", open.fine[i], closed.fine[i])
                }
                val pair = sprite.pairs.single()
                for (x in listOf(pair.left, pair.right)) {
                    val i = pair.leftY * open.fw + x
                    assertNotEquals("$sp $stage $state at $x", open.fine[i], closed.fine[i])
                }
            }
        }
        check(Species.RACCOON, Stage.ADULT, 60 to 85, 54 to 91, 67 to 91)
        check(Species.RACCOON, Stage.ANCIENT, 48 to 68, 62 to 68, 51 to 74)
        check(Species.BAYUN, Stage.ANCIENT, 50 to 51, 43 to 58, 57 to 58)
    }

    @Test fun everyDrawingHasLidsForEachEye() {
        for (species in Species.entries) for (stage in Stage.entries.drop(1)) {
            for (form in Form.entries) {
                if (stage < Stage.ADULT && form != Form.NONE) continue
                val name = "$species $stage $form"
                val sprite = requireNotNull(Drawn.of(species, stage, form)) { name }
                assertEquals(name, form != Form.NONE, sprite.formed)
                assertEquals(name, if (species == Species.LOVEBIRDS) 2 else 1, sprite.pairs.size)
                val fine = requireNotNull(sprite.fine) { name }
                for (p in sprite.pairs) {
                    val size = Sprites.SIZE * DETAIL
                    assertTrue(name, p.rx > 0 && p.ry > 0 && p.left + p.rx < p.right - p.rx)
                    assertTrue(name, p.left >= p.rx && p.right + p.rx < size)
                    assertTrue(name, listOf(p.leftY, p.rightY).all { it in p.ry until size - p.ry })
                    assertTrue(name, fine[p.leftY * size + p.left].al() > 0)
                    assertTrue(name, fine[p.rightY * size + p.right].al() > 0)
                }
            }
        }
    }

    /** #152: measured on the open artwork, independently of the lid data. */
    @Test fun closingEyesLeavesTheNoseCheeksAndHoodIntact() {
        fun check(look: Look, left: Int, right: Int, middle: Int) {
            val sprite = requireNotNull(Drawn.of(look.species, look.stage, look.form))
            for (beat in 0..1) {
                fun frame(state: EyeState) = Px(Sprites.SIZE, Sprites.SIZE).also {
                    Drawn.paint(it, sprite, Sprites.Ctx(look.copy(chew = true), beat, 0f, state))
                }
                val open = frame(EyeState.OPEN)
                val cy = middle + beat * DETAIL
                for (state in listOf(EyeState.BLINK, EyeState.CLOSED, EyeState.HAPPY, EyeState.SQUINT)) {
                    val closed = frame(state)
                    for (i in open.fine.indices) {
                        if (open.fine[i] == closed.fine[i]) continue
                        val x = i % open.fw
                        val y = i / open.fw
                        if (y !in cy - 6..cy + 6 || (x !in left - 6..left + 6 && x !in right - 6..right + 6)) {
                            fail("${look.species} $state changed ($x, $y) outside the eyes")
                        }
                    }
                    // The middle of a happy lid curves up, a sleeping one curves down.
                    val strokeY = when (state) {
                        EyeState.HAPPY -> cy - 1
                        EyeState.CLOSED -> cy + 1
                        else -> cy
                    }
                    val row = strokeY * open.fw
                    val label = "${look.species} $state beat $beat"
                    assertNotEquals(label, open.fine[row + left], closed.fine[row + left])
                    assertNotEquals(label, open.fine[row + right], closed.fine[row + right])
                    assertEquals(label, closed.fine[row + left], closed.fine[row + right])
                }
            }
        }
        check(Look(Species.HYDRA, Stage.BABY), 70, 89, 110)
        check(Look(Species.FERRET, Stage.ADULT, form = Form.SHADOW), 67, 90, 79)
        check(Look(Species.RACCOON, Stage.YOUNG), 61, 83, 96)
    }
}
