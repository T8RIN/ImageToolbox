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

package com.t8rin.imagetoolbox.feature.settings.domain.model

import com.t8rin.imagetoolbox.core.domain.THEME_FILE_EXT

internal data class AppTheme(
    val id: String,
    val name: String,
    val appearance: AppAppearance
) {
    val fileName: String
        get() = "${name.replace(Regex("""[^\p{L}\p{N} _.-]"""), "_").take(100)}.$THEME_FILE_EXT"
}

internal data class AppThemeList(
    val themes: List<AppTheme> = emptyList(),
    val selectedId: String? = null
)
