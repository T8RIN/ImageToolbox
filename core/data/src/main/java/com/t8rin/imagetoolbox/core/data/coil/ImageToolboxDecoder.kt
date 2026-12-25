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

import android.util.JsonReader
import coil3.ImageLoader
import coil3.decode.BitmapFactoryDecoder
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.t8rin.imagetoolbox.core.data.utils.PROJECT_PREVIEW_SIZE
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.encodeUtf8
import okio.buffer
import okio.source
import java.util.zip.ZipInputStream

internal class ImageToolboxDecoder private constructor(
    private val source: ImageSource,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult? {
        ZipInputStream(source.source().peek().inputStream()).use { zip ->
            val preview = when (zip.nextEntry?.name) {
                "project.json" -> "preview.png"
                "collage.json" -> {
                    val id = zip.previewImageId() ?: return null
                    "images/$id.png"
                }

                else -> return null
            }
            if (zip.nextEntry?.name != preview) return null

            val png = zip.source().buffer()
            if (!png.rangeEquals(0, pngSignature) || !png.request(24)) return null
            png.peek().use {
                it.skip(16)
                val width = it.readInt()
                val height = it.readInt()
                if (width !in 1..PROJECT_PREVIEW_SIZE || height !in 1..PROJECT_PREVIEW_SIZE) return null
            }

            ImageSource(source = png, fileSystem = source.fileSystem).use {
                val result = BitmapFactoryDecoder(it, options).decode()
                return DecodeResult(result.image, isSampled = true)
            }
        }
    }

    private fun ZipInputStream.previewImageId(): Int? {
        val reader = JsonReader(reader())
        reader.beginObject()
        while (reader.hasNext()) {
            if (reader.nextName() == "previewImageId") return reader.nextInt()
            reader.skipValue()
        }
        return null
    }

    class Factory : Decoder.Factory {
        private val signature = "504b0304".decodeHex()
        private val markup = "project.json".encodeUtf8()
        private val collage = "collage.json".encodeUtf8()

        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? {
            val source = result.source.source()
            if (!source.rangeEquals(0, signature)) return null
            // The first local ZIP header is followed by the manifest name.
            if (!source.rangeEquals(30, markup) && !source.rangeEquals(30, collage)) return null
            return ImageToolboxDecoder(result.source, options)
        }
    }

    private companion object {
        val pngSignature = "89504e470d0a1a0a".decodeHex()
    }

}