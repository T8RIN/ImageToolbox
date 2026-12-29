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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.HopePoster.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class HopePosterFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 blurStep = pixel * smoothness / (1024.0 * min(pixel.x, pixel.y));
        vec2 dx = vec2(blurStep.x, 0.0);
        vec2 dy = vec2(0.0, blurStep.y);
        vec3 softened = 4.0 * color;
        softened += 2.0 * (sampleAt(uv + dx) + sampleAt(uv - dx) + sampleAt(uv + dy) + sampleAt(uv - dy));
        softened += sampleAt(uv + dx + dy) + sampleAt(uv + dx - dy);
        softened += sampleAt(uv - dx + dy) + sampleAt(uv - dx - dy);
        softened *= 0.0625;
        float tone = pow(dot(softened, vec3(0.2126, 0.7152, 0.0722)), pow(10.0, -gamma));
        float level = floor(tone * 7.0);
        if (level == 5.0) level = 6.0 - 2.0 * mod(floor(screenUV.y / pixel.y), 2.0);
        if (level < 2.0) color = vec3(0.0, 32.0, 47.0) / 255.0;
        else if (level < 4.0) color = vec3(209.0, 1.0, 23.0) / 255.0;
        else if (level < 6.0) color = vec3(90.0, 141.0, 145.0) / 255.0;
        else color = vec3(253.0, 221.0, 138.0) / 255.0;
    """
), VideoFilter.HopePoster {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_hope_poster,
            help = R.string.filter_help_gmic_filter_hope_poster
        )

        override val parameters = structuredParameters {
            Value::gamma.int(R.string.gamma, 0, -3..3)
            Value::smoothness.int(R.string.gmic_param_smoothness, 3, 0..20)
        }
    }
}