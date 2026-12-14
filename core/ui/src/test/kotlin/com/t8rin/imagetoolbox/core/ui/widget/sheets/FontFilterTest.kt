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

import com.t8rin.imagetoolbox.core.settings.domain.model.FontPackFont
import com.t8rin.imagetoolbox.core.settings.domain.model.FontPackFont.Category
import com.t8rin.imagetoolbox.core.settings.domain.model.FontPackFont.Script
import com.t8rin.imagetoolbox.core.settings.presentation.model.UiFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FontFilterTest {

    private val imported = UiFontFamily.Custom("Imported", "import.ttf")
    private val serif = UiFontFamily.Custom("Serif", "serif.ttf")
    private val mono = UiFontFamily.Custom("Mono", "mono.ttf")
    private val fonts = listOf(imported, serif, mono)
    private val favorites = setOf(imported.key, mono.key)
    private val metadata = listOf(
        FontPackFont(
            name = "Serif",
            filePath = serif.key,
            variable = false,
            coverage = mapOf(Script.Latin to 100f, Script.Cyrillic to 99f),
            category = Category.Serif
        ),
        FontPackFont(
            name = "Mono",
            filePath = mono.key,
            variable = false,
            coverage = mapOf(Script.Latin to 100f, Script.Cyrillic to 100f),
            category = Category.Monospace
        )
    ).associateBy { it.filePath }

    @Test
    fun searchIgnoresCaseAndSurroundingSpaces() {
        assertFalse(FontFilter(query = "  ").isActive)
        assertEquals(
            listOf(serif),
            FontFilter(query = "  ERi ").applyTo(fonts, favorites, metadata)
        )
    }

    @Test
    fun packFiltersKeepImportedFontsAndRequireFullCoverageOfEveryScript() {
        val filter = FontFilter(scripts = listOf(Script.Latin, Script.Cyrillic))
        assertEquals(listOf(imported, mono), filter.applyTo(fonts, favorites, metadata))
        assertEquals(
            listOf(imported),
            filter.copy(categories = listOf(Category.Serif)).applyTo(fonts, favorites, metadata)
        )
    }

    @Test
    fun favoritesOnlyRequiresMetadataWhenFilteringByCategory() {
        val filter = FontFilter(favoritesOnly = true)
        assertEquals(listOf(imported, mono), filter.applyTo(fonts, favorites, metadata))
        assertEquals(
            listOf(mono),
            filter.copy(categories = listOf(Category.Monospace)).applyTo(fonts, favorites, metadata)
        )
    }
}