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
            table = VideoParams.Filters.Lut.Table(
                size = 2,
                colors = IntArray(4)
            )
        )
        val layer = VideoFilter(
            type = Type.LUT512x512,
            lut = lut
        )
        fun change(path: String) = layer.type.ui.update(
            layer,
            FilterValues.lut512x512(
                image = ImageModel(path),
                intensity = 0.36f
            )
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

        check(
            type = Type.Brightness,
            minimum = -1f,
            default = 0.5f,
            maximum = 1f,
            parameter = FilterValues::brightness
        )
        check(
            type = Type.Contrast,
            minimum = 0f,
            default = 2f,
            maximum = 2f,
            parameter = FilterValues::contrast
        )
        check(
            type = Type.Vibrance,
            minimum = -5f,
            default = 3f,
            maximum = 5f,
            parameter = FilterValues::vibrance
        )
        check(
            type = Type.Exposure,
            minimum = -4f,
            default = 1f,
            maximum = 4f,
            parameter = FilterValues::exposure
        )
        check(
            type = Type.Gamma,
            minimum = 0f,
            default = 1f,
            maximum = 2f,
            parameter = FilterValues::gamma
        )
        check(
            type = Type.Hue,
            minimum = 0f,
            default = 90f,
            maximum = 255f,
            parameter = FilterValues::hue
        )
        check(
            type = Type.HighlightsShadows,
            minimum = 0f,
            default = 0.25f,
            maximum = 2f,
            parameter = FilterValues::highlightsAndShadows
        )
        check(
            type = Type.BleachBypass,
            minimum = 0f,
            default = 1f,
            maximum = 1f,
            parameter = FilterValues::bleachBypass
        )
        check(
            type = Type.Cinematic,
            minimum = -4f,
            default = 1f,
            maximum = 4f,
            parameter = FilterValues::acesFilmicToneMapping
        )
        check(
            type = Type.Glow,
            minimum = 0f,
            default = 0.5f,
            maximum = 1f,
            parameter = FilterValues::glow
        )
        check(Type.Posterize, 1f, 5f, 40f, FilterValues::posterize, step = 1f)
        check(
            type = Type.Solarize,
            minimum = 0f,
            default = 0.5f,
            maximum = 1f,
            parameter = FilterValues::solarize
        )
        check(Type.Threshold, 0f, 128f, 255f, FilterValues::threshold, step = 1f)
        check(Type.Halftone, 0.001f, 0.005f, 0.02f, FilterValues::halftone, step = 0.0001f)
        check(
            type = Type.Pixelation,
            minimum = 5f,
            default = 25f,
            maximum = 200f,
            parameter = FilterValues::pixelation
        )
        check(Type.Sketch, 3f, 5f, 9f, FilterValues::sketch, step = 1f)
        check(Type.Sobel, 1f, 1f, 25f, FilterValues::sobelEdgeDetection, step = 1f)
        check(
            type = Type.Emboss,
            minimum = 0f,
            default = 1f,
            maximum = 4f,
            parameter = FilterValues::emboss
        )
        check(Type.Anaglyph, 0f, 20f, 100f, FilterValues::anaglyph, step = 1f)
        check(
            type = Type.Sharpen,
            minimum = -1f,
            default = 1f,
            maximum = 1f,
            parameter = FilterValues::sharpen
        )
        check(
            type = Type.HighPass,
            minimum = 1f,
            default = 10f,
            maximum = 100f,
            parameter = FilterValues::highPass
        )
        check(
            type = Type.Unsharp,
            minimum = 0f,
            default = 0.5f,
            maximum = 1f,
            parameter = FilterValues::unsharp
        )
        check(Type.BoxBlur, 0f, 10f, 100f, FilterValues::boxBlur, step = 1f)
    }
}