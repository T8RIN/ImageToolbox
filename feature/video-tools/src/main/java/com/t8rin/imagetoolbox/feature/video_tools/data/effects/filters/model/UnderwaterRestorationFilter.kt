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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.UnderwaterRestoration.Value
import com.t8rin.opencv_tools.photo_filters.UnderwaterRestoration

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class UnderwaterRestorationFilter(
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
        float prior = min(1.0 - color.r, min(color.g, color.b));
        vec3 average = color;
        for (int i = 0; i < 24; ++i) {
            vec3 tap = sampleScreen(screenUV + radius * pixel * diskPoint(float(i), 24.0));
            prior = min(prior, min(1.0 - tap.r, min(tap.g, tap.b)));
            average += tap;
        }
        average /= 25.0;
        vec3 restored = color;
        restored.r += redRecovery * max(0.0, average.g - average.r) * color.g * (1.0 - color.r);
        vec3 water = vec3(average.r, max(0.65, average.g), max(0.8, average.b));
        restored = water + (restored - water) / max(0.22, 1.0 - restoration * prior);
        color = mix(color, clamp(restored, 0.0, 1.0), strength);
    """
), VideoFilter.UnderwaterRestoration {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.underwater_restoration,
            R.string.filter_help_underwater_restoration
        )

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 15f, 3f..60f)
            Value::restoration.float(R.string.restoration, 0.8f, 0f..1f)
            Value::redRecovery.float(R.string.red_recovery, 0.7f, 0f..1f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}