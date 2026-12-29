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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Feedback.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class FeedbackFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 size = floor(1.0 / pixel + 0.5);
        vec2 center = size * 0.5;
        vec2 delta = floor(screenUV * size) - center;
        vec2 shift = distance * vec2(cos(radians(angle)), -sin(radians(angle)));
        vec3 result = floor(color * 255.0 + 0.5);
        for (int i = 1; i <= 3; ++i) {
            float n = float(i);
            float scale = 1.0 + zoom * n;
            if (scale == 0.0) continue;
            float theta = radians(rotation) * n;
            mat2 inverseRotation = mat2(cos(theta), -sin(theta), sin(theta), cos(theta));
            vec2 point = center + inverseRotation * ((delta - shift * n) / scale);
            vec2 edge = clamp(min(point + 1.0, size - point), 0.0, 1.0);
            float coverage = edge.x * edge.y;
            if (coverage == 0.0) continue;
            vec3 copy = floor(sampleScreen((point + 0.5) * pixel) * coverage * 255.0 + 0.001);
            float alpha = floor(floor(coverage * 255.0) * floor(255.0 / (n + 1.0)) / 255.0);
            result = floor((copy * alpha + result * (255.0 - alpha)) / 255.0);
        }
        color = result / 255.0;
    """
), VideoFilter.Feedback {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.feedback, R.string.filter_help_feedback)

        override val parameters = structuredParameters {
            Value::distance.float(R.string.distance, 10f, -100f..100f, roundTo = 0)
            Value::angle.float(R.string.angle, 0f, -180f..180f, roundTo = 0)
            Value::rotation.float(R.string.rotation, 3f, -180f..180f, roundTo = 0)
            Value::zoom.float(R.string.zoom, 0.05f, -1f..1f)
        }
    }
}