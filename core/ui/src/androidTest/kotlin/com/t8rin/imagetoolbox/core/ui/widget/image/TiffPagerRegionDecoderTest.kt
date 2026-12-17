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
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.tiff_coder.TiffCoder
import kotlinx.coroutines.runBlocking
import org.beyka.tiffbitmapfactory.CompressionScheme
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TiffPagerRegionDecoderTest {

    @Test
    fun tiffUsesTheSelectedDirectoryAndKeepsTheLastPixel() = runBlocking {
        val file = File.createTempFile("region", ".tiff", appContext.cacheDir)
        try {
            val source = createBitmap(513, 385)
            source.eraseColor(Color.RED)
            TiffCoder.savePage(file, source, 0, CompressionScheme.LZW, null)
            source.eraseColor(Color.BLUE)
            source.setPixel(512, 384, Color.GREEN)
            TiffCoder.savePage(file, source, 1, CompressionScheme.LZW, null)
            TiffDocument.open(file.toUri()).use { document ->
                var region: Bitmap? = null
                withPagerDecoder(document.request(1)) {
                    region = it.decode(Rect(400, 300, 513, 385), 1)
                }
                val expected = Bitmap.createBitmap(source, 400, 300, 113, 85)
                assertTrue(expected.sameAs(checkNotNull(region)))
            }
        } finally {
            file.delete()
        }
    }
}