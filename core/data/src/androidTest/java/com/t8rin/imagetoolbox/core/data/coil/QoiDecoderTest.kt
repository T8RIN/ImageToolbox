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

package com.t8rin.imagetoolbox.core.data.coil

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import androidx.test.platform.app.InstrumentationRegistry
import coil3.BitmapImage
import coil3.Extras
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.request.bitmapConfig
import coil3.size.Size
import com.t8rin.imagetoolbox.core.data.image.utils.compressor.QoiBackend
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import kotlinx.coroutines.runBlocking
import okio.Buffer
import okio.FileSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QoiDecoderTest {

    @Test
    fun encodedImageKeepsPixelsAndRespectsRequestedSizeAndConfig() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val loader = ImageLoader.Builder(context).build()
        val factory = QoiDecoder.Factory()
        val original = createBitmap(6, 3).apply {
            eraseColor(Color.RED)
            this[0, 0] = Color.TRANSPARENT
            this[1, 0] = Color.argb(128, 0, 0, 255)
        }

        suspend fun decode(bytes: ByteArray, size: Size, config: Bitmap.Config): Bitmap? {
            return ImageSource(Buffer().write(bytes), FileSystem.SYSTEM).use { source ->
                val decoder = factory.create(
                    SourceFetchResult(source, "image/qoi", DataSource.MEMORY),
                    Options(
                        context = context,
                        size = size,
                        extras = Extras.Builder().set(Extras.Key.bitmapConfig, config).build()
                    ),
                    loader
                ) ?: return null
                val result = requireNotNull(decoder.decode())
                assertEquals(size != Size.ORIGINAL, result.isSampled)
                (result.image as BitmapImage).bitmap
            }
        }

        try {
            val bytes = QoiBackend.compress(original, Quality.Base())
            assertEquals("qoif", bytes.decodeToString(0, 4))
            val config = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Bitmap.Config.HARDWARE
            } else Bitmap.Config.ARGB_8888
            val decoded = requireNotNull(decode(bytes, Size.ORIGINAL, config))
            assertTrue(original.sameAs(decoded))
            val preview = requireNotNull(decode(bytes, Size(3, 4), Bitmap.Config.RGB_565))
            assertEquals(4, preview.width)
            assertEquals(2, preview.height)
            assertEquals(Bitmap.Config.RGB_565, preview.config)
            assertNull(decode("qoix".toByteArray(), Size.ORIGINAL, config))
        } finally {
            original.recycle()
            loader.shutdown()
        }
    }
}