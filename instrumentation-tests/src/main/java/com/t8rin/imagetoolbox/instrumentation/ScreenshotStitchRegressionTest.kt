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

package com.t8rin.imagetoolbox.instrumentation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.image_stitch.data.CvStitchHelper
import com.t8rin.imagetoolbox.feature.image_stitch.domain.CombiningParams
import com.t8rin.imagetoolbox.feature.image_stitch.domain.StitchMode
import com.t8rin.neural_tools.stitch.LightGlue
import com.t8rin.opencv_tools.utils.toMat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import kotlin.random.Random

class ScreenshotStitchRegressionTest {
    @Test
    fun shuffledAndReversedScreenshotsPreserveDocumentPixelsInBothDirections() = runBlocking {
        val random = Random(319)
        val pixels = IntArray(190 * 1120) { random.nextInt() or 0xFF000000.toInt() }
        val document = Bitmap.createBitmap(pixels, 190, 1120, Bitmap.Config.ARGB_8888)
        for (horizontal in listOf(false, true)) {
            val rotation = Matrix().apply { setRotate(90f) }
            val images = List(7) { index ->
                Bitmap.createBitmap(document, 0, index * 120, 190, 400).let { image ->
                    if (horizontal) Bitmap.createBitmap(
                        image,
                        0,
                        0,
                        image.width,
                        image.height,
                        rotation,
                        false
                    )
                        .also { image.recycle() }
                    else image
                }
            }
            val expected = if (horizontal) {
                Bitmap.createBitmap(
                    document,
                    0,
                    0,
                    document.width,
                    document.height,
                    rotation,
                    false
                )
            } else document
            val getter =
                testProxy<ImageGetter<Bitmap>> { _, args -> images[(args[0] as String).toInt()] }
            val helper =
                CvStitchHelper(getter, testProxy<ImageScaler<Bitmap>> { _, args -> args[0] })
            for (order in listOf(
                (0..6).toList(),
                (6 downTo 0).toList(),
                listOf(3, 0, 6, 1, 5, 2, 4)
            )) {
                val result = helper.cvCombine(
                    order.map(Int::toString),
                    CombiningParams(stitchMode = StitchMode.Screenshot(), outputScale = 1f)
                ).first
                assertEquals(expected.width, result.width)
                assertEquals(expected.height, result.height)
                assertTrue("horizontal=$horizontal order=$order", expected.sameAs(result))
                result.recycle()
            }
            images.forEach { assertFalse(it.isRecycled); it.recycle() }
            if (expected !== document) expected.recycle()
        }
        document.recycle()
    }

    @Test
    fun lightGlueStitchesOverlappingPhotosAndScrollingScreenshots() = runBlocking {
        assumeTrue(
            "Install ALIKED and LightGlue before running this test",
            LightGlue.isDownloaded()
        )
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val landscape = context.resources.openRawResource(R.drawable.filter_preview_source_3).use {
            requireNotNull(BitmapFactory.decodeStream(it))
        }
        val width = landscape.width * 3 / 4
        val photos = listOf(0, landscape.width - width).map { left ->
            Bitmap.createBitmap(landscape, left, 0, width, landscape.height)
        }
        val document = Bitmap.createBitmap(
            landscape, 0, 0, landscape.width, landscape.height,
            Matrix().apply { setRotate(90f) }, false
        )
        val header = 48
        val footer = 32
        val screenshots = listOf(0, document.height - width).map { scroll ->
            Bitmap.createBitmap(document.width, width + header + footer, Bitmap.Config.ARGB_8888)
                .apply {
                    val canvas = Canvas(this)
                    canvas.drawBitmap(document, 0f, (header - scroll).toFloat(), null)
                    val paint = Paint().apply { color = Color.DKGRAY }
                    canvas.drawRect(0f, 0f, this.width.toFloat(), header.toFloat(), paint)
                    canvas.drawRect(
                        0f,
                        (height - footer).toFloat(),
                        this.width.toFloat(),
                        height.toFloat(),
                        paint
                    )
                }
        }
        try {
            val modes = listOf(
                StitchMode.Auto(useLightGlue = true),
                StitchMode.Panorama(useLightGlue = true),
                StitchMode.Screenshot(useLightGlue = true)
            )
            for (mode in modes) {
                val scrolling = mode is StitchMode.Screenshot
                val inputs = if (scrolling) screenshots else photos
                val expected = if (scrolling) document else landscape
                val getter =
                    testProxy<ImageGetter<Bitmap>> { _, args -> inputs[(args[0] as String).toInt()] }
                val helper =
                    CvStitchHelper(getter, testProxy<ImageScaler<Bitmap>> { _, args -> args[0] })
                val result = helper.cvCombine(
                    listOf("0", "1"),
                    CombiningParams(stitchMode = mode, outputScale = 1f)
                ).first
                try {
                    val contentTop = if (scrolling) header else 0
                    val expectedHeight = expected.height + if (scrolling) header + footer else 0
                    assertTrue(
                        "$mode width=${result.width}",
                        abs(result.width - expected.width) <= 4
                    )
                    assertTrue(
                        "$mode height=${result.height}",
                        abs(result.height - expectedHeight) <= 4
                    )
                    var error = 0L
                    var samples = 0
                    for (y in 12 until expected.height - 12 step 8) {
                        for (x in 12 until expected.width - 12 step 8) {
                            val first = expected.getPixel(x, y)
                            val second = result.getPixel(x, y + contentTop)
                            error += abs(Color.red(first) - Color.red(second))
                            error += abs(Color.green(first) - Color.green(second))
                            error += abs(Color.blue(first) - Color.blue(second))
                            samples += 3
                        }
                    }
                    assertTrue(
                        "$mode mean pixel error=${error.toDouble() / samples}",
                        error < 20L * samples
                    )
                } finally {
                    result.recycle()
                }
            }
        } finally {
            screenshots.forEach(Bitmap::recycle)
            photos.forEach(Bitmap::recycle)
            document.recycle()
            landscape.recycle()
        }
    }

    @Test
    fun lightGlueRejectsUnrelatedPhotos() = runBlocking {
        assumeTrue(
            "Install ALIKED and LightGlue before running this test",
            LightGlue.isDownloaded()
        )
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        val photos =
            listOf(R.drawable.filter_preview_source, R.drawable.filter_preview_source_3).map { id ->
                resources.openRawResource(id).use { requireNotNull(BitmapFactory.decodeStream(it)) }
            }
        val getter =
            testProxy<ImageGetter<Bitmap>> { _, args -> photos[(args[0] as String).toInt()] }
        val helper = CvStitchHelper(getter, testProxy<ImageScaler<Bitmap>> { _, args -> args[0] })
        val first = photos.first()
        val expected = IntArray(first.width * first.height).also {
            first.getPixels(it, 0, first.width, 0, 0, first.width, first.height)
        }
        try {
            for (mode in listOf(
                StitchMode.Auto(useLightGlue = true),
                StitchMode.Panorama(useLightGlue = true)
            )) {
                val result = helper.cvCombine(
                    listOf("0", "1"),
                    CombiningParams(stitchMode = mode, outputScale = 1f)
                ).first
                try {
                    assertEquals("$mode output width", first.width, result.width)
                    assertEquals("$mode output height", first.height, result.height)
                    val actual = IntArray(expected.size)
                    result.getPixels(actual, 0, result.width, 0, 0, result.width, result.height)
                    assertArrayEquals("$mode merged unrelated photos", expected, actual)
                } finally {
                    result.recycle()
                }
            }
        } finally {
            photos.forEach(Bitmap::recycle)
        }
    }

    @Test
    fun fallbackResizingKeepsInputsAliveAndUsesTheSamePixels() {
        val helper = CvStitchHelper(
            testProxy { _, _ -> error("Unexpected load") },
            testProxy { _, _ -> error("Unexpected scale") }
        )
        for (diff in listOf(false, true)) for (width in listOf(37, 51)) {
            val firstBitmap = pixels(37, 29)
            val secondBitmap = pixels(width, 33)
            val first = firstBitmap.toMat()
            val second = secondBitmap.toMat()
            val expected = Mat()
            Imgproc.resize(second, expected, Size(37.0, 29.0))
            val result =
                requireNotNull(helper.stitchBitmaps(first, second, homo = false, diff = diff))
            assertEquals(0.0, Core.norm(expected, result, Core.NORM_INF), 0.0)
            assertEquals(37, first.cols())
            assertEquals(width, second.cols())
            first.release()
            second.release()
            expected.release()
            result.release()
            firstBitmap.recycle()
            secondBitmap.recycle()
        }
    }
}
