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

@file:Suppress("INVISIBLE_REFERENCE")

package com.t8rin.imagetoolbox.instrumentation

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Gainmap
import android.graphics.ImageDecoder
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.cropper.crop.CropAgent
import com.t8rin.cropper.model.OvalCropShape
import com.t8rin.cropper.model.RectCropShape
import com.t8rin.opencv_tools.free_corners_crop.FreeCrop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

@SdkSuppress(minSdkVersion = 36)
class CropColorInfoTest {
    @Test
    fun rectangleAndOvalKeepColorSpaceAndCroppedGainmap() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val colorSpace = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        val source = createBitmap(320, 240, colorSpace = colorSpace, hasAlpha = false).apply {
            eraseColor(Color.pack(.72f, .31f, .22f, 1f, colorSpace))
        }
        val gainmap = createBitmap(80, 60).apply { eraseColor(Color.GRAY) }
        source.gainmap = Gainmap(gainmap)
        val input = File.createTempFile("crop-color-info", ".png", context.cacheDir)
        val rect = Rect(24f, 32f, 184f, 152f)
        try {
            input.outputStream()
                .use { assertTrue(source.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            for (shape in listOf(RectCropShape(0, "Rectangle"), OvalCropShape(1, "Oval"))) {
                val uri = checkNotNull(
                    CropAgent().cropToCache(
                        context = context,
                        imageUri = input.toUri(),
                        fallbackImageBitmap = source.asImageBitmap(),
                        fallbackCropRect = rect,
                        sourceCropRect = rect,
                        cropOutline = shape,
                        layoutDirection = LayoutDirection.Ltr,
                        density = Density(1f)
                    )
                )
                val output = File(checkNotNull(uri.path))
                val decoded = try {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(output)) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } finally {
                    output.delete()
                }
                try {
                    assertEquals(160, decoded.width)
                    assertEquals(120, decoded.height)
                    assertEquals(colorSpace, decoded.colorSpace)
                    val contents = checkNotNull(decoded.gainmap).gainmapContents
                    assertEquals(40, contents.width)
                    assertEquals(30, contents.height)
                    if (shape is OvalCropShape) assertEquals(0, Color.alpha(decoded.getPixel(0, 0)))
                } finally {
                    decoded.gainmap?.gainmapContents?.recycle()
                    decoded.recycle()
                }
            }
        } finally {
            input.delete()
            source.recycle()
            gainmap.recycle()
        }
    }

    @Test
    fun freeCornersKeepColorSpaceAndWarpTheGainmap() = runBlocking {
        val colorSpace = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        val source = createBitmap(320, 240, colorSpace = colorSpace, hasAlpha = false)
        val gainmap = createBitmap(80, 60, hasAlpha = false)
        source.gainmap = Gainmap(gainmap).apply { setRatioMax(3f, 4f, 5f) }
        try {
            for (x in 0 until gainmap.width) {
                val value = x * 3
                for (y in 0 until gainmap.height) {
                    gainmap.setPixel(x, y, Color.rgb(value, value, value))
                }
            }
            val cropped = FreeCrop.crop(
                bitmap = source,
                points = listOf(
                    Offset(24f, 28f),
                    Offset(180f, 42f),
                    Offset(160.65f, 132f),
                    Offset(31f, 140f)
                )
            )
            try {
                assertEquals(129, cropped.width)
                assertEquals(92, cropped.height)
                assertEquals(colorSpace, cropped.colorSpace)
                val result = checkNotNull(cropped.gainmap)
                val contents = result.gainmapContents
                assertEquals(listOf(3f, 4f, 5f), result.ratioMax.toList())
                assertEquals(32, contents.width)
                assertEquals(23, contents.height)
                assertTrue(Color.red(contents.getPixel(8, 11)) in 36..59)
                assertTrue(Color.red(contents.getPixel(24, 11)) in 84..115)
            } finally {
                cropped.gainmap?.gainmapContents?.recycle()
                cropped.recycle()
            }
        } finally {
            source.recycle()
            gainmap.recycle()
        }
    }
}
