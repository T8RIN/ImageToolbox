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
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.History
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.MotionContour.Value

@FilterDefinition(group = FilterGroups.TEMPORAL)
internal class MotionContourFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    history = History.Source,
    shader = """
        if (hasPrevious) {
            vec3 weights = vec3(0.2126, 0.7152, 0.0722);
            vec2 stepSize = pixel * max(1.0, 0.002 / max(pixel.x, pixel.y));
            vec2 x = vec2(stepSize.x, 0.0), y = vec2(0.0, stepSize.y);
            float dx = dot(sampleAt(uv + x) - sampleAt(uv - x), weights);
            float dy = dot(sampleAt(uv + y) - sampleAt(uv - y), weights);
            float delta = luma - dot(texture2D(previous, uv).rgb, weights);
            float threshold = mix(0.26, 0.005, sensitivity * 0.01);
            float motion = smoothstep(threshold, threshold + 0.08, abs(delta));
            float edge = smoothstep(0.025, 0.18, length(vec2(dx, dy)));
            vec3 ink = delta > 0.0 ? vec3(0.05, 1.0, 1.0) : vec3(1.0, 0.36, 0.08);
            color = mix(color, ink, edge * motion * intensity * 0.01);
        }
    """
), VideoFilter.MotionContour {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_motion_contour,
            help = R.string.video_filter_help_motion_contour
        )

        override val parameters = structuredParameters {
            Value::intensity.int(R.string.intensity, 80, 0..100)
            Value::sensitivity.int(R.string.sensitivity, 55, 0..100)
        }
    }
}