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

package com.t8rin.imagetoolbox.core.ui.theme

import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppBackgroundGradientTest {

    private val twoColors = GradientPalette.Custom(
        listOf(ColorModel(0xFF000000.toInt()), ColorModel(0xFFFFFFFF.toInt()))
    )

    @Test
    fun linearAndRadialKeepTheirDirectionAsBothEndsSoften() {
        assertSame(twoColors, twoColors.blurForAppBackground(radius = 0, sweep = false))
        val medium = twoColors.blurForAppBackground(radius = 16, sweep = false).colors
        val strong = twoColors.blurForAppBackground(radius = 32, sweep = false).colors
        val shades = strong.map { it.colorInt and 255 }

        assertTrue(shades.first() > (medium.first().colorInt and 255))
        assertTrue(shades.last() < (medium.last().colorInt and 255))
        assertTrue(shades.first() in 20..60)
        assertTrue(shades.last() in 195..235)
        assertTrue(shades.zipWithNext().all { (left, right) -> left <= right })
        assertTrue(shades[shades.size / 2] in 127..128)
    }

    @Test
    fun sweepBlendsBothSidesOfItsSeam() {
        val shades = twoColors.blurForAppBackground(
            radius = 16,
            sweep = true
        ).colors.map { it.colorInt and 255 }
        assertEquals(shades.first(), shades.last())
        assertTrue(shades.first() in 127..128)
        assertTrue(shades[shades.size / 4] < shades[shades.size * 3 / 4])
    }
}