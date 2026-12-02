package dev.joyfin

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.joyfin.ui.features.home.tv.TvHomeBackdropProcessor
import dev.joyfin.ui.theme.BoundlessTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Regression for removing every frosted overlay, including the old header/footer bands. */
@RunWith(AndroidJUnit4::class)
class HomeBackdropFogTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun originalFineDetailStaysSharpAcrossTheWholeBackground() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                val bitmap = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
                val pixels = IntArray(960 * 540) { if ((it % 960 / 12) % 2 == 0) -1 else 0xFF333333.toInt() }
                bitmap.setPixels(pixels, 0, 960, 0, 0, 960, 540)
                val frame = runBlocking { TvHomeBackdropProcessor().process(BitmapDrawable(activity.resources, bitmap)) }
                val original = frame.image.toPixelMap()
                for (y in listOf(8, 120, 260, 530)) for (x in listOf(6, 18, 486, 498, 942)) {
                    assertEquals((pixels[y * 960 + x] and 255) / 255f, original[x, y].red, .001f)
                }
                activity.setContent {
                    BoundlessTheme {
                        Image(frame.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                            alignment = Alignment.CenterEnd)
                    }
                }
            }
            val screen = compose.onRoot().captureToImage().toPixelMap()
            for (y in listOf(.08f, .24f, .42f, .72f, .96f)) {
                val values = ((screen.width * .1f).toInt()..(screen.width * .9f).toInt()).map {
                    screen[it, (screen.height * y).toInt()].red
                }
                assertTrue("No frosted band at y=$y", values.max() - values.min() > .70f)
            }
        } finally { scenario.close() }
    }

    @Test fun brightDarkAndColoredImagesKeepTheirOriginalRgb() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                for (color in listOf(-1, 0xFF222222.toInt(), 0xFFCC6633.toInt(), 0xFF3366CC.toInt())) {
                    val bitmap = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
                    val frame = runBlocking { TvHomeBackdropProcessor().process(BitmapDrawable(activity.resources, bitmap)) }
                    val pixel = frame.image.toPixelMap()[72, 45]
                    assertEquals((color ushr 16 and 255) / 255f, pixel.red, .001f)
                    assertEquals((color ushr 8 and 255) / 255f, pixel.green, .001f)
                    assertEquals((color and 255) / 255f, pixel.blue, .001f)
                }
            }
        } finally { scenario.close() }
    }
}
