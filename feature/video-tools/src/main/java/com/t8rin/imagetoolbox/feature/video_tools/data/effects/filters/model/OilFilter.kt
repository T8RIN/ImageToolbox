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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Oil.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class OilFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 diskPoint(float index, float count) {
            float angle = index * 2.39996323;
            return vec2(cos(angle), sin(angle)) * sqrt((index + 0.5) / count);
        }
    """,
    shader = """
        mat4 dark = mat4(0.0);
        mat4 light = mat4(0.0);
        float bands = 2.0 + 1.5 * strength;
        for (int tap = 0; tap < 25; tap++) {
            vec2 pos = diskPoint(float(tap), 25.0) * radius;
            vec3 rgb = tap == 0 ? color : sampleScreen(screenUV + pixel * pos);
            float value = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
            float bin = min(floor(value * bands), 7.0);
            vec4 entry = vec4(rgb, 1.0);
            for (int i = 0; i < 4; i++) {
                if (bin == float(i)) dark[i] += entry;
                if (bin == float(i + 4)) light[i] += entry;
            }
        }
        vec4 mode = dark[0];
        for (int i = 0; i < 4; i++) {
            if (dark[i].a > mode.a) mode = dark[i];
            if (light[i].a > mode.a) mode = light[i];
        }
        color = mode.rgb / mode.a;
    """
), VideoFilter.Oil {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.oil, R.string.filter_help_oil)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 4f, 1f..20f, roundTo = 0)
            Value::strength.float(R.string.strength, 1f, 0f..4f, roundTo = 1)
        }
    }
}