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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.math.pow
import kotlin.reflect.KClass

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
        val filter = VideoFilter.LUT512x512::class.newFilter().withLut(lut) as VideoFilter.LUT512x512
        val params = filter.value.copy(intensity = 0.36f)
        val adjusted = filter.withValue(params) as VideoFilter.LUT512x512
        assertEquals(params, adjusted.value)
        assertSame(lut, adjusted.lut)
        val changed = adjusted.withValue(
            adjusted.value.copy(image = ImageModel("content://lut/blue"))
        ) as VideoFilter.LUT512x512
        assertEquals("content://lut/blue", changed.value.image.data)
        assertNull(changed.lut)
    }

    @Test
    fun photoSliderValuesMatchTheVideoRangeDefaultAndStep() {
        fun check(
            type: KClass<out VideoFilter<*>>,
            minimum: Float,
            default: Float,
            maximum: Float,
            roundTo: Int = 2
        ) {
            val editor = type.newFilter()
            val name = editor.serializationKey
            val control = editor.parameters.controls.single()
            assertEquals(name, minimum..maximum, control.valueRange)
            assertEquals(name, roundTo, control.roundTo)
            assertEquals(name, default, requireNotNull(editor.singleNumber), 0f)
            val step = 10f.pow(-roundTo)
            for (value in listOf(minimum, minimum + step, maximum - step, maximum)) {
                val edited = editor.withValue(editor.withSingleNumber(value))
                assertEquals(name, value, requireNotNull(edited.singleNumber), 0.000001f)
            }
        }

        check(VideoFilter.Brightness::class, -1f, 0.5f, 1f)
        check(VideoFilter.Contrast::class, 0f, 2f, 2f)
        check(VideoFilter.Vibrance::class, -5f, 3f, 5f)
        check(VideoFilter.Exposure::class, -4f, 1f, 4f)
        check(VideoFilter.Gamma::class, 0f, 1f, 2f)
        check(VideoFilter.Hue::class, 0f, 90f, 255f)
        check(VideoFilter.HighlightsShadows::class, 0f, 0.25f, 2f)
        check(VideoFilter.BleachBypass::class, 0f, 1f, 1f)
        check(VideoFilter.Cinematic::class, -4f, 1f, 4f)
        check(VideoFilter.Glow::class, 0f, 0.5f, 1f)
        check(VideoFilter.Posterize::class, 1f, 5f, 40f, roundTo = 0)
        check(VideoFilter.Solarize::class, 0f, 0.5f, 1f)
        check(VideoFilter.Threshold::class, 0f, 128f, 255f, roundTo = 0)
        check(VideoFilter.Halftone::class, 0.001f, 0.005f, 0.02f, roundTo = 4)
        check(VideoFilter.Pixelation::class, 5f, 25f, 200f)
        check(VideoFilter.Sketch::class, 3f, 5f, 9f, roundTo = 0)
        check(VideoFilter.Sobel::class, 1f, 1f, 25f, roundTo = 0)
        check(VideoFilter.Emboss::class, 0f, 1f, 4f)
        check(VideoFilter.Anaglyph::class, 0f, 20f, 100f, roundTo = 0)
        check(VideoFilter.Sharpen::class, -1f, 1f, 1f)
        check(VideoFilter.HighPass::class, 1f, 10f, 100f)
        check(VideoFilter.Unsharp::class, 0f, 0.5f, 1f)
        check(VideoFilter.BoxBlur::class, 0f, 10f, 100f, roundTo = 0)
    }
}