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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import kotlin.reflect.KClass

internal fun createUiVideoFilter(
    type: KClass<out VideoFilter<*>>,
    value: Filter.ParameterValue? = null
): UiVideoFilter<*> = requireNotNull(GeneratedVideoFilterCatalog.create(type, value)) {
    "No UiVideoFilter registered for ${type.qualifiedName}"
}

internal fun VideoFilter<*>.toUiFilter(
    preserveVisibility: Boolean = true
): UiVideoFilter<*> = when (this) {
    is UiVideoFilter<*> -> copy(value)
    else -> requireNotNull(GeneratedVideoFilterCatalog.toUiFilter(this)) {
        "No UiVideoFilter mapping for ${this::class.qualifiedName}"
    }
}.also { uiFilter ->
    uiFilter.isVisible = !preserveVisibility || isVisible
    uiFilter.pushError(error)
}