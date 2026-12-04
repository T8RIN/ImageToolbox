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

package com.t8rin.imagetoolbox.feature.settings.domain

import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppAppearance
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppTheme
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppThemeList
import kotlinx.coroutines.flow.StateFlow

internal interface AppThemeRepository {
    val themes: StateFlow<AppThemeList>

    suspend fun getTheme(id: String): AppTheme?
    suspend fun save(id: String?, name: String, appearance: AppAppearance): AppTheme
    suspend fun apply(id: String)
    suspend fun reorder(ids: List<String>)
    suspend fun delete(id: String)
    suspend fun export(id: String, uri: String): SaveResult
    suspend fun share(id: String)
    suspend fun importAndApply(uri: String)
}
