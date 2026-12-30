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
import com.t8rin.imagetoolbox.core.filters.presentation.model.FilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterFactory
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import kotlin.reflect.KClass

internal class UiVideoFilterRegistration(
    val type: KClass<out VideoFilter<*>>,
    val group: String,
    val key: String,
    val create: (Any?) -> UiVideoFilter<*>
)

internal object GeneratedVideoFilterCatalog : FilterCatalog, VideoFilterFactory {
    val registrations = uiVideoFilterRegistrations()
    private val byGroup = registrations.groupBy { it.group }
    private val byKey = registrations.associateBy { it.key }
    private val byType = registrations.associateBy { it.type }

    override fun filters(group: String): List<UiVideoFilter<*>> =
        byGroup[group].orEmpty().map { it.create(null) }

    override fun key(filter: Filter<*>): String? = (filter as? UiVideoFilter<*>)?.serializationKey

    override fun restore(key: String, value: Any?): UiVideoFilter<*>? =
        byKey[key]?.create?.invoke(value)

    override fun toUiFilter(filter: Filter<*>): UiVideoFilter<*>? =
        registrations.firstOrNull { it.type.isInstance(filter) }?.create?.invoke(filter.value)

    override fun create(type: KClass<out Filter<*>>, value: Any?): UiVideoFilter<*>? =
        byType[type]?.create?.invoke(value)
}