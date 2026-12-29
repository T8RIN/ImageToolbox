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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ColorSpillSuppression.Value
import com.t8rin.opencv_tools.photo_filters.ColorSpillSuppression

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class ColorSpillSuppressionFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value, Value::color to "filterColor"),
    shader = """
        vec3 keyed = filterColor == 0.0 ? color : color.rbg;
        float spill = max(0.0, keyed.g - max(keyed.r, keyed.b) - tolerance);
        keyed.g -= spill * strength;
        keyed.rb += vec2(spill * recovery * strength);
        color = filterColor == 0.0 ? keyed : keyed.rbg;
    """
), VideoFilter.ColorSpillSuppression {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.color_spill_suppression,
            R.string.filter_help_color_spill_suppression
        )

        override val parameters = structuredParameters {
            Value::color.choice(R.string.color, 0, R.string.green, R.string.blue)
            Value::tolerance.float(R.string.tolerance, 0.08f, 0f..0.4f, roundTo = 3)
            Value::recovery.float(R.string.recovery, 0.5f, 0f..1f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}