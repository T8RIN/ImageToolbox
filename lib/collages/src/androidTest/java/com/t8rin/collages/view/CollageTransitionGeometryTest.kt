/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.collages.view

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Path
import android.net.Uri
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.collages.config.CollageConstants
import com.t8rin.collages.image.CollageTransitionMasks
import com.t8rin.collages.image.GlassBand
import com.t8rin.collages.image.applyLiquidGlass
import com.t8rin.collages.layout.CollageLayoutStore
import com.t8rin.collages.model.CollageSlotStyle
import com.t8rin.collages.model.CollageTransition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import kotlin.math.abs
import androidx.compose.ui.graphics.Color as ComposeColor

@RunWith(AndroidJUnit4::class)
class CollageTransitionGeometryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val sources = TemporaryFolder(context.cacheDir)

    @Test
    fun catalogDiagonalsZigzagsAndCircularCutoutsHaveNoBackgroundSeams() =
        runBlocking(Dispatchers.Main) {
            for ((count, id) in listOf(
                2 to "collage_2_11", 2 to "collage_2_4",
                3 to "collage_3_3", 3 to "collage_3_1"
            )) {
                val bitmap = renderLayout(count, id)
                try {
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    for (y in 2 until bitmap.height - 2) {
                        for (x in 2 until bitmap.width - 2) {
                            val alpha = Color.alpha(pixels[y * bitmap.width + x])
                            if (alpha < 251) throw AssertionError("$id at ($x, $y) has alpha $alpha")
                        }
                    }
                    val joins = when (id) {
                        "collage_3_1" -> listOf(.5f to .25f, .5f to .75f, .1f to .5f)
                        "collage_3_3" -> listOf(.375f to .375f, .625f to .625f, .5f to .1f)
                        else -> listOf(.5f to if (id == "collage_2_4") .4286f else .5f)
                    }
                    for ((x, y) in joins) {
                        val color =
                            bitmap.getPixel((x * bitmap.width).toInt(), (y * bitmap.height).toInt())
                        assertTrue(
                            "$id missing transition at ($x, $y)",
                            listOf(
                                Color.red(color),
                                Color.green(color),
                                Color.blue(color)
                            ).count { it > 15 } > 1)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }

    @Test
    fun smoothJoinsTheCentralPhotoAcrossTheNarrowCircularGutter() = runBlocking(Dispatchers.Main) {
        val bitmap = renderLayout(2, "foto_2_47")
        try {
            val x = bitmap.width / 2
            assertEquals(255, Color.alpha(bitmap.getPixel(x, bitmap.height / 10)))
            val seam = bitmap.getPixel(x, (bitmap.height * .213f).toInt())
            assertEquals(255, Color.alpha(seam))
            assertTrue(Color.red(seam) > 15 && Color.blue(seam) > 15)
            assertEquals(Color.BLUE, bitmap.getPixel(x, bitmap.height / 2))
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun allFourCurvedSlotsMeetAcrossTheirCatalogGutters() = runBlocking(Dispatchers.Main) {
        val id = "layout_4_016"
        val plain = renderLayout(4, id, CollageTransition.None)
        try {
            for (effect in listOf(CollageTransition.Smooth, CollageTransition.Bamboo)) {
                val joined = renderLayout(4, id, effect)
                try {
                    var gapPixels = 0
                    for (y in 5 until plain.height - 5) {
                        for (x in 5 until plain.width - 5) {
                            if (Color.alpha(plain.getPixel(x, y)) > 8) continue
                            gapPixels++
                            val alpha = Color.alpha(joined.getPixel(x, y))
                            if (alpha < 250) throw AssertionError("$effect at ($x, $y) has alpha $alpha")
                        }
                    }
                    assertTrue(gapPixels > 2000)
                    if (effect == CollageTransition.Smooth) {
                        val upper =
                            joined.getPixel((joined.width * .583f).toInt(), joined.height / 6)
                        assertTrue(Color.red(upper) > 20 && Color.blue(upper) > 20)
                        // The curve should be recognizable even with the transition enabled.
                        val y = joined.height / 6
                        assertEquals(Color.RED, joined.getPixel((joined.width * .535f).toInt(), y))
                        assertEquals(Color.BLUE, joined.getPixel((joined.width * .635f).toInt(), y))
                    }
                } finally {
                    joined.recycle()
                }
            }
        } finally {
            plain.recycle()
        }
    }

    @Test
    fun slotTransitionOnlyClosesGuttersTouchingItsPhoto() = runBlocking(Dispatchers.Main) {
        val image = renderLayout(
            4, "layout_4_016", CollageTransition.None,
            styles = listOf(CollageSlotStyle(transition = CollageTransition.Smooth))
        )
        try {
            val upper = image.getPixel((image.width * .583f).toInt(), image.height / 6)
            assertEquals(255, Color.alpha(upper))
            assertTrue(Color.red(upper) > 20 && Color.blue(upper) > 20)
            val y = (image.height * .74f).toInt()
            assertTrue((image.width / 2 until image.width * 3 / 5).any { x ->
                Color.alpha(image.getPixel(x, y)) == 0
            })
        } finally {
            image.recycle()
        }
    }

    @Test
    fun tinyOverlayKeepsTheTransitionBetweenTheTwoLargePhotosWide() {
        val width = 300
        val height = 180
        val slots = listOf(
            Path().apply { addRect(0f, 0f, 150f, 180f, Path.Direction.CW) },
            Path().apply { addRect(150f, 0f, 300f, 180f, Path.Direction.CW) },
            Path().apply { addCircle(260f, 90f, 4f, Path.Direction.CW) }
        )
        val masks = CollageTransitionMasks(width, height, slots, 80f, CollageTransition.Smooth)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val source = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            for ((index, color) in listOf(Color.RED, Color.BLUE, Color.GREEN).withIndex()) {
                source.eraseColor(color)
                masks.masks[index]!!.draw(canvas, source, Matrix(), false)
            }
            masks.finish(output)
            assertTrue(Color.blue(output.getPixel(132, 90)) > 20)
            assertTrue(Color.red(output.getPixel(168, 90)) > 20)
            assertEquals(Color.GREEN, output.getPixel(260, 90))
        } finally {
            source.recycle()
            output.recycle()
            masks.release()
        }
    }

    @Test
    fun isolatedTicketsKeepTheSamePhotoCropWithFilmstripEnabled() = runBlocking(Dispatchers.Main) {
        val plain = renderLayout(2, "decorative_ticket_2", CollageTransition.None, textured = true)
        val film =
            renderLayout(2, "decorative_ticket_2", CollageTransition.Filmstrip, textured = true)
        try {
            for (y in 4 until plain.height - 4 step 3) {
                for (x in 4 until plain.width - 4 step 3) {
                    val before = plain.getPixel(x, y)
                    val after = film.getPixel(x, y)
                    if (Color.alpha(before) != 255 || Color.alpha(after) != 255) continue
                    assertTrue(
                        "Ticket crop moved at ($x, $y)",
                        abs(Color.red(before) - Color.red(after)) <= 2 &&
                                abs(Color.green(before) - Color.green(after)) <= 2
                    )
                }
            }
        } finally {
            film.recycle()
            plain.recycle()
        }
    }

    @Test
    fun oneMaskTexelBetweenParallelSlotsClosesWithFullBlendWidth() {
        val width = 2048
        val height = 320
        val slots = listOf(
            Path().apply { addRect(0f, 0f, 1024f, 320f, Path.Direction.CW) },
            Path().apply { addRect(1028f, 0f, 2048f, 320f, Path.Direction.CW) }
        )
        val masks = CollageTransitionMasks(width, height, slots, 60f, CollageTransition.Smooth)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val source = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            for ((index, color) in listOf(Color.RED, Color.BLUE).withIndex()) {
                source.eraseColor(color)
                masks.masks[index]!!.draw(canvas, source, Matrix(), false)
            }
            masks.finish(output)
            for (x in 1011..1041) for (y in 1 until height - 1) {
                val color = output.getPixel(x, y)
                assertTrue("Hairline at ($x,$y): $color", Color.alpha(color) >= 254)
                assertTrue("Blend narrowed at ($x,$y): $color", Color.red(color) in 4..251)
            }
        } finally {
            source.recycle()
            output.recycle()
            masks.release()
        }
    }

    @Test
    fun fractionalCatalogCoordinatesDoNotOpenWhenExportedAtFourThousandPixels() {
        val width = 4000
        val height = 300
        fun half(right: Boolean) = Path().apply {
            val edge = if (right) width.toFloat() else 0f
            val offset = if (right) 1.5f else 0f
            moveTo(edge, 0f)
            lineTo(2100f + offset, 0f)
            lineTo(1900f + offset, height.toFloat())
            lineTo(edge, height.toFloat())
            close()
        }

        val slots = listOf(half(false), half(true))
        val masks = CollageTransitionMasks(width, height, slots, 60f, CollageTransition.Smooth)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val source = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            for ((index, color) in listOf(Color.RED, Color.BLUE).withIndex()) {
                source.eraseColor(color)
                masks.masks[index]!!.draw(canvas, source, Matrix(), false)
            }
            masks.finish(output)
            for (y in 4 until height - 4) {
                val x = (2100.75f - 200f * y / height).toInt()
                val color = output.getPixel(x, y)
                assertTrue("Missing coverage at ($x, $y)", Color.alpha(color) >= 251)
                assertTrue("Missing blend at ($x, $y)", Color.red(color) in 75..180)
            }
        } finally {
            source.recycle()
            output.recycle()
            masks.release()
        }
    }

    @Test
    fun liquidGlassBendsDetailsAcrossHorizontalAndVerticalSeams() {
        val side = 256
        val stripe = 24
        for (vertical in listOf(true, false)) {
            val pixels = IntArray(side * side) { i ->
                val along = if (vertical) i / side else i % side
                if (along / stripe % 2 == 0) Color.RED else Color.BLUE
            }
            val image = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            try {
                image.setPixels(pixels, 0, side, 0, 0, side, side)
                val seam = Path().apply {
                    if (vertical) {
                        moveTo(128f, 0f)
                        lineTo(128f, 256f)
                    } else {
                        moveTo(0f, 128f)
                        lineTo(256f, 128f)
                    }
                }
                applyLiquidGlass(image, listOf(GlassBand(seam, 96f)))
                image.getPixels(pixels, 0, side, 0, 0, side, side)
                // Look inside each stripe so a highlight or an antialiased edge cannot count as a bend.
                var displaced = 0
                for (along in stripe until side - stripe) {
                    if (along % stripe !in 4 until stripe - 4) continue
                    val wasRed = along / stripe % 2 == 0
                    for (across in 96 until 160) {
                        val color =
                            pixels[if (vertical) along * side + across else across * side + along]
                        val blue = Color.blue(color) - Color.red(color)
                        if (wasRed && blue > 80 || !wasRed && blue < -80) displaced++
                    }
                }
                assertTrue("Glass did not bend the stripes (vertical=$vertical)", displaced > 100)
            } finally {
                image.recycle()
            }
        }
    }

    @Test
    fun glassRefractsTheJunctionOnceAndKeepsTheOtherFaceIntact() {
        val width = 1340
        val height = 144
        val split = 721
        val original = IntArray(width * height) { i ->
            val x = i % width
            val y = i / width
            Color.rgb((3 * x + y) and 255, (x + 5 * y) and 255, (x + y) and 255)
        }
        val clip =
            Path().apply { addRect(0f, 0f, split.toFloat(), height.toFloat(), Path.Direction.CW) }
        val arc = Path().apply {
            moveTo(split - 32f, 0f)
            quadTo(split + 28f, 75f, split - 16f, height.toFloat())
        }
        val cross = Path().apply {
            moveTo(0f, 42f)
            lineTo(width.toFloat(), 108f)
        }
        val bands = listOf(GlassBand(arc, 72f, clip), GlassBand(cross, 31f, clip))
        val forward = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val reverse = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            forward.setPixels(original, 0, width, 0, 0, width, height)
            reverse.setPixels(original, 0, width, 0, 0, width, height)
            applyLiquidGlass(forward, bands)
            applyLiquidGlass(reverse, bands.reversed())
            assertTrue("Glass depends on the drawing order of its edges", forward.sameAs(reverse))
            val actual = IntArray(original.size)
            forward.getPixels(actual, 0, width, 0, 0, width, height)
            assertTrue((57..85).any { y ->
                (split - 20 until split).any { x ->
                    actual[y * width + x] != original[y * width + x]
                }
            })
            for (y in 0 until height) {
                for (x in split until width) {
                    val i = y * width + x
                    if (actual[i] != original[i]) throw AssertionError("Glass escaped the slot at ($x, $y)")
                }
            }
        } finally {
            forward.recycle()
            reverse.recycle()
        }
    }

    private suspend fun renderLayout(
        count: Int,
        id: String,
        effect: CollageTransition = CollageTransition.Smooth,
        textured: Boolean = false,
        styles: List<CollageSlotStyle> = emptyList()
    ): Bitmap {
        if (CollageConstants.context == null) {
            CollageConstants.context = context.applicationContext as Application
        }
        CollageLayoutStore.load(count)
        val items = checkNotNull(CollageLayoutStore.getLayout(id)?.layout).photoItemList
        val side = 389
        for ((index, item) in items.withIndex()) {
            val source = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            val color = listOf(Color.RED, Color.BLUE, Color.GREEN, Color.YELLOW)[index]
            if (textured) {
                val pixels = IntArray(side * side) {
                    if ((it % side / 5 + it / side / 7) % 2 == 0) color else Color.WHITE
                }
                source.setPixels(pixels, 0, side, 0, 0, side, side)
            } else source.eraseColor(color)
            val file = sources.newFile("${id}_${effect}_$index.png")
            file.outputStream().use { source.compress(Bitmap.CompressFormat.PNG, 100, it) }
            item.imagePath = Uri.fromFile(file)
            source.recycle()
        }
        val layout = FramePhotoLayout(context, items, 16f)
        try {
            layout.setBackgroundColor(ComposeColor.Transparent)
            layout.slotStyles = styles
            layout.setTransition(effect, 60f)
            layout.build(side, side)
            val size = View.MeasureSpec.makeMeasureSpec(side, View.MeasureSpec.EXACTLY)
            layout.measure(size, size)
            layout.layout(0, 0, side, side)
            withTimeout(10_000) {
                while (!layout.imagesReady) delay(20)
            }
            return layout.createImage(1f)
        } finally {
            layout.release()
        }
    }
}
