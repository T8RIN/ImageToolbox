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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Bokeh.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class BokehFilter(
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
        float sector = 6.2831853 / amount;
        float extent = 0.5 * max(3.0, size);
        for (int i = 0; i < 40; ++i) {
            float phase = mod(float(i) * 2.39996323, sector) - 0.5 * sector;
            vec2 offset = diskPoint(float(i), 40.0) * cos(0.5 * sector) / cos(phase);
            color = max(color, sampleScreen(screenUV + pixel * floor(offset * extent + 0.5)));
        }
    """
), VideoFilter.Bokeh {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.bokeh, R.string.filter_help_bokeh)

        override val parameters = structuredParameters {
            Value::size.float(R.string.just_size, 6f, 1f..150f, roundTo = 0)
            Value::amount.float(R.string.amount, 6f, 3f..40f, roundTo = 0)
        }
    }
}