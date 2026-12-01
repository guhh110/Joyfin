package dev.joyfin

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.request.ImageRequest
import dev.joyfin.ui.features.home.tv.*
import dev.joyfin.ui.theme.BoundlessTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeBackdropFogTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun fineDetailIsSoftenedOnlyBehindContentAndFooter() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val processor = TvHomeBackdropProcessor()
        var collection by mutableStateOf(false)
        try {
            scenario.onActivity { activity ->
                val bitmap = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
                val pixels = IntArray(960 * 540) { if ((it % 960 / 12) % 2 == 0) -1 else 0xFF333333.toInt() }
                bitmap.setPixels(pixels, 0, 960, 0, 0, 960, 540)
                val request = ImageRequest.Builder(activity).data("fixture").memoryCacheKey("pattern").build()
                val frame = runBlocking { processor.process(request, BitmapDrawable(activity.resources, bitmap), 1920, 1080) }
                assertTrue(frame.fog!!.bitmap.width <= 480)
                val cached = runBlocking { processor.process(request, BitmapDrawable(activity.resources, bitmap), 1920, 1080) }
                assertSame("The processed derivative is reused", frame.fog, cached.fog)
                val other = runBlocking { processor.process(request.newBuilder().memoryCacheKey("other-account").build(),
                    BitmapDrawable(activity.resources, bitmap), 1920, 1080) }
                assertNotSame("Different source identities never share a derivative", frame.fog, other.fog)
                activity.setContent {
                    BoundlessTheme {
                        Box(Modifier.fillMaxSize()) {
                            Image(frame.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
                            TvHomeBackdropVeil(frame.fog, collection)
                        }
                    }
                }
            }
            val featured = compose.onRoot().captureToImage().toPixelMap()
            assertTrue("Left content detail is softened", contrast(featured, .10f, .27f, .42f) < .12f)
            assertTrue("Right subject keeps sharp detail", contrast(featured, .70f, .90f, .42f) > .70f)
            assertTrue("Toolbar gets glass without a black band", contrast(featured, .10f, .27f, .08f) < .12f)
            assertTrue("Left content does not become black", sample(featured, .15f, .42f) > .20f)
            // Feathering must not create a visible rectangular seam.
            assertTrue("A smooth horizontal transition", sample(featured, .48f, .42f) > .05f)
            compose.runOnIdle { collection = true }
            val column = compose.onRoot().captureToImage().toPixelMap()
            assertTrue("Column header is softened", contrast(column, .10f, .27f, .24f) < .12f)
            assertTrue("Column image area remains sharp", contrast(column, .10f, .27f, .50f) > .70f)
            assertTrue("Footer detail is softened", contrast(column, .10f, .27f, .96f) < .12f)
        } finally { processor.close(); scenario.close() }
    }

    @Test fun brightDarkAndColoredImagesKeepTheirOriginalRgb() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val processor = TvHomeBackdropProcessor()
        try {
            scenario.onActivity { activity ->
                fun process(color: Int, key: String): TvHomeProcessedBackdrop {
                    val image = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
                    return runBlocking { processor.process(ImageRequest.Builder(activity).data(key).memoryCacheKey(key).build(),
                        BitmapDrawable(activity.resources, image), 1920, 1080) }
                }
                listOf(-1, 0xFF222222.toInt(), 0xFFCC6633.toInt(), 0xFF3366CC.toInt()).forEach { color ->
                    val frame = process(color, "color-$color")
                    val pixel = frame.fog!!.bitmap.toPixelMap()[72, 113]
                    assertEquals((color ushr 16 and 255) / 255f, pixel.red, .015f)
                    assertEquals((color ushr 8 and 255) / 255f, pixel.green, .015f)
                    assertEquals((color and 255) / 255f, pixel.blue, .015f)
                }
                val bright = process(-1, "bright")
                activity.setContent {
                    BoundlessTheme {
                        Box(Modifier.fillMaxSize()) {
                            Image(bright.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            TvHomeBackdropVeil(bright.fog)
                        }
                    }
                }
            }
            val screen = compose.onRoot().captureToImage().toPixelMap()
            assertTrue("White stays white behind the text", sample(screen, .15f, .42f) > .98f)
            assertTrue("Subject is still white", sample(screen, .85f, .42f) > .95f)
            assertTrue("Footer stays white without any darkening", sample(screen, .85f, .99f) > .98f)
        } finally { processor.close(); scenario.close() }
    }

    private fun sample(pixels: PixelMap, x: Float, y: Float) =
        pixels[(pixels.width * x).toInt(), (pixels.height * y).toInt()].red

    private fun contrast(pixels: PixelMap, start: Float, end: Float, y: Float): Float {
        val row = (pixels.height * y).toInt()
        val values = ((pixels.width * start).toInt()..(pixels.width * end).toInt()).map { pixels[it, row].red }
        return values.max() - values.min()
    }
}
