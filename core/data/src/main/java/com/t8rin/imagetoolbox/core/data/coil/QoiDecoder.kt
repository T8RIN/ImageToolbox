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
import android.os.Build
import androidx.core.graphics.scale
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.request.bitmapConfig
import coil3.size.Size
import coil3.size.pxOrElse
import com.t8rin.trickle.Qoi
import kotlinx.coroutines.runInterruptible
import okio.ByteString.Companion.encodeUtf8

internal class QoiDecoder private constructor(
    private val source: ImageSource,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult? = runInterruptible {
        val config = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            options.bitmapConfig == Bitmap.Config.HARDWARE
        ) Bitmap.Config.ARGB_8888 else options.bitmapConfig

        val image = Qoi.decode(source.source().readByteArray())
            ?.resize(options.size)
            ?.copy(config, false)
            ?.asImage()
            ?: return@runInterruptible null

        DecodeResult(
            image = image,
            isSampled = options.size != Size.ORIGINAL
        )
    }

    private fun Bitmap.resize(size: Size): Bitmap {
        if (size == Size.ORIGINAL) return this

        val max = maxOf(
            size.width.pxOrElse { 1 },
            size.height.pxOrElse { 1 }
        )
        return runCatching {
            if (height >= width) {
                val aspectRatio = width.toDouble() / height
                scale((max * aspectRatio).toInt(), max)
            } else {
                val aspectRatio = height.toDouble() / width
                scale(max, (max * aspectRatio).toInt())
            }
        }.getOrDefault(this)
    }

    class Factory : Decoder.Factory {
        private val signature = "qoif".encodeUtf8()

        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? = if (result.source.source().rangeEquals(0, signature)) {
            QoiDecoder(result.source, options)
        } else null
    }
}