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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Tunnel.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class TunnelFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 p = screenUV - 0.5;
        float c = cos(radians(angle));
        float s = sin(radians(angle));
        mat2 turn = mat2(c, -s, s, c);
        for (int i = 0; i < 12; ++i) {
            if (float(i) >= depth) break;
            p = turn * (p / pixel) * pixel / 0.78;
            float edge = max(abs(p.x), abs(p.y));
            if (edge >= 0.5) break;
            float blend = 1.0 - smoothstep(0.35, 0.5, edge);
            color = mix(color, sampleScreen(p + 0.5), blend * 0.78);
        }
    """
), VideoFilter.Tunnel {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_tunnel,
            help = R.string.video_filter_help_tunnel
        )

        override val parameters = structuredParameters {
            Value::depth.int(R.string.texture_depth, 5, 1..12)
            Value::angle.int(R.string.angle, 12, -90..90)
        }
    }
}