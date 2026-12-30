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

package com.t8rin.imagetoolbox.core.ui.utils.navigation

import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getStringEnglish
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ApngTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Filter
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.GifTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.JxlTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.RecognizeText
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.TiffTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.WebpTools
import com.t8rin.imagetoolbox.core.utils.appContext

fun Screen.matchesSearchQuery(query: String): Boolean {
    val trimmedQuery = query.trim()

    if (trimmedQuery.isEmpty()) return true

    val searchableText = searchText {
        "${appContext.getString(it)} ${appContext.getStringEnglish(it)}"
    }

    return searchableText.contains(
        other = trimmedQuery,
        ignoreCase = true
    ) || trimmedQuery.split(Regex("\\s+")).all { word ->
        searchableText.contains(
            other = word,
            ignoreCase = true
        )
    }
}

fun Screen.searchText(resolveString: (Int) -> String): String {
    val mode = when (this) {
        is ApngTools -> type?.let { listOf(it.title, it.subtitle) }
        is Filter -> type?.let { listOf(it.title, it.subtitle) }
        is GifTools -> type?.let { listOf(it.title, it.subtitle) }
        is JxlTools -> type?.let { listOf(it.title, it.subtitle) }
        is RecognizeText -> type?.let { listOf(it.title, it.subtitle) }
        is WebpTools -> type?.let { listOf(it.title, it.subtitle) }
        is TiffTools -> type?.let { listOf(it.title, it.subtitle) }
        else -> null
    }

    return (listOf(title, subtitle) + searchKeywordsRes + mode.orEmpty())
        .filter { it != 0 }
        .map(resolveString)
        .plus(simpleName.replace("_", " "))
        .joinToString(separator = " ")
}