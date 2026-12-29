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

package com.t8rin.crop.advanced.view

import org.junit.Assert.assertEquals
import org.junit.Test

class CropImageViewTest {

    @Test
    fun scaleAboveLimitDoesNotGrowOrSnapBack() {
        assertEquals(25f, CropImageView.constrainScale(25f, 26f, 20f), 0f)
        assertEquals(24f, CropImageView.constrainScale(25f, 24f, 20f), 0f)
    }

    @Test
    fun scaleBelowLimitIsCappedAtLimit() {
        assertEquals(20f, CropImageView.constrainScale(19f, 21f, 20f), 0f)
        assertEquals(18f, CropImageView.constrainScale(19f, 18f, 20f), 0f)
    }

    @Test
    fun currentZoomIsNotCappedWhenScaleIsAlreadyAboveLimit() {
        assertEquals(25f, CropImageView.calculateCurrentZoom(25f, 1f), 0f)
    }

    @Test
    fun longImageFrameKeepsFractionalWidth() {
        val aspectRatio = 73f / 2048f
        val bounds = CropImageView.calculateCropBounds(1200, 1947, aspectRatio)

        assertEquals(1947f * aspectRatio, bounds[2] - bounds[0], 0.0001f)
        assertEquals(1947f, bounds[3] - bounds[1], 0.0001f)
    }

    @Test
    fun wideImageFrameKeepsFractionalHeight() {
        val aspectRatio = 2048f / 73f
        val bounds = CropImageView.calculateCropBounds(1200, 1947, aspectRatio)

        assertEquals(1200f, bounds[2] - bounds[0], 0.0001f)
        assertEquals(1200f / aspectRatio, bounds[3] - bounds[1], 0.0001f)
    }
}