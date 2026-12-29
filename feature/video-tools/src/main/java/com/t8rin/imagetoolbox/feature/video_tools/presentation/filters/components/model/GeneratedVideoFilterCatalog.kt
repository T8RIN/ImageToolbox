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
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter.Group
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MotionPhotosAuto
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import kotlin.reflect.KClass

internal data object Cinema : Group.Custom(
    icon = Icons.Rounded.Movie,
    title = R.string.video_filter_cinema
)

internal data object Temporal : Group.Custom(
    icon = Icons.Rounded.MotionPhotosAuto,
    title = R.string.video_filter_temporal
)

internal class UiVideoFilterRegistration(
    val type: KClass<out VideoFilter<*>>,
    val implementation: KClass<out VideoFilter<*>>,
    val group: Group,
    val key: String,
    val decode: (String) -> Filter.ParameterValue,
    val create: (Filter.ParameterValue?) -> UiVideoFilter<*>
)

internal object GeneratedVideoFilterCatalog {

    val registrations = uiVideoFilterRegistrations()
    private val byType = registrations.associateBy { it.type }
    private val byImplementation = registrations.associateBy { it.implementation }
    private val byKey = registrations.associateBy { it.key }

    fun create(
        type: KClass<out VideoFilter<*>>,
        value: Filter.ParameterValue? = null
    ): UiVideoFilter<*> = byType.getValue(type).create(value)

    fun toUiFilter(filter: VideoFilter<*>): UiVideoFilter<*> =
        byImplementation.getValue(filter::class).create(filter.value)

    fun restore(key: String, params: String? = null): UiVideoFilter<*>? {
        val entry = byKey[key] ?: return null
        return entry.create(params?.let(entry.decode))
    }
}