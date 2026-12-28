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

package com.t8rin.crop.advanced.task

import org.junit.Assert.assertEquals
import org.junit.Test

class CropBoundsCalculatorTest {

    @Test
    fun squareCropKeepsRoundedSizeOnBothAxes() {
        val bounds = CropBoundsCalculator.calculate(
            420.3f, 0.4f, 1079.8f, 1079.8f,
            0f, 0f, 0.75f, 0.75f
        )

        assertEquals(1440, bounds.width)
        assertEquals(1440, bounds.height)
    }

    @Test
    fun verticalCropKeepsFullSourceWidthWithRoundedPreview() {
        val [scaleX, scaleY] = CropBoundsCalculator.calculateScales(
            1080, 30000, 73f, 2048f, 73f, 512f, false
        )
        val bounds = CropBoundsCalculator.calculate(
            10f, 120f, 73f, 512f,
            10f, 20f, scaleX, scaleY
        )

        assertEquals(CropBounds(0, 1465, 1080, 7500), bounds)
    }

    @Test
    fun horizontalCropKeepsFullSourceHeightWithRoundedPreview() {
        val [scaleX, scaleY] = CropBoundsCalculator.calculateScales(
            30000, 1080, 2048f, 73f, 512f, 73f, false
        )
        val bounds = CropBoundsCalculator.calculate(
            120f, 10f, 512f, 73f,
            20f, 10f, scaleX, scaleY
        )

        assertEquals(CropBounds(1465, 0, 7500, 1080), bounds)
    }

    @Test
    fun fixedSquareCropKeepsFullWidthAndAspectRatio() {
        val [scaleX, scaleY] = CropBoundsCalculator.calculateScales(
            1080, 30000, 73f, 2048f, 73f, 73f, true
        )
        val bounds = CropBoundsCalculator.calculate(
            0f, 256f, 73f, 73f,
            0f, 0f, scaleX, scaleY
        )

        assertEquals(1080, bounds.width)
        assertEquals(1080, bounds.height)
    }

    @Test
    fun verticalCropKeepsFullWidthWithRoundedViewBounds() {
        val [scaleX, scaleY] = CropBoundsCalculator.calculateScales(
            1080, 30000, 53.3f, 1495f, 53.3f, 500f, false
        )
        val bounds = CropBoundsCalculator.calculate(
            0f, 100f, 53.3f, 500f,
            0f, 0f, scaleX, scaleY
        )

        assertEquals(1080, bounds.width)
    }
}