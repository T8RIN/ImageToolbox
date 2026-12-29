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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Crosshatch.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class CrosshatchFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float light = dot(color, vec3(0.2125, 0.7154, 0.0721));
        float forward = screenUV.x + screenUV.y;
        float backward = screenUV.x - screenUV.y;
        bool line = (light < 1.0 && mod(forward, spacing) <= lineWidth)
                 || (light < 0.75 && mod(backward, spacing) <= lineWidth)
                 || (light < 0.5 && mod(forward - spacing * 0.5, spacing) <= lineWidth)
                 || (light < 0.3 && mod(backward - spacing * 0.5, spacing) <= lineWidth);
        color = line ? vec3(0.0) : vec3(1.0);
    """
), VideoFilter.Crosshatch {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.crosshatch, R.string.filter_help_crosshatch)

        override val parameters = structuredParameters {
            Value::spacing.float(R.string.spacing, 0.01f, 0.001f..0.05f, roundTo = 4)
            Value::lineWidth.float(R.string.line_width, 0.003f, 0.001f..0.02f, roundTo = 4)
        }
    }
}