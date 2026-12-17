package app.familiar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import app.familiar.ui.share.Cards
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ShelfCardTest {
    @Test fun keepsBothEndsOfTheShelfAndAReadableLink() {
        for (format in Cards.Format.entries) for (style in Cards.Style.entries) {
            val h = if (style == Cards.Style.NIGHT) 200 else 1600
            val shelf = Bitmap.createBitmap(400, h, Bitmap.Config.ARGB_8888)
            Canvas(shelf).apply {
                drawRect(0f, 0f, 40f, 40f, Paint().apply { color = Color.GREEN })
                drawRect(360f, h - 40f, 400f, h.toFloat(), Paint().apply { color = Color.RED })
            }
            val card = Cards.drawShelf(RuntimeEnvironment.getApplication(), shelf, 12, format, style)
            assertEquals(format.w, card.width)
            assertEquals(format.h, card.height)
            val pixels = IntArray(card.width * card.height)
            card.getPixels(pixels, 0, card.width, 0, 0, card.width, card.height)
            assertTrue(Color.GREEN in pixels)
            assertTrue(Color.RED in pixels)
            val source = RGBLuminanceSource(card.width, card.height, pixels)
            val code = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), mapOf(DecodeHintType.TRY_HARDER to true))
            assertEquals(Cards.PLAY, code.text)
        }
    }
}
