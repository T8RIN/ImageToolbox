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
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import kotlin.reflect.javaType
import kotlin.reflect.typeOf

private data class StoredVideoFilter(
    val name: String,
    val isVisible: Boolean,
    val value: String
)

@OptIn(ExperimentalStdlibApi::class)
private val templatesType = typeOf<Map<String, List<StoredVideoFilter>>>().javaType

private fun <T : Filter.ParameterValue> UiVideoFilter<T>.stored(): StoredVideoFilter? =
    parameters.encode(value)?.let { StoredVideoFilter(serializationKey, isVisible, it) }

private fun <T : Filter.ParameterValue> UiVideoFilter<T>.isValid() =
    canUseTemplate && parameters.isValid(value)

internal fun JsonParser.encodeVideoFilterTemplates(
    templates: List<TemplateFilter>
): String? {
    val stored = templates.associate { [name, filters] ->
        name to filters.map { filter ->
            (filter as? VideoFilter<*>)?.toUiFilter()?.stored() ?: return null
        }
    }
    return toJson(stored, templatesType)
}

internal fun JsonParser.decodeVideoFilterTemplates(
    json: String,
    strict: Boolean = false
): List<TemplateFilter>? {
    val stored = fromJson<Map<String, List<StoredVideoFilter>>>(json, templatesType) ?: return null
    return buildList {
        for ([name, filters] in stored) {
            val restored = runCatching {
                filters.map { filter ->
                    val ui = requireNotNull(
                        GeneratedVideoFilterCatalog.restore(filter.name, filter.value)
                    )
                    require(ui.isValid())
                    ui.isVisible = filter.isVisible
                    ui
                }
            }.getOrNull()
            if (restored != null) add(TemplateFilter(name, restored))
            else if (strict) return null
        }
    }
}