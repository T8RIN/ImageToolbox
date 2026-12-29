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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.DoG.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class DoGFilter(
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
        vec2 fineStep = pixel * radius;
        vec2 coarseStep = pixel * secondRadius;
        vec3 fine = color;
        vec3 coarse = color;
        for (int i = 0; i < 16; i++) {
            vec2 disk = diskPoint(float(i), 16.0);
            vec2 pos = normalize(disk) * sqrt(-2.0 * log(1.0 - dot(disk, disk)));
            fine += sampleScreen(screenUV + pos * fineStep) + sampleScreen(screenUV - pos * fineStep);
            coarse += sampleScreen(screenUV + pos * coarseStep) + sampleScreen(screenUV - pos * coarseStep);
        }
        fine /= 33.0;
        coarse /= 33.0;
        color = clamp((fine - coarse) * 5.0, 0.0, 1.0);
    """
), VideoFilter.DoG {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.dog, R.string.filter_help_dog)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 1f, 0f..100f)
            Value::secondRadius.float(R.string.second_radius, 2f, 0f..100f)
        }
    }
}