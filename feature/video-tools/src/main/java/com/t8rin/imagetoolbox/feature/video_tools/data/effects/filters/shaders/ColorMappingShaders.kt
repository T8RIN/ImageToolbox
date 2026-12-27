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

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.RGB::class
)
internal val RGBFilter = VideoShader(
    body = """
        color *= filterColor.rgb;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.ColorOverlay::class
)
internal val ColorOverlayFilter = VideoShader(
    body = """
        color = mix(color, filterColor.rgb, filterColor.a);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.ColorPoster::class
)
internal val ColorPosterFilter = VideoShader(
    body = """
        float spacing = max(1.0, floor(50.0 * strength + 0.5));
        float peak = max(filterColor.r, max(filterColor.g, filterColor.b));
        vec3 tint = peak > 0.0 ? filterColor.rgb / peak : vec3(1.0);
        float projection = dot(color, tint) / dot(tint, tint);
        float nearest = floor((projection * 100.0 - 2.0) / spacing + 0.5);
        vec3 best = color;
        float distance2 = 4.0;
        for (int i = -1; i <= 1; i++) {
            float index = clamp(nearest + float(i), 0.0, floor(96.0 / spacing));
            float value = (2.0 + spacing * index) * 0.01;
            vec3 shade = floor(tint * value * 255.0 + 0.5) / 255.0;
            vec3 delta = shade - color;
            float d = dot(delta, delta);
            if (d < distance2) {
                best = shade;
                distance2 = d;
            }
        }
        color = mix(color, best, filterColor.a);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.TriTone::class
)
internal val TriToneFilter = VideoShader(
    body = """
        color = mix(mix(shadowColor.rgb, midtoneColor.rgb, min(1.0, luma * 2.0)),
                    highlightColor.rgb, max(0.0, luma * 2.0 - 1.0));
    """
)

internal const val SRGB_TRANSFER = """
    vec3 toLinear(vec3 c) {
        return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c));
    }

    vec3 toSrgb(vec3 c) {
        return mix(12.92 * c, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c));
    }
"""

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.FilmNegative::class
)
internal val FilmNegativeFilter = VideoShader(
    functions = SRGB_TRANSFER,
    body = """
        vec3 base = toLinear(filmBase.rgb);
        vec3 transmission = max(toLinear(color), base * exp(-densityRange));
        vec3 density = log(max(base, vec3(0.0001)) / max(transmission, vec3(0.0001)));
        vec3 positive = pow(clamp(density * exp2(exposure) / densityRange, 0.0, 1.0), vec3(contrast));
        positive = mix(positive, smoothstep(vec3(0.0), vec3(1.0), positive), toneCurve);
        color = mix(color, toSrgb(positive), strength);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.ReplaceColor::class
)
internal val ReplaceColorFilter = VideoShader(
    body = """
        float mask = step(distance(color, colorToReplace.rgb), 1.44224957 * tolerance);
        color = mix(color, targetColor.rgb, mask * targetColor.a);
    """
)

internal const val HUE_SHIFT = FIELD_TRANSFORM + """
    vec3 shiftedHue(vec3 color, float offset) {
        float high = max(max(color.r, color.g), color.b);
        float low = min(min(color.r, color.g), color.b);
        float delta = high - low;
        if (delta < 0.00001) return color;
        float hue;
        if (high == color.r) hue = (color.g - color.b) / delta;
        else if (high == color.g) hue = (color.b - color.r) / delta + 2.0;
        else hue = (color.r - color.g) / delta + 4.0;
        hue = hue / 6.0 + offset * intensity + hueOffset;
        vec3 wave = abs(fract(hue + vec3(0.0, 0.6666667, 0.3333333)) * 6.0 - 3.0);
        return high * mix(vec3(1.0), clamp(wave - 1.0, 0.0, 1.0), min(1.0, delta / high * saturation));
    }
"""

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.HueShiftBands::class
)
internal val HueShiftBandsFilter = VideoShader(
    functions = HUE_SHIFT,
    body = """
        color = shiftedHue(color, toField(screenUV).y);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.HueShiftFan::class
)
internal val HueShiftFanFilter = VideoShader(
    functions = HUE_SHIFT,
    body = """
        color = shiftedHue(color, angleOf(toField(screenUV)) / 6.2831853);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.HueShiftTunnel::class
)
internal val HueShiftTunnelFilter = VideoShader(
    functions = HUE_SHIFT,
    body = """
        color = shiftedHue(color, length(toField(screenUV)));
    """
)
