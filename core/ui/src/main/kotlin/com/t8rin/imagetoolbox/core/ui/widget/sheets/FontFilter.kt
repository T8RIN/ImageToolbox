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

package com.t8rin.imagetoolbox.core.ui.widget.sheets

import androidx.compose.runtime.saveable.listSaver
import com.t8rin.imagetoolbox.core.settings.domain.model.FontPackFont
import com.t8rin.imagetoolbox.core.settings.domain.model.FontPackFont.Category
import com.t8rin.imagetoolbox.core.settings.domain.model.FontPackFont.Script
import com.t8rin.imagetoolbox.core.settings.presentation.model.UiFontFamily

internal data class FontFilter(
    val query: String = "",
    val categories: List<Category> = emptyList(),
    val scripts: List<Script> = emptyList(),
    val favoritesOnly: Boolean = false
) {
    val keyword = query.trim()
    val showResults get() = keyword.isNotEmpty() || favoritesOnly
    val isActive get() = showResults || categories.isNotEmpty() || scripts.isNotEmpty()

    fun applyTo(
        fonts: List<UiFontFamily>,
        favorites: Set<String>,
        metadata: Map<String, FontPackFont>
    ): List<UiFontFamily> = fonts.filter { font ->
        if (!font.name.orEmpty().contains(keyword, ignoreCase = true)) return@filter false
        if (favoritesOnly && font.key !in favorites) return@filter false

        val entry = metadata[font.key] ?: return@filter !favoritesOnly ||
                (categories.isEmpty() && scripts.isEmpty())
        (categories.isEmpty() || entry.category in categories) &&
                scripts.all { (entry.coverage[it] ?: 0f) >= 100f }
    }

    companion object {
        val Saver = listSaver(
            save = { listOf(it.query, it.categories, it.scripts, it.favoritesOnly) },
            restore = {
                FontFilter(
                    query = it[0] as String,
                    categories = (it[1] as List<*>).filterIsInstance<Category>(),
                    scripts = (it[2] as List<*>).filterIsInstance<Script>(),
                    favoritesOnly = it[3] as Boolean
                )
            }
        )
    }
}