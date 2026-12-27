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

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.FilmHalation::class
)
internal val FilmHalationFilter = VideoShader(
    body = """
        vec2 stepSize = pixel * (radius / (1024.0 * min(pixel.x, pixel.y)));
        vec2 direction = vec2(1.0, 0.0);
        vec2 halo = vec2(0.0), weights = vec2(0.0);
        for (int i = 0; i < 32; i++) {
            float r = (float(i) + 0.5) / 12.0;
            vec3 sampleColor = sampleScreen(screenUV + direction * stepSize * r);
            float value = pow(max(max(sampleColor.r, sampleColor.g), sampleColor.b), 2.2);
            vec2 weight = r * exp(-0.5 * r * r * vec2(1.0, 1.0 / (0.43 * 0.43)));
            halo += weight * value * smoothstep(threshold - knee, threshold + knee, value);
            weights += weight;
            direction = mat2(-0.737369, 0.675490, -0.675490, -0.737369) * direction;
        }
        halo /= weights;
        vec3 tint = vec3(1.0, 0.55 - warmth * 0.35, 0.3 - warmth * 0.28);
        vec3 linear = pow(max(color, 0.0), vec3(2.2));
        linear += halo.xyy * tint * intensity * max(1.0 - linear * 0.83, 0.0);
        color = pow(linear, vec3(1.0 / 2.2));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.AnamorphicStreaks::class
)
internal val AnamorphicStreaksFilter = VideoShader(
    body = """
        vec2 direction = vec2(cos(radians(angle)), sin(radians(angle)));
        vec2 normal = vec2(-direction.y, direction.x);
        vec2 unit = pixel / (1024.0 * min(pixel.x, pixel.y));
        float decay = 1.0 - exp(-falloff);
        float light = 0.0;
        for (int i = 0; i < 16; i++) {
            float t = (float(i) + 0.5) / 16.0;
            float along = -log(1.0 - t * decay) * streakLength / falloff;
            float across = fract(t * 7.0) - 0.5;
            float spread = across * (2.4 + 5.0 * across * across) * width;
            vec2 delta = unit * (direction * along + normal * spread);
            vec3 a = sampleScreen(screenUV + delta);
            vec3 b = sampleScreen(screenUV - delta);
            vec2 peaks = max(max(vec2(a.r, b.r), vec2(a.g, b.g)), vec2(a.b, b.b));
            peaks = pow(peaks, vec2(2.2));
            light += dot(peaks, smoothstep(threshold - 0.15, threshold + 0.15, peaks));
        }
        vec3 linear = pow(max(color, 0.0), vec3(2.2));
        linear += vec3(0.33, 0.67, 1.0) * (light * intensity / 32.0);
        color = pow(linear, vec3(1.0 / 2.2));
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val FilmBurnFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_film_burn,
        help = R.string.video_filter_help_film_burn
    ),
    amountTitle = R.string.intensity,
    detailTitle = R.string.gmic_param_width,
    animated = true,
    body = """
        float t = seconds * 1.4;
        float y = screenUV.y;
        float width = detail * 0.01 * (0.82 + 0.18 * sin(t + y * 4.0));
        float left = screenUV.x + 0.06 * sin(5.0 * y + t) + 0.12 * cos(1.7 * t);
        float right = 1.0 - screenUV.x + 0.04 * sin(8.0 * y - t) - 0.08 * cos(t);
        float leak = exp(-max(left, 0.0) * 3.0 / width) * (0.8 + 0.5 * sin(t));
        leak += exp(-max(right, 0.0) * 4.0 / width) * (0.9 + 0.6 * cos(t * 1.3));
        vec3 glow = vec3(1.8, 0.6 * leak, 0.22 * leak * leak) * leak;
        color += (1.0 - color) * (1.0 - exp(-glow * amount * 0.02));
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val GateWeaveFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_gate_weave,
        help = R.string.video_filter_help_gate_weave
    ),
    amountTitle = R.string.amplitude,
    detailTitle = R.string.frequency,
    animated = true,
    body = """
        float t = floor(seconds * detail) + 1.0;
        vec3 jitter = fract(sin(t * vec3(12.9898, 72.19, 96.31)) * 43758.5453) - 0.5;
        vec2 point = (screenUV - 0.5) / pixel;
        point += vec2(-point.y, point.x) * jitter.z * amount * 0.0002;
        vec2 shift = jitter.xy + vec2(0.4 * sin(seconds * 3.0), 0.6 * cos(seconds * 1.7));
        vec2 coord = point * pixel + 0.5 + shift * amount * 0.00013;
        color = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val FilmScratchesFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_film_scratches,
        help = R.string.video_filter_help_film_scratches
    ),
    amountTitle = R.string.opacity,
    detailTitle = R.string.density,
    animated = true,
    body = """
        float frame = floor(seconds * 18.0);
        float x = screenUV.x * (2.0 + detail * 0.12);
        float lane = floor(x);
        float phase = fract(sin(lane * 22.27 + floor(frame * 0.12)) * 951.135);
        float offset = phase * 0.8 + 0.1 + 0.016 * sin(frame + 7.0 * lane);
        float line = abs(fract(x) - offset) / (2.0 + detail * 0.12);
        float scratch = 1.0 - smoothstep(0.0, max(pixel.x, 0.0013), line);
        scratch *= smoothstep(-0.4, 0.3, sin(screenUV.y * 4.0 + lane * 5.0 + frame * 0.3));
        vec2 grid = screenUV / pixel * max(pixel.x, pixel.y) * 76.0;
        float dust = fract(sin(dot(floor(grid), vec2(22.71, 89.83)) + frame) * 43758.5453);
        float speck = (1.0 - smoothstep(0.0, 0.15, length(fract(grid) - 0.5))) * step(1.0 - detail * 0.0002, dust);
        float target = phase > 0.35 ? 1.0 : 0.0;
        color = mix(color, vec3(target), max(scratch * 0.62, speck) * amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val SilverScreenFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_silver_screen,
        help = R.string.video_filter_help_silver_screen
    ),
    detailTitle = R.string.balance,
    body = """
        vec3 warm = vec3(0.55, 0.39, 0.06);
        vec3 cool = vec3(0.1, 0.42, 0.48);
        float gray = dot(color, mix(cool, warm, 0.5 + detail * 0.005));
        float printTone = mix(gray, smoothstep(0.04, 0.96, gray), 0.68);
        color = mix(color, vec3(printTone), amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val DayForNightFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_day_for_night,
        help = R.string.video_filter_help_day_for_night
    ),
    detailTitle = R.string.highlights,
    body = """
        float sky = smoothstep(0.25, 0.85, luma) * smoothstep(-0.12, 0.16, color.b - color.r);
        float lights = smoothstep(0.68, 1.0, max(color.r, luma)) * detail * 0.01;
        vec3 moonlight = mix(vec3(luma), color, 0.34) * vec3(0.30, 0.45, 0.65);
        moonlight *= (0.72 + luma * 0.28) * (1.0 - 0.55 * sky);
        color = mix(color, mix(moonlight, color, lights * (1.0 - sky)), amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val FadedPrintFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_faded_print,
        help = R.string.video_filter_help_faded_print
    ),
    detailTitle = R.string.warmth,
    body = """
        vec3 faded = mix(vec3(luma), color, 0.68);
        vec3 black = mix(vec3(0.10, 0.12, 0.16), vec3(0.17, 0.13, 0.10), detail * 0.01);
        vec3 white = mix(vec3(0.88, 0.92, 0.98), vec3(1.0, 0.88, 0.71), detail * 0.01);
        faded = mix(black, white, 1.0 - pow(max(1.0 - faded, 0.0), vec3(1.18)));
        color = mix(color, faded, amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val CrossProcessFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_cross_process,
        help = R.string.video_filter_help_cross_process
    ),
    detailTitle = R.string.tint,
    body = """
        vec3 curves;
        curves.r = smoothstep(0.07, 0.91, color.r);
        curves.g = mix(color.g, smoothstep(0.0, 0.81, color.g), 0.65);
        curves.b = 0.16 + color.b * 0.68;
        curves += vec3(0.65, -0.5, 0.4) * luma * (1.0 - luma) * detail * 0.01;
        color = mix(color, clamp(curves, 0.0, 1.0), amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val TwoStripFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_two_strip,
        help = R.string.video_filter_help_two_strip
    ),
    detailTitle = R.string.balance,
    body = """
        float red = dot(color, vec3(0.9, 0.1, 0.0));
        float cyan = mix(color.b, color.g, detail * 0.01);
        vec3 dyes = vec3(red, 0.2 * red + 0.8 * cyan, cyan);
        dyes = mix(dyes, smoothstep(vec3(0.0), vec3(1.0), dyes), 0.45);
        color = mix(color, dyes, amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val SplitDiopterFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_split_diopter,
        help = R.string.video_filter_help_split_diopter
    ),
    amountTitle = R.string.blur_radius,
    detailTitle = R.string.position,
    body = """
        float distanceToSeam = abs(screenUV.x - detail * 0.01);
        float edge = 1.0 - smoothstep(0.0, 0.11, distanceToSeam);
        if (edge > 0.0) {
            vec2 radius = pixel * (amount * edge / (1024.0 * min(pixel.x, pixel.y)));
            vec2 direction = vec2(1.0, 0.0);
            vec3 blurred = vec3(0.0);
            for (int i = 0; i < 24; i++) {
                float r = sqrt((float(i) + 0.5) / 24.0);
                blurred += sampleScreen(screenUV + radius * direction * r);
                direction = mat2(-0.737369, 0.675490, -0.675490, -0.737369) * direction;
            }
            color = mix(color, blurred / 24.0, edge);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val CinemaScopeFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_cinema_scope,
        help = R.string.video_filter_help_cinema_scope
    ),
    amountTitle = R.string.gmic_param_height,
    detailTitle = R.string.opacity,
    body = """
        float edge = min(screenUV.y, 1.0 - screenUV.y);
        float bar = clamp((amount * 0.01 - edge) / pixel.y + 0.5, 0.0, 1.0);
        color *= 1.0 - bar * detail * 0.01;
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val InfraredFilmFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_infrared_film,
        help = R.string.video_filter_help_infrared_film
    ),
    detailTitle = R.string.brightness,
    body = """
        float foliage = max(color.g - 0.5 * (color.r + color.b), 0.0);
        float sky = max(color.b - color.r, 0.0);
        vec3 infrared = vec3(color.g + foliage * (0.8 + detail * 0.04), color.r, color.g - foliage);
        infrared *= 1.0 - sky * 0.55;
        color = mix(color, clamp(infrared, 0.0, 1.0), amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val LensGhostsFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_lens_ghosts,
        help = R.string.video_filter_help_lens_ghosts
    ),
    amountTitle = R.string.intensity,
    detailTitle = R.string.threshold,
    body = """
        vec2 p = screenUV - 0.5;
        vec3 flare = vec3(0.0);
        float limit = detail * 0.01;
        for (int i = 0; i < 6; i++) {
            float stepIndex = float(i);
            vec2 point = -p * (0.45 + stepIndex * 0.31);
            float fade = 1.0 - smoothstep(0.32, 0.5, max(abs(point.x), abs(point.y)));
            vec3 reflection = sampleScreen(0.5 + point);
            float light = dot(reflection, vec3(0.2126, 0.7152, 0.0722));
            vec3 tint = 0.64 + 0.36 * cos(stepIndex * 2.3 + vec3(0.0, 2.1, 4.2));
            flare += reflection * tint * fade * smoothstep(limit, limit + 0.18, light);
        }
        color += (1.0 - color) * (1.0 - exp(-flare * amount * 0.004));
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val IrisMaskFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_iris_mask,
        help = R.string.video_filter_help_iris_mask
    ),
    amountTitle = R.string.radius,
    detailTitle = R.string.softness,
    body = """
        float r = 2.0 * length((screenUV - 0.5) / pixel);
        float radius = amount * 0.01 * length(1.0 / pixel);
        float feather = max(1.0, detail * 0.01 * radius);
        color *= 1.0 - smoothstep(radius - feather, radius + 1.0, r);
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val FilmPerforationFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_film_perforation,
        help = R.string.video_filter_help_film_perforation
    ),
    amountTitle = R.string.gmic_param_width,
    detailTitle = R.string.procedural_count,
    body = """
        vec2 size = 1.0 / pixel;
        float border = amount * 0.01 * size.x;
        float pitch = size.y / detail;
        float edge = min(screenUV.x, 1.0 - screenUV.x) * size.x;
        vec2 p = vec2(edge - border * 0.5, (fract(screenUV.y * detail) - 0.5) * pitch);
        vec2 hole = vec2(min(border * 0.32, pitch * 0.36), min(border * 0.245, pitch * 0.275));
        float radius = hole.y * 0.27;
        vec2 d = abs(p) - hole + radius;
        float distanceToHole = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - radius;
        vec3 film = mix(vec3(0.055, 0.042, 0.032), vec3(0.99, 0.95, 0.85), clamp(0.5 - distanceToHole, 0.0, 1.0));
        color = mix(color, film, clamp(border - edge + 0.5, 0.0, 1.0));
    """
)