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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import kotlinx.coroutines.flow.Flow

internal interface VideoFilterProvider<Image> {

    val library: Flow<VideoFilterLibrary>

    fun thumbnail(filter: VideoFilter, previous: Image?): Transformation<Image>

    suspend fun addRecent(types: List<VideoFilter.Type>)

    suspend fun toggleFavorite(type: VideoFilter.Type)

    suspend fun reorderFavorites(order: List<VideoFilter.Type>)

    suspend fun saveTemplate(
        name: String,
        layers: List<VideoFilter>,
        originalName: String? = null
    )

    suspend fun deleteTemplate(name: String) = deleteTemplates(listOf(name))

    suspend fun deleteTemplates(names: List<String>)

    suspend fun duplicateTemplate(name: String)

    suspend fun templateString(name: String, layers: List<VideoFilter>): String?

    suspend fun importTemplate(value: String): Int

    suspend fun importTemplates(uris: List<String>): Int

    suspend fun exportTemplates(
        templates: Map<String, List<VideoFilter>>,
        destination: Writeable
    )
}