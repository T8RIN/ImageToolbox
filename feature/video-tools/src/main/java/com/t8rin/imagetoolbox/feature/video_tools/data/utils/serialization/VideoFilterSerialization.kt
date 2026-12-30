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

package com.t8rin.imagetoolbox.feature.video_tools.data.utils.serialization

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.feature.filters.data.utils.serialization.FilterListSerializer
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GeneratedVideoFilterRegistry
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterFactory
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import java.net.URLDecoder
import java.net.URLEncoder
import javax.inject.Inject

internal class VideoFilterSerialization @Inject constructor(
    private val factory: VideoFilterFactory
) : FilterListSerializer<VideoFilter<*>>() {

    public override fun key(filter: Filter<*>): String {
        require(filter is VideoFilter<*>)
        return factory.key(filter) ?: GeneratedVideoFilterRegistry.storedKey(filter)
    }

    override fun encodeParams(filter: Filter<*>) =
        GeneratedVideoFilterRegistry.encodeParams(filter as VideoFilter<*>)

    override fun restoreDefault(key: String) = factory.restore(key, null)

    override fun restoreStored(key: String, params: Pair<String, String>?) =
        GeneratedVideoFilterRegistry.restoreStored(key, params, factory)

    override fun encodeName(name: String): String =
        URLEncoder.encode(name, "UTF-8").replace("+", "%20")

    override fun decodeName(name: String): String = URLDecoder.decode(name, "UTF-8")
}