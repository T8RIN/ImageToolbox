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

import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ReplaceColor.Value

@FilterDefinition(group = FilterGroups.COLOR)
internal class ReplaceColorFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float mask = step(distance(color, colorToReplace.rgb), 1.44224957 * tolerance);
        color = mix(color, targetColor.rgb, mask * targetColor.a);
    """
), VideoFilter.ReplaceColor {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.replace_color, R.string.filter_help_replace_color)

        override val parameters = structuredParameters {
            Value::tolerance.float(R.string.tolerance, 0f, 0f..1f)
            Value::colorToReplace.color(
                R.string.color_to_replace,
                ColorModel(0xFF000000.toInt()),
                allowAlpha = true
            )
            Value::targetColor.color(
                R.string.target_color,
                ColorModel(0xFFFFFFFF.toInt()),
                allowAlpha = true
            )
        }
    }
}