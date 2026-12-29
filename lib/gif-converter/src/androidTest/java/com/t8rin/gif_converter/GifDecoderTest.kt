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

package com.t8rin.gif_converter

import android.graphics.Color.BLUE
import android.graphics.Color.GREEN
import android.graphics.Color.RED
import android.graphics.Color.TRANSPARENT
import android.util.Base64
import androidx.core.graphics.get
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GifDecoderTest {

    // 4×1, with partial frames that restore the previous image and then clear to transparent.
    private val animation = Base64.decode(
        "R0lGODlhBAABAIEAAAAAAP8AAAD/AAAA/yH/C05FVFNDQVBFMi4wAwEDAAAh+QQFAwAAACwAAAAABAABAAAC" +
                "BAzDEAUAIfkEDQcAAAAsAQAAAAIAAQAAAgIUUQAh+QQJCwAAACwCAAAAAQABAAACAlwBACH5BAUPAAAALAMA" +
                "AAABAAEAAAICVAEAOw==",
        Base64.DEFAULT
    )

    @Test
    fun partialFramesRespectDisposalAndRestartFromAClearCanvas() {
        GifDecoder().use { decoder ->
            assertEquals(GifDecoder.STATUS_OK, decoder.read(animation))
            assertEquals(4, decoder.frameCount)
            assertEquals(3, decoder.loopCount)
            assertEquals(-1, decoder.nextDelay)
            assertNull(decoder.nextFrame)

            val frames = listOf(
                intArrayOf(RED, RED, RED, TRANSPARENT),
                intArrayOf(RED, GREEN, RED, TRANSPARENT),
                intArrayOf(RED, RED, BLUE, TRANSPARENT),
                intArrayOf(RED, RED, TRANSPARENT, GREEN)
            )
            listOf(30, 70, 110, 150).forEachIndexed { index, delay ->
                assertEquals(delay, decoder.getDelay(index))
                decoder.advance()
                assertEquals(index, decoder.currentFrameIndex)
                assertEquals(delay, decoder.nextDelay)
                decoder.assertFrame(*frames[index])
            }
            decoder.advance()
            assertEquals(0, decoder.currentFrameIndex)
            decoder.assertFrame(*frames.first())
        }
    }

    @Test
    fun advancingWithoutReadingPixelsStillCompositesSkippedFrames() {
        GifDecoder().use { decoder ->
            assertEquals(GifDecoder.STATUS_OK, decoder.read(animation))
            repeat(2) { decoder.advance() }
            decoder.assertFrame(RED, GREEN, RED, TRANSPARENT)
            repeat(2) { decoder.advance() }
            decoder.assertFrame(RED, RED, TRANSPARENT, GREEN)
        }
    }

    @Test
    fun readingAnotherGifResetsFramesAndLoopCount() {
        val still = Base64.decode(
            "R0lGODlhAQABAIEAAAAAAP8AAAD/AAAA/ywAAAAAAQABAAACAlwBADs=",
            Base64.DEFAULT
        )
        GifDecoder().use { decoder ->
            assertEquals(GifDecoder.STATUS_OK, decoder.read(animation))
            decoder.advance()
            assertEquals(GifDecoder.STATUS_OK, decoder.read(still.inputStream(), still.size))
            assertEquals(1, decoder.frameCount)
            assertEquals(1, decoder.loopCount)
            assertEquals(-1, decoder.currentFrameIndex)
            assertEquals(-1, decoder.getDelay(1))
            decoder.advance()
            decoder.assertFrame(BLUE)
        }
    }

    @Test
    fun invalidInputDoesNotExposePreviousFrames() {
        GifDecoder().use { decoder ->
            assertEquals(GifDecoder.STATUS_OK, decoder.read(animation))
            decoder.advance()
            assertEquals(GifDecoder.STATUS_FORMAT_ERROR, decoder.read("GIF89a".toByteArray()))
            assertEquals(0, decoder.frameCount)
            assertNull(decoder.nextFrame)
            assertEquals(GifDecoder.STATUS_FORMAT_ERROR, decoder.read(byteArrayOf(1, 2, 3)))
            assertEquals(GifDecoder.STATUS_OPEN_ERROR, decoder.read(null))
        }
    }

    private fun GifDecoder.assertFrame(vararg colors: Int) {
        val frame = requireNotNull(nextFrame)
        assertEquals(colors.size, frame.width)
        assertEquals(1, frame.height)
        colors.forEachIndexed { x, color -> assertEquals(color, frame[x, 0]) }
    }
}