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

package com.t8rin.imagetoolbox.core.ui.widget.image

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.gemalto.jp2.JP2Encoder
import com.t8rin.imagetoolbox.core.utils.appContext
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PagerRegionDecoderTest {

    @Test
    fun pngAndJpeg2000KeepTheLastRowAndColumn() = runBlocking {
        val source = createBitmap(512, 384)
        source.eraseColor(Color.BLUE)
        source.setPixel(384, 288, Color.RED)
        source.setPixel(511, 383, Color.GREEN)
        val expected = Bitmap.createBitmap(source, 384, 288, 128, 96)

        for (extension in listOf("png", "jp2")) {
            val file = File.createTempFile("region", ".$extension", appContext.cacheDir)
            try {
                file.outputStream().use {
                    if (extension == "png") source.compress(Bitmap.CompressFormat.PNG, 100, it)
                    else JP2Encoder(source).encode(it)
                }
                var region: Bitmap? = null
                withPagerDecoder(file.toUri()) { decoder ->
                    val bounds = Rect(384, 288, decoder.width, decoder.height)
                    val sampled = checkNotNull(decoder.decode(bounds, 2))
                    assertEquals(64, sampled.width)
                    assertEquals(48, sampled.height)
                    region = decoder.decode(bounds, 1)
                }
                assertTrue(extension, expected.sameAs(checkNotNull(region)))
            } finally {
                file.delete()
            }
        }
    }
}