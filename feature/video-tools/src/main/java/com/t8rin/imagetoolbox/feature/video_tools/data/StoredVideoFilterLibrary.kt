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

package com.t8rin.imagetoolbox.feature.video_tools.data

import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.registration
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary

private data class StoredVideoFilterLibrary(
    val favorites: List<VideoFilter.Type>,
    val recent: List<VideoFilter.Type>,
    val templates: Map<String, List<StoredVideoFilter>>
)

private data class StoredVideoFilter(
    val layer: VideoFilter,
    val parameters: String?
)

internal fun JsonParser.encodeVideoFilterLibrary(library: VideoFilterLibrary): String? {
    val stored = StoredVideoFilterLibrary(
        favorites = library.favorites,
        recent = library.recent,
        templates = library.templates.mapValues { [_, layers] ->
            layers.map { layer ->
                StoredVideoFilter(
                    layer = layer,
                    parameters = layer.parameters?.let { toJson(it, it.javaClass) ?: return null }
                )
            }
        }
    )
    return toJson(stored, StoredVideoFilterLibrary::class.java)
}

internal fun JsonParser.decodeVideoFilterLibrary(
    json: String,
    strict: Boolean = false
): VideoFilterLibrary? {
    val stored = fromJson<StoredVideoFilterLibrary>(json, StoredVideoFilterLibrary::class.java)
        ?: return null

    return VideoFilterLibrary(
        favorites = stored.favorites,
        recent = stored.recent,
        templates = buildMap {
            for ([name, layers] in stored.templates) {
                val restored = layers.mapNotNull { [layer, parameters] ->
                    val type = layer.type.registration.parameterType ?: return@mapNotNull layer
                    val value = parameters?.let { fromJson<Filter.ParameterValue>(it, type) }
                    value?.let { layer.copy(parameters = it) }
                }
                if (restored.size == layers.size) put(name, restored)
                else if (strict) return null
            }
        }
    )
}