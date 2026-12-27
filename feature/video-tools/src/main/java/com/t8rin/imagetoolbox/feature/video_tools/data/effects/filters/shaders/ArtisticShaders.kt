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

private const val PAPER_TEXTURE = """
    vec3 grain = fract((floor(screenUV.xyx / pixel.xyx) + grainSeed) * vec3(0.1031, 0.1030, 0.0973));
    grain += dot(grain, grain.yzx + 33.33);
    float fiber = fract((grain.x + grain.y) * grain.z) - 0.5;
"""

private const val SOFTEN = """
    vec2 dx = vec2(blurStep.x, 0.0);
    vec2 dy = vec2(0.0, blurStep.y);
    vec3 softened = 4.0 * color;
    softened += 2.0 * (sampleAt(uv + dx) + sampleAt(uv - dx) + sampleAt(uv + dy) + sampleAt(uv - dy));
    softened += sampleAt(uv + dx + dy) + sampleAt(uv + dx - dy);
    softened += sampleAt(uv - dx + dy) + sampleAt(uv - dx - dy);
    softened *= 0.0625;
"""

private const val INK_EDGES = """
    vec3 gx = sampleAt(uv + vec2(line.x, 0.0)) - sampleAt(uv - vec2(line.x, 0.0));
    vec3 gy = sampleAt(uv + vec2(0.0, line.y)) - sampleAt(uv - vec2(0.0, line.y));
    float edge = sqrt(dot(gx * gx + gy * gy, vec3(0.2126, 0.7152, 0.0722)));
"""

@VideoFilterDefinition(
    group = FilterGroups.ARTISTIC,
    filter = Filter.Oil::class
)
internal val OilFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        mat4 dark = mat4(0.0);
        mat4 light = mat4(0.0);
        float bands = 2.0 + 1.5 * strength;
        for (int tap = 0; tap < 25; tap++) {
            vec2 pos = diskPoint(float(tap), 25.0) * radius;
            vec3 rgb = tap == 0 ? color : sampleScreen(screenUV + pixel * pos);
            float value = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
            float bin = min(floor(value * bands), 7.0);
            vec4 entry = vec4(rgb, 1.0);
            for (int i = 0; i < 4; i++) {
                if (bin == float(i)) dark[i] += entry;
                if (bin == float(i + 4)) light[i] += entry;
            }
        }
        vec4 mode = dark[0];
        for (int i = 0; i < 4; i++) {
            if (dark[i].a > mode.a) mode = dark[i];
            if (light[i].a > mode.a) mode = light[i];
        }
        color = mode.rgb / mode.a;
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val CharcoalFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_charcoal,
        help = R.string.video_filter_help_charcoal
    ),
    amountTitle = R.string.gmic_param_granularity,
    detailTitle = R.string.gmic_param_lowlight_crossover,
    body = """
        float grainSeed = 0.0;
        $PAPER_TEXTURE
        vec2 blurStep = pixel / (384.0 * min(pixel.x, pixel.y));
        $SOFTEN
        float stroke = max(0.0, dot(softened, vec3(0.2126, 0.7152, 0.0722)) - luma);
        float tone = smoothstep(detail / 255.0, 1.001, luma - 2.8 * stroke);
        float chalk = clamp(tone + fiber * sqrt(amount / 800.0) * (0.35 + 2.0 * tone * (1.0 - tone)), 0.0, 1.0);
        color = mix(vec3(0.07, 0.065, 0.06), vec3(0.98, 0.97, 0.93), chalk);
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val GraphicNovelFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_graphic_novel,
        help = R.string.video_filter_help_graphic_novel
    ),
    amountTitle = R.string.gmic_param_edge_thickness,
    detailTitle = R.string.gmic_param_posterization,
    body = """
        vec2 line = pixel * amount / (1024.0 * min(pixel.x, pixel.y));
        $INK_EDGES
        vec2 blurStep = pixel / (780.0 * min(pixel.x, pixel.y));
        $SOFTEN
        vec3 paint = clamp(mix(vec3(luma), softened, 1.35), 0.0, 1.0);
        if (detail > 0.0) paint = floor(paint * detail + 0.5) / detail;
        vec2 point = screenUV * (min(pixel.x, pixel.y) / pixel) * 160.0;
        vec2 dotCell = fract(vec2(point.x - point.y, point.x + point.y)) - 0.5;
        float dots = 1.0 - smoothstep(0.18, 0.32, length(dotCell));
        float outline = smoothstep(0.09, 0.20, edge);
        float shade = (1.0 - smoothstep(0.18, 0.6, luma)) * dots * 0.7;
        color = mix(paint, vec3(0.045, 0.035, 0.065), max(outline, shade));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ARTISTIC,
    filter = Filter.Xdog::class
)
internal val XdogFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec2 fineStep = pixel * sigma / (1024.0 * min(pixel.x, pixel.y));
        vec2 coarseStep = fineStep * ratio;
        $GAUSSIAN_PAIR
        float response = dot(fine + weight * (fine - coarse), vec3(0.2126, 0.7152, 0.0722));
        float density = 2.0 / (1.0 + exp(clamp(2.0 * sharpness * (threshold - response), 0.0, 40.0)));
        color = mix(color, mix(ink.rgb, paper.rgb, density), strength);
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val EngraveFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_engrave,
        help = R.string.video_filter_help_engrave
    ),
    amountTitle = R.string.density,
    detailTitle = R.string.texture_edges,
    body = """
        vec2 line = pixel / (900.0 * min(pixel.x, pixel.y));
        $INK_EDGES
        vec2 point = screenUV * (min(pixel.x, pixel.y) / pixel);
        float phase = dot(point, vec2(0.42, 0.9075)) * amount * 3.0 + 0.9 * luma;
        float groove = abs(2.0 * fract(phase) - 1.0);
        float width = min(0.48, 0.02 + 3.0 * amount * min(pixel.x, pixel.y));
        float ink = smoothstep(luma - width, luma + width, groove);
        float shade = clamp(mix(1.0 - luma, ink, 0.86) + edge * detail * 0.36, 0.0, 1.0);
        vec3 paper = mix(vec3(1.0, 0.962, 0.85), color, 0.24);
        color = mix(paper, vec3(0.085, 0.058, 0.042), shade);
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val HopePosterFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_hope_poster,
        help = R.string.filter_help_gmic_filter_hope_poster
    ),
    amountTitle = R.string.gamma,
    detailTitle = R.string.gmic_param_smoothness,
    body = """
        vec2 blurStep = pixel * detail / (1024.0 * min(pixel.x, pixel.y));
        $SOFTEN
        float tone = pow(dot(softened, vec3(0.2126, 0.7152, 0.0722)), pow(10.0, -amount));
        float level = floor(tone * 7.0);
        if (level == 5.0) level = 6.0 - 2.0 * mod(floor(screenUV.y / pixel.y), 2.0);
        if (level < 2.0) color = vec3(0.0, 32.0, 47.0) / 255.0;
        else if (level < 4.0) color = vec3(209.0, 1.0, 23.0) / 255.0;
        else if (level < 6.0) color = vec3(90.0, 141.0, 145.0) / 255.0;
        else color = vec3(253.0, 221.0, 138.0) / 255.0;
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val InkWashFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_ink_wash,
        help = R.string.video_filter_help_ink_wash
    ),
    amountTitle = R.string.gmic_param_local_normalization_size,
    detailTitle = R.string.gmic_param_edge_protection,
    body = """
        vec2 stride = pixel * amount / (2048.0 * min(pixel.x, pixel.y));
        float total = 0.0;
        float tone = 0.0;
        float darkness = 0.0;
        for (int y = -2; y <= 2; y++) {
            for (int x = -2; x <= 2; x++) {
                vec2 pos = vec2(float(x), float(y));
                vec3 rgb = sampleAt(uv + pos * stride);
                float value = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
                float delta = value - luma;
                float weight = exp(-0.21 * dot(pos, pos) - detail * delta * delta);
                total += weight;
                tone += weight * value;
                darkness += max(0.0, delta);
            }
        }
        float grainSeed = 19.0;
        $PAPER_TEXTURE
        float shade = clamp(tone / total - darkness * 0.075 + 0.038 * fiber, 0.0, 1.0);
        color = mix(vec3(0.02, 0.032, 0.04), vec3(0.986, 0.971, 0.917), sqrt(shade));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ARTISTIC,
    filter = Filter.Risograph::class
)
internal val RisographFilter = VideoShader(
    body = """
        float grainSeed = seed;
        $PAPER_TEXTURE
        vec2 point = screenUV / pixel;
        vec2 shift = vec2(0.866025, 0.5) * misregistration * 0.5;
        vec3 first = sampleScreen(screenUV - pixel * shift);
        vec3 second = sampleScreen(screenUV + pixel * shift);
        vec3 blue = vec3(0.07, 0.29, 0.81);
        vec3 pink = vec3(0.98, 0.16, 0.49);
        vec3 green = vec3(0.035, 0.61, 0.45);
        vec3 inkA = inks < 1.5 ? blue : green;
        vec3 inkB = inks < 0.5 || inks > 1.5 ? pink : green;
        float densityA = 1.0 - dot(first, inks < 0.5 ? vec3(0.77, 0.18, 0.05) :
            inks < 1.5 ? vec3(0.20, 0.75, 0.05) : vec3(0.87, 0.07, 0.06));
        float densityB = 1.0 - dot(second, inks < 0.5 ? vec3(0.08, 0.62, 0.30) :
            inks < 1.5 ? vec3(0.32, 0.08, 0.60) : vec3(0.06, 0.84, 0.10));
        vec2 tones = vec2(densityA, densityB);
        tones += dotGain * tones * (1.0 - tones);
        vec2 a = mat2(0.966, 0.259, -0.259, 0.966) * (point - shift);
        vec2 b = mat2(0.7071, 0.7071, -0.7071, 0.7071) * (point + shift);
        vec4 dots = cos(vec4(a, b) * (6.2831853 / spacing));
        vec2 screen = 0.5 + 0.25 * (dots.xz + dots.yw);
        vec2 coverage = smoothstep(screen - 0.6 / spacing, screen + 0.6 / spacing, tones);
        coverage = mix(coverage, tones, 0.32);
        vec3 printed = mix(vec3(1.0), inkA, coverage.x) * mix(vec3(1.0), inkB, coverage.y);
        printed *= vec3(0.995, 0.972, 0.901) + 0.22 * fiber * paperGrain;
        color = mix(color, printed, strength);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ARTISTIC,
    filter = Filter.CmykPress::class
)
internal val CmykPressFilter = VideoShader(
    body = """
        float grainSeed = seed;
        $PAPER_TEXTURE
        vec2 point = screenUV / pixel;
        vec4 shiftX = misregistration * vec4(1.0, -0.5, -0.5, 0.0);
        vec4 shiftY = misregistration * vec4(0.0, 0.866, -0.866, 0.0);
        vec3 c = sampleScreen(screenUV - pixel * vec2(shiftX.x, shiftY.x));
        vec3 m = sampleScreen(screenUV - pixel * vec2(shiftX.y, shiftY.y));
        vec3 y = sampleScreen(screenUV - pixel * vec2(shiftX.z, shiftY.z));
        vec4 black = 1.0 - max(max(vec4(c.r, m.r, y.r, color.r), vec4(c.g, m.g, y.g, color.g)),
            vec4(c.b, m.b, y.b, color.b));
        black *= blackGeneration;
        vec3 cmy = (1.0 - vec3(c.r, m.g, y.b) - black.rgb) / max(1.0 - black.rgb, vec3(0.0001));
        float total = dot(cmy, vec3(1.0));
        cmy *= clamp((inkLimit - black.a) / max(0.0001, total), 0.0, 1.0);
        vec4 ink = vec4(cmy, min(black.a, inkLimit));
        ink += dotGain * ink * (1.0 - ink);
        vec4 cosine = vec4(0.965926, 0.258819, 1.0, 0.707107);
        vec4 sine = vec4(0.258819, 0.965926, 0.0, 0.707107);
        vec4 px = (point.x - shiftX) * (6.2831853 / spacing);
        vec4 py = (point.y - shiftY) * (6.2831853 / spacing);
        vec4 grid = 0.5 + 0.25 * (cos(px * cosine - py * sine) + cos(px * sine + py * cosine));
        vec4 dots = smoothstep(grid - 0.6 / spacing, grid + 0.6 / spacing, ink);
        vec4 coverage = mix(dots, ink, 0.28);
        vec3 printed = (1.0 - coverage.rgb) * (1.0 - coverage.a);
        printed = printed * 0.947 + 0.038 + 0.22 * fiber * paperGrain;
        color = mix(color, printed, strength);
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val PosterEdgesFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_poster_edges,
        help = R.string.video_filter_help_poster_edges
    ),
    amountTitle = R.string.threshold,
    detailTitle = R.string.levels,
    body = """
        vec2 line = pixel / (860.0 * min(pixel.x, pixel.y));
        $INK_EDGES
        float limit = amount * amount * 0.00004;
        float contour = smoothstep(limit, limit + 0.08, edge);
        vec3 stepped = color * max(detail, 1.0);
        vec3 bands = floor(stepped) + smoothstep(0.42, 0.58, fract(stepped));
        vec3 paint = detail > 0.0 ? bands / max(detail, 1.0) : color;
        color = paint * (1.0 - 0.75 * contour);
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val CutoutFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_cutout,
        help = R.string.video_filter_help_cutout
    ),
    amountTitle = R.string.levels,
    detailTitle = R.string.gmic_param_edge_simplicity,
    body = """
        vec2 stride = pixel * detail / (2560.0 * min(pixel.x, pixel.y));
        vec3 paint = vec3(0.0);
        float total = 0.0;
        for (int y = -2; y <= 2; y++) {
            for (int x = -2; x <= 2; x++) {
                vec3 rgb = sampleAt(uv + vec2(float(x), float(y)) * stride);
                vec3 delta = rgb - color;
                float weight = 1.0 / (1.0 + 12.0 * dot(delta, delta));
                paint += weight * rgb;
                total += weight;
            }
        }
        paint /= total;
        float tone = dot(paint, vec3(0.2126, 0.7152, 0.0722));
        float layer = (floor(min(0.9999, tone) * amount) + 0.5) / amount;
        vec3 tint = floor((paint - tone) * amount + 0.5) / amount;
        color = layer + tint;
    """
)

@VideoFilterDefinition(group = FilterGroups.ARTISTIC)
internal val PencilPortraitFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_pencil_portrait,
        help = R.string.video_filter_help_pencil_portrait
    ),
    amountTitle = R.string.gmic_param_stroke_length,
    detailTitle = R.string.angle,
    body = """
        float angle = radians(detail);
        vec2 axis = vec2(cos(angle), sin(angle));
        vec2 across = vec2(-axis.y, axis.x);
        vec2 point = screenUV * (min(pixel.x, pixel.y) / pixel) * 1024.0;
        vec2 cell = vec2(dot(point, axis) / max(1.0, amount), dot(point, across) * 0.54);
        vec2 grid = floor(cell);
        vec4 indices = vec4(0.0, 1.0, 73.0, 74.0) + dot(grid, vec2(1.0, 73.0));
        vec4 grain = fract(sin(indices) * 43758.5453);
        vec2 local = smoothstep(0.0, 1.0, fract(cell));
        vec2 row = mix(grain.xz, grain.yw, local.x);
        float graphite = mix(row.x, row.y, local.y);
        vec2 blurStep = pixel / (400.0 * min(pixel.x, pixel.y));
        $SOFTEN
        float average = dot(softened, vec3(0.2126, 0.7152, 0.0722));
        float contour = max(0.0, average - luma);
        float shading = (1.0 - luma) * (1.25 - graphite) + 2.5 * contour;
        color = mix(vec3(0.99, 0.98, 0.955), vec3(0.10, 0.097, 0.099), clamp(shading, 0.0, 1.0));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ARTISTIC,
    filter = Filter.RubberStamp::class
)
internal val RubberStampFilter = VideoShader(
    body = """
        vec2 blurStep = pixel * radius / (64.0 * min(pixel.x, pixel.y));
        $SOFTEN
        float width = max(0.0001, softness * 0.5);
        float value = dot(softened, vec3(0.2126, 0.7152, 0.0722));
        color = mix(secondColor.rgb, firstColor.rgb, smoothstep(threshold - width, threshold + width, value));
    """
)
