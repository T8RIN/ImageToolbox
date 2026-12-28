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

package com.watermark.androidwm

import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WatermarkTest {

    @Test
    fun imagePositionRotationAndTiling() {
        val source = createBitmap(80, 40).apply { eraseColor(Color.BLACK) }
        val builder = WatermarkBuilder(
            image = source,
            resizeBackgroundImg = false,
            watermark = Watermark.Image(
                image = createBitmap(16, 8).apply { eraseColor(Color.RED) },
                size = 0.25f
            )
        )
        val placed = builder.draw(
            positionX = 0.5f,
            positionY = 0.25f,
            rotation = 90,
            isTileMode = false,
            paint = Paint()
        )
        assertEquals(Color.RED, placed[40, 10])
        assertEquals(Color.RED, placed[49, 29])
        assertEquals(Color.BLACK, placed[50, 29])
        assertEquals(Color.BLACK, placed[49, 30])

        val tiled = builder.draw(
            positionX = 0.5f,
            positionY = 0.25f,
            rotation = 0,
            isTileMode = true,
            paint = Paint()
        )
        assertEquals(Color.RED, tiled[0, 0])
        assertEquals(Color.RED, tiled[79, 39])
        assertEquals(Color.BLACK, source[40, 10])
    }

    @Test
    fun textPreviewAndStampScaleWithBackground() {
        val source = createBitmap(200, 100)
        val mark = text("ImageToolbox")
        assertEquals(50, mark.asBitmap(source).width)
        val preview = WatermarkBuilder(
            image = source,
            resizeBackgroundImg = true,
            watermark = mark
        ).draw(
            positionX = 0f,
            positionY = 0f,
            rotation = 0,
            isTileMode = false,
            paint = Paint()
        )
        assertEquals(1024, preview.width)
        assertEquals(512, preview.height)
        assertEquals(Color.WHITE, preview[0, 0])
        assertEquals(Color.TRANSPARENT, preview[256, 0])
    }

    @Test
    fun hiddenTextRoundTripsThroughBothMethods() = runBlocking {
        val source = createBitmap(160, 128).apply { eraseColor(Color.GRAY) }
        val message = "Тест 1234"
        for (isLSB in listOf(true, false)) {
            val result = WatermarkBuilder(
                image = source,
                resizeBackgroundImg = false,
                watermark = text(message)
            ).embed(isLSB)
            assertEquals(DetectedWatermark.Text(message), result?.detectWatermark())
        }
        assertNull(source.detectWatermark())
    }

    @Test
    fun hiddenImageRoundTripsThroughBothMethods() = runBlocking {
        val source = createBitmap(768, 768).apply { eraseColor(Color.GRAY) }
        val watermark = Watermark.Image(
            image = createBitmap(12, 6).apply { eraseColor(Color.WHITE) },
            size = 1f / 64
        )
        val builder = WatermarkBuilder(source, false, watermark)
        for (isLSB in listOf(true, false)) {
            val result = requireNotNull(builder.embed(isLSB))
            val image = (result.detectWatermark() as DetectedWatermark.Image).bitmap
            assertEquals(12, image.width)
            assertEquals(6, image.height)
            assertEquals(Color.WHITE, image[0, 0])
        }
    }

    @Test
    fun oversizedPayloadIsRejected() = runBlocking {
        val builder = WatermarkBuilder(
            image = createBitmap(8, 8),
            resizeBackgroundImg = false,
            watermark = text("A".repeat(17))
        )
        assertNull(builder.embed(isLSB = true))
        assertNull(builder.embed(isLSB = false))
    }

    private fun text(value: String) = Watermark.Text(
        text = value,
        size = 0.25f,
        alpha = 255,
        color = Color.BLACK,
        backgroundColor = Color.WHITE,
        typeface = null
    )
}