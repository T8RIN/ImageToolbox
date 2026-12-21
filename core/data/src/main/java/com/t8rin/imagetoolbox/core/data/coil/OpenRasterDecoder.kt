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

import coil3.ImageLoader
import coil3.decode.BitmapFactoryDecoder
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.pxOrElse
import okio.ByteString.Companion.decodeHex
import okio.buffer
import okio.source
import java.util.zip.ZipFile

internal class OpenRasterDecoder private constructor(
    private val source: ImageSource,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult? = ZipFile(source.file().toFile()).use { zip ->
        val merged = zip.getEntry("mergedimage.png") ?: return null
        val preview = when {
            zip.getEntry("maindoc.xml") != null -> "preview.png"
            zip.getEntry("stack.xml") != null -> "Thumbnails/thumbnail.png"
            else -> return null
        }
        val size = maxOf(
            options.size.width.pxOrElse { 0 },
            options.size.height.pxOrElse { 0 }
        )
        val thumbnail = if (size in 1..256) zip.getEntry(preview) else null

        ImageSource(
            source = zip.getInputStream(thumbnail ?: merged).source().buffer(),
            fileSystem = source.fileSystem
        ).use {
            val result = BitmapFactoryDecoder(it, options).decode()
            if (thumbnail == null) result else DecodeResult(result.image, isSampled = true)
        }
    }

    class Factory : Decoder.Factory {
        private val signature = "504b0304".decodeHex()

        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? = if (result.source.source().rangeEquals(0, signature)) {
            OpenRasterDecoder(result.source, options)
        } else null
    }
}