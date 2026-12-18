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

package com.t8rin.psd.coil

import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.t8rin.psd.PsdReader
import kotlinx.coroutines.runInterruptible
import okio.ByteString.Companion.encodeUtf8
import java.io.IOException

class PsdDecoder private constructor(
    private val source: ImageSource,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult? = runInterruptible {
        try {
            val reader = PsdReader(source.file().toFile())
            val bitmap = reader.decode(options) ?: return@runInterruptible null
            DecodeResult(
                image = bitmap.asImage(),
                isSampled = bitmap.width < reader.width || bitmap.height < reader.height
            )
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    class Factory : Decoder.Factory {
        private val signature = "8BPS".encodeUtf8()

        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? = if (result.source.source().rangeEquals(0, signature)) {
            PsdDecoder(result.source, options)
        } else null
    }
}