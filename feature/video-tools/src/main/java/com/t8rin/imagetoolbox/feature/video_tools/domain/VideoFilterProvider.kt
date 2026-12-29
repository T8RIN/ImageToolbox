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

package com.t8rin.imagetoolbox.feature.video_tools.domain

import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.transformation.Transformation
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import kotlinx.coroutines.flow.Flow

internal interface VideoFilterProvider<Image> {

    fun getFavoriteFilters(): Flow<List<VideoFilter<*>>>

    fun getRecentFilters(): Flow<List<VideoFilter<*>>>

    fun getTemplateFilters(): Flow<List<TemplateFilter>>

    fun thumbnail(filter: VideoFilter<*>): Transformation<Image>

    suspend fun addRecent(filters: List<VideoFilter<*>>)

    suspend fun toggleFavorite(filter: VideoFilter<*>)

    suspend fun reorderFavorites(order: List<VideoFilter<*>>)

    suspend fun saveTemplate(
        template: TemplateFilter,
        originalName: String? = null
    )

    suspend fun deleteTemplates(names: List<String>)

    suspend fun duplicateTemplate(name: String)

    suspend fun templateString(template: TemplateFilter): String?

    suspend fun importTemplate(value: String): Int

    suspend fun importTemplates(uris: List<String>): Int

    suspend fun exportTemplates(
        templates: List<TemplateFilter>,
        destination: Writeable
    )
}