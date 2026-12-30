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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class VideoFilterEditorTest {

    @Test
    fun changingLutStrengthReusesTheTableUntilTheImageChanges() {
        val uri = "content://lut/red"
        val lut = VideoParams.Filters.Lut(size = 2, colors = IntArray(4))
        val filter = UiLUT512x512Filter()
        val value = VideoFilterValues.lut512x512(ImageModel(uri), intensity = 1f)
        val params = VideoParams.Filters(
            filters = listOf(filter.copy(value)),
            luts = mapOf(uri to lut)
        )
        val adjusted = params.copy(filters = listOf(filter.copy(value.copy(intensity = 0.36f))))
        assertTrue(adjusted.ready)
        assertSame(lut, adjusted.luts[uri])

        val changed = value.copy(image = ImageModel("content://lut/blue"))
        assertFalse(params.copy(filters = listOf(filter.copy(changed))).ready)
        assertTrue(params.copy(filters = listOf(filter)).ready)
    }

    @Test
    fun photoSliderValuesMatchTheVideoRangeDefaultAndStep() {
        fun check(
            editor: UiVideoFilter<*>,
            minimum: Float,
            default: Float,
            maximum: Float,
            roundTo: Int = 2
        ) {
            val name = editor.serializationKey
            val control = requireNotNull(editor.schema.parameters).controls.single()
            assertEquals(name, minimum..maximum, control.valueRange)
            assertEquals(name, roundTo, control.roundTo)
            assertEquals(name, default, requireNotNull(editor.singleNumber), 0f)
            val step = 10f.pow(-roundTo)
            for (value in listOf(minimum, minimum + step, maximum - step, maximum)) {
                val edited = editor.copy(editor.withSingleNumber(value))
                assertEquals(name, value, requireNotNull(edited.singleNumber), 0.000001f)
            }
        }

        check(UiBrightnessFilter(), -1f, 0.5f, 1f)
        check(UiContrastFilter(), 0f, 2f, 2f)
        check(UiVibranceFilter(), -5f, 3f, 5f)
        check(UiExposureFilter(), -4f, 1f, 4f)
        check(UiGammaFilter(), 0f, 1f, 2f)
        check(UiHueFilter(), 0f, 90f, 255f)
        check(UiHighlightsShadowsFilter(), 0f, 0.25f, 2f)
        check(UiBleachBypassFilter(), 0f, 1f, 1f)
        check(UiCinematicFilter(), -4f, 1f, 4f)
        check(UiGlowFilter(), 0f, 0.5f, 1f)
        check(UiPosterizeFilter(), 1f, 5f, 40f, roundTo = 0)
        check(UiSolarizeFilter(), 0f, 0.5f, 1f)
        check(UiThresholdFilter(), 0f, 128f, 255f, roundTo = 0)
        check(UiHalftoneFilter(), 0.001f, 0.005f, 0.02f, roundTo = 4)
        check(UiPixelationFilter(), 5f, 25f, 200f)
        check(UiSketchFilter(), 3f, 5f, 9f, roundTo = 0)
        check(UiSobelFilter(), 1f, 1f, 25f, roundTo = 0)
        check(UiEmbossFilter(), 0f, 1f, 4f)
        check(UiAnaglyphFilter(), 0f, 20f, 100f, roundTo = 0)
        check(UiSharpenFilter(), -1f, 1f, 1f)
        check(UiHighPassFilter(), 1f, 10f, 100f)
        check(UiUnsharpFilter(), 0f, 0.5f, 1f)
        check(UiBoxBlurFilter(), 0f, 10f, 100f, roundTo = 0)
    }
}