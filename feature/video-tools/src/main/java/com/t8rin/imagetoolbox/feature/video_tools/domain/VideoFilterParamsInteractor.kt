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
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import kotlinx.coroutines.flow.Flow

internal interface VideoFilterParamsInteractor {

    fun getRecentFilters(): Flow<List<VideoFilter<*>>>

    suspend fun addRecentFilters(filters: List<VideoFilter<*>>)

    fun getFavoriteFilters(): Flow<List<VideoFilter<*>>>

    suspend fun toggleFavorite(filter: VideoFilter<*>)

    suspend fun addTemplateFilter(
        templateFilter: TemplateFilter,
        originalName: String? = null
    )

    fun getTemplateFilters(): Flow<List<TemplateFilter>>

    suspend fun addTemplateFilterFromString(string: String): Int

    suspend fun convertTemplateFilterToString(templateFilter: TemplateFilter): String?

    suspend fun removeTemplateFilters(names: List<String>)

    suspend fun duplicateTemplateFilter(name: String)

    suspend fun addTemplateFiltersFromUris(uris: List<String>): Int

    suspend fun exportTemplateFilters(
        templateFilters: List<TemplateFilter>,
        destination: Writeable
    )

    suspend fun reorderFavoriteFilters(newOrder: List<VideoFilter<*>>)
}

internal val TemplateFilter.canExportTemplate: Boolean
    get() = filters.none { it is VideoFilter.ChromaKey && it.value.background.uri.isNotEmpty() }