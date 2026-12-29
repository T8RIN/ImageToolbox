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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.AgxToneMapping.Value

@FilterDefinition(group = FilterGroups.LIGHT)
internal class AgxToneMappingFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        mat3 inset = mat3(
            0.84248, 0.04233, 0.04238,
            0.07843, 0.87847, 0.07843,
            0.07922, 0.07917, 0.87914
        );
        mat3 outset = mat3(
             1.19688, -0.05290, -0.05297,
            -0.09802,  1.15190, -0.09804,
            -0.09903, -0.09896,  1.15107
        );
        vec3 x = inset * pow(color, vec3(2.2));
        x = clamp((log2(max(x, vec3(0.00001))) + exposure + 12.47393) / 16.5, 0.0, 1.0);
        vec3 x2 = x * x;
        vec3 x4 = x2 * x2;
        x = 15.5*x4*x2 - 40.14*x4*x + 31.96*x4 - 6.868*x2*x + 0.4298*x2 + 0.1191*x - 0.00232;
        if (look == 1.0) x = pow(max(x * vec3(1.0, 0.9, 0.5), vec3(0.0)), vec3(0.8));
        if (look == 2.0) x = pow(max(x, vec3(0.0)), vec3(1.35));
        float grey = dot(x, vec3(0.2126, 0.7152, 0.0722));
        x = mix(vec3(grey), x, saturation * (look == 2.0 ? 1.4 : 1.0));
        color = mix(color, clamp(outset * x, 0.0, 1.0), strength);
    """
), VideoFilter.AgxToneMapping {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.agx_tone_mapping, R.string.filter_help_agx_tone_mapping)

        override val parameters = structuredParameters {
            Value::exposure.float(R.string.exposure, 0f, -4f..4f)
            Value::look.choice(
                R.string.look, 0,
                R.string.neutral,
                R.string.golden,
                R.string.punchy
            )
            Value::saturation.float(R.string.saturation, 1f, 0f..1.75f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}