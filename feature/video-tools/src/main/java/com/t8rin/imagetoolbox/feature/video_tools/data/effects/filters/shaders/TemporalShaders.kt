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
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val TemporalDenoiseFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_temporal_denoise,
        help = R.string.video_filter_help_temporal_denoise
    ),
    detailTitle = R.string.sensitivity,
    body = """
        if (hasPrevious) {
            vec3 last = texture2D(previous, uv).rgb;
            float motion = smoothstep(0.0, detail * 0.01, length(last - color));
            color = mix(color, last, (1.0 - motion) * amount * 0.01);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.VHS::class
)
internal val VhsFilter = VideoShader(
    animated = true,
    body = """
        float t = seconds + seed;
        float line = floor(gl_FragCoord.y * 0.5);
        float noise = fract(sin(line * 0.91 + floor(t * 24.0)) * 43758.5453) - 0.5;
        float band = smoothstep(0.87, 1.0, sin(uv.y * 18.0 + t * 2.0));
        vec2 shift = vec2((noise + 4.0 * band) * pixel.x * strength * 0.4, 0.0);
        color = sampleAt(uv + shift);
        color.r = sampleAt(uv + shift - vec2(strength * pixel.x, 0.0)).r;
        color += noise * strength * 0.02;
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val EchoFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_echo,
        help = R.string.video_filter_help_echo
    ),
    body = "if (hasPrevious) color = mix(color, texture2D(previous, uv).rgb, amount * 0.01);"
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val MotionTrailsFilter = VideoShader(
    info = FilterInfo(
        title = R.string.motion_trails,
        help = R.string.video_filter_help_motion_trails
    ),
    body = "if (hasPrevious) color = max(color, texture2D(previous, uv).rgb * amount * 0.01);"
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val MotionDifferenceFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_motion_difference,
        help = R.string.video_filter_help_motion_difference
    ),
    body = """
        color = hasPrevious ? abs(color - texture2D(previous, uv).rgb) * amount * 0.01 : vec3(0.0);
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val StrobeFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_strobe,
        help = R.string.video_filter_help_strobe
    ),
    amountTitle = R.string.video_filter_fps,
    body = "if (hasPrevious) color = texture2D(previous, uv).rgb;"
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val ScanlinesFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_scanlines,
        help = R.string.video_filter_help_scanlines
    ),
    detailTitle = R.string.spacing,
    body = """
        float phase = 6.283185 * (gl_FragCoord.y / detail - seconds);
        color *= 1.0 - (0.5 + 0.5 * sin(phase)) * amount * 0.01;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.Glitch::class
)
internal val GlitchFilter = VideoShader(
    animated = true,
    body = """
        float t = floor(seconds * 10.0) + seed;
        float row = floor(screenUV.y * (4.0 + repeatCount * 2.0));
        float noise = fract(sin(dot(vec2(row, t), vec2(12.9898,78.233))) * 43758.5453);
        vec2 shift = vec2((noise - 0.5) * step(exp(-0.04 * repeatCount), noise) * amount * 0.002, 0.0);
        color = sampleAt(uv + shift);
        color.r = sampleAt(uv + shift + vec2(amount * pixel.x * 0.1 * (1.0 - exp(-repeatCount)), 0.0)).r;
    """
)
