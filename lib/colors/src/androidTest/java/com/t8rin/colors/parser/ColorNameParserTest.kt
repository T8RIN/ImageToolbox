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

package com.t8rin.colors.parser

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorNameParserTest {

    @Test
    fun customNamesMatchExactColorsAndFollowRenames() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val mauve = Color(0xFF4E1E41)
        val translucent = mauve.copy(alpha = 0.5f)
        val prestige = Color(0xFF4C213D)
        val custom = mutableMapOf<Int, ColorWithName>()
        ColorNameParser.init(context) { custom }

        try {
            assertEquals("Prestige Mauve", ColorNameParser.parseColorName(mauve))
            custom[mauve.toArgb()] = ColorWithName(mauve, "My Mauve")
            assertEquals("My Mauve", ColorNameParser.parseColorName(mauve))
            assertEquals("Prestige Mauve", ColorNameParser.parseColorName(translucent))
            assertEquals("Prestige Mauve", ColorNameParser.parseColorName(prestige))

            custom[translucent.toArgb()] = ColorWithName(translucent, "Mauve Glass")
            custom[mauve.toArgb()] = ColorWithName(mauve, "Velvet Plum")
            assertEquals("Velvet Plum", ColorNameParser.parseColorName(mauve))
            assertEquals("Mauve Glass", ColorNameParser.parseColorName(translucent))
            assertEquals(ColorNameParser.parseColorFromNameSingle("velvet plum"), mauve)
            assertEquals(ColorNameParser.parseColorFromNameSingle("Prestige Mauve"), prestige)
            assertTrue(ColorNameParser.parseColorFromName("My Mauve").none { it.color == mauve })
        } finally {
            ColorNameParser.init(context)
        }
    }

    @Test
    fun reloadingDoesNotMutatePreviouslyPublishedNames() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ColorNameParser.init(context)
        val names = ColorNameParser.colorNames
        val black = names.getValue("#FF000000")
        assertTrue(names.size > 30_000)

        ColorNameParser.init(context)

        assertNotSame(names, ColorNameParser.colorNames)
        assertSame(black, names.getValue("#FF000000"))
        assertEquals(names, ColorNameParser.colorNames)
        assertEquals("Black", ColorNameParser.parseColorName(Color.Black))
        assertEquals(ColorNameParser.parseColorFromNameSingle("black"), Color.Black)
    }

}