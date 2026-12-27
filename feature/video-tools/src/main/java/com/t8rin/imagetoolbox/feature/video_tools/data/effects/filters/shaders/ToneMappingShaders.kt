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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader

internal const val ACES_HILL = """
    vec3 acesHill(vec3 linearRgb) {
        mat3 inputMatrix = mat3(
            0.59719, 0.07600, 0.02840,
            0.35458, 0.90834, 0.13383,
            0.04823, 0.01566, 0.83777
        );
        mat3 outputMatrix = mat3(
             1.60475, -0.10208, -0.00327,
            -0.53108,  1.10813, -0.07276,
            -0.07367, -0.00605,  1.07602
        );
        vec3 x = inputMatrix * linearRgb;
        vec3 fitted = (x * (x + 0.0245786) - 0.000090537) / (x * (0.983729 * x + 0.4329510) + 0.238081);
        return outputMatrix * fitted;
    }
"""

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.AcesHillToneMapping::class
)
internal val AcesHillToneMappingFilter = VideoShader(
    functions = ACES_HILL,
    body = """
        vec3 mapped = acesHill(pow(color, vec3(2.2)) * exp2(exposure));
        color = pow(clamp(mapped, 0.0, 1.0), vec3(1.0 / 2.2));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.HableFilmicToneMapping::class
)
internal val HableFilmicToneMappingFilter = VideoShader(
    functions = SRGB_TRANSFER,
    body = """
        vec3 x = toLinear(color) * exp2(exposure - 1.0);
        vec3 curve = (x * (0.15 * x + 0.05) + 0.004) / (x * (0.15 * x + 0.5) + 0.06) - 1.0 / 15.0;
        color = toSrgb(max(curve, vec3(0.0)));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.HejlBurgessToneMapping::class
)
internal val HejlBurgessToneMappingFilter = VideoShader(
    body = """
        vec3 x = max(vec3(0.0), pow(color, vec3(2.2)) * exposure - 0.004);
        color = (x * (6.2 * x + 0.5)) / (x * (6.2 * x + 1.7) + 0.06);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.LogarithmicToneMapping::class
)
internal val LogarithmicToneMappingFilter = VideoShader(
    body = """
        if (exposure > 0.0 && luma > 0.0) {
            color *= log(1.0 + exposure * luma) / (luma * log(1.0 + exposure));
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Uchimura::class
)
internal val UchimuraFilter = VideoShader(
    body = """
        vec3 x = pow(color, vec3(2.2)) * exposure;
        vec3 toe = 0.22 * pow(x / 0.22, vec3(1.33));
        vec3 shoulder = 1.0 - 0.468 * exp((0.532 - x) / 0.468);
        vec3 blended = mix(toe, x, smoothstep(vec3(0.0), vec3(0.22), x));
        color = pow(mix(blended, shoulder, step(0.532, x)), vec3(1.0 / 2.2));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.AgxToneMapping::class
)
internal val AgxToneMappingFilter = VideoShader(
    body = """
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
)
