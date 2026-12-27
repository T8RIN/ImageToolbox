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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model

import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class VideoFilterEditorTest {

    @Test
    fun changingLutStrengthReusesTheTableUntilTheImageChanges() {
        val lut = VideoParams.Filters.Lut(
            path = "content://lut/red",
            table = VideoParams.Filters.Lut.Table(2, IntArray(4))
        )
        val layer = VideoFilter(Type.LUT512x512, lut = lut)
        fun change(path: String) = layer.type.ui.update(
            layer,
            FilterValues.lut512x512(image = ImageModel(path), intensity = 0.36f)
        )

        val adjusted = change(lut.path)
        assertEquals(36, adjusted.amount)
        assertSame(lut, adjusted.lut)
        val replacement = requireNotNull(change("content://lut/blue").lut)
        assertEquals("content://lut/blue", replacement.path)
        assertNull(replacement.table)
    }

    @Test
    fun photoSliderValuesMatchTheVideoRangeDefaultAndStep() {
        fun check(
            type: Type,
            minimum: Float,
            default: Float,
            maximum: Float,
            parameter: (Float) -> Filter.ParameterValue,
            step: Float = 0.01f
        ) {
            val layer = VideoFilter(type)
            fun amount(value: Float) = type.ui.update(layer, parameter(value)).amount

            assertEquals(type.name, type.default, amount(default))
            assertEquals(type.name, type.limits.first, amount(minimum))
            assertEquals(type.name, type.limits.last, amount(maximum))
            assertEquals(type.name, type.limits.first + 1, amount(minimum + step))
            assertEquals(type.name, type.limits.last - 1, amount(maximum - step))
        }

        check(Type.Brightness, -1f, 0.5f, 1f, FilterValues::brightness)
        check(Type.Contrast, 0f, 2f, 2f, FilterValues::contrast)
        check(Type.Vibrance, -5f, 3f, 5f, FilterValues::vibrance)
        check(Type.Exposure, -4f, 1f, 4f, FilterValues::exposure)
        check(Type.Gamma, 0f, 1f, 2f, FilterValues::gamma)
        check(Type.Hue, 0f, 90f, 255f, FilterValues::hue)
        check(Type.HighlightsShadows, 0f, 0.25f, 2f, FilterValues::highlightsAndShadows)
        check(Type.BleachBypass, 0f, 1f, 1f, FilterValues::bleachBypass)
        check(Type.Cinematic, -4f, 1f, 4f, FilterValues::acesFilmicToneMapping)
        check(Type.Glow, 0f, 0.5f, 1f, FilterValues::glow)
        check(Type.Posterize, 1f, 5f, 40f, FilterValues::posterize, step = 1f)
        check(Type.Solarize, 0f, 0.5f, 1f, FilterValues::solarize)
        check(Type.Threshold, 0f, 128f, 255f, FilterValues::threshold, step = 1f)
        check(Type.Halftone, 0.001f, 0.005f, 0.02f, FilterValues::halftone, step = 0.0001f)
        check(Type.Pixelation, 5f, 25f, 200f, FilterValues::pixelation)
        check(Type.Sketch, 3f, 5f, 9f, FilterValues::sketch, step = 1f)
        check(Type.Sobel, 1f, 1f, 25f, FilterValues::sobelEdgeDetection, step = 1f)
        check(Type.Emboss, 0f, 1f, 4f, FilterValues::emboss)
        check(Type.Anaglyph, 0f, 20f, 100f, FilterValues::anaglyph, step = 1f)
        check(Type.Sharpen, -1f, 1f, 1f, FilterValues::sharpen)
        check(Type.HighPass, 1f, 10f, 100f, FilterValues::highPass)
        check(Type.Unsharp, 0f, 0.5f, 1f, FilterValues::unsharp)
        check(Type.BoxBlur, 0f, 10f, 100f, FilterValues::boxBlur, step = 1f)
    }
}