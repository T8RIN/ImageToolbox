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
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import okio.Buffer

internal object SvgFetcher : Fetcher.Factory<Uri> {

    private val xmlEncoding = Regex("""^(\uFEFF?<\?xml\s+[^?]*?\bencoding\s*=\s*["'])[^"']+""")

    override fun create(
        data: Uri,
        options: Options,
        imageLoader: ImageLoader
    ): Fetcher? {
        val text = data.toString()
        if (text.firstOrNull { !it.isWhitespace() && it != '\uFEFF' } != '<') return null

        return Fetcher {
            val svg = xmlEncoding.replaceFirst(text, "$1UTF-8")
            SourceFetchResult(
                source = ImageSource(Buffer().writeUtf8(svg), options.fileSystem),
                mimeType = MimeType.Svg.entry,
                dataSource = DataSource.MEMORY
            )
        }
    }
}