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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.TiltShift.Value
import kotlin.math.roundToInt

@FilterDefinition(group = FilterGroups.BLUR)
internal class TiltShiftFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.TiltShift {

    override val multiPass get() = true

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = blurShader(
        declarations = """
            uniform vec2 blurCenter;
            uniform float holeRadius;
        """,
        kernel = SEPARABLE_BLUR + """
            float distanceToCenter = length((uv - blurCenter) / pixel) * max(pixel.x, pixel.y);
            color = mix(src.rgb, color, smoothstep(holeRadius, holeRadius + 0.2, distanceToCenter));
        """
    )

    override fun VideoGpuImageFilter.configure() {
        bindBlurKernel(
            radius = value.blurRadius.roundToInt().toFloat(),
            sigma = value.sigma
        )
        bindBlurCenter(value.anchorX, value.anchorY)
        set(
            name = "holeRadius",
            value = value.holeRadius
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.tilt_shift, R.string.filter_help_tilt_shift)

        override val parameters = structuredParameters {
            Value::blurRadius.float(R.string.blur_radius, 25f, 1f..100f, roundTo = 0)
            Value::sigma.float(R.string.sigma, 10f, 1f..50f)
            Value::anchorX.float(R.string.center_x, 0.5f, 0f..1f)
            Value::anchorY.float(R.string.center_y, 0.5f, 0f..1f)
            Value::holeRadius.float(R.string.radius, 0.2f, 0f..1f)
        }
    }
}