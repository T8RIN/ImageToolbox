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
    group = FilterGroups.GEOMETRY,
    filter = Filter.Mirror::class
)
internal val MirrorFilter = VideoShader(
    body = """
        if (center > 0.0 && center < 1.0) {
            vec2 coord = screenUV;
            float extent = min(center, 1.0 - center) * 2.0;
            float direction = mod(side, 2.0) * 2.0 - 1.0;
            if (side < 2.0) coord.x = center + direction * extent * abs(coord.x - 0.5);
            else coord.y = center + direction * extent * abs(coord.y - 0.5);
            color = sampleScreen(coord);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.CircularMirror::class
)
internal val CircularMirrorFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float r = length(p);
        float target = mode < 0.5 ? radius + abs(r - radius) : max(0.0, radius - abs(r - radius));
        vec2 q = p * mix(1.0, target / max(r, 0.00001), intensity);
        color = sampleField(q);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.Offset::class
)
internal val OffsetFilter = VideoShader(
    body = """
        vec2 shift = floor(vec2(offsetX, offsetY) / pixel + 0.5) * pixel;
        color = sampleScreen(fract(screenUV - shift));
    """
)

private const val CLIP_FRAME = """
    vec3 sampleFrame(vec2 p) {
        vec2 coverage = clamp(min(p, 1.0 - p) / pixel + 0.5, 0.0, 1.0);
        return sampleScreen(p) * coverage.x * coverage.y;
    }
"""

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.Shear::class
)
internal val ShearFilter = VideoShader(
    functions = CLIP_FRAME,
    body = """
        vec2 extent = 1.0 / pixel;
        vec2 angles = radians(vec2(xAngle, yAngle));
        vec2 p = screenUV * extent - 0.5;
        vec2 origin = extent.yx * sin(angles) * 0.5;
        if (resize > 0.5) {
            vec2 shift = tan(angles);
            float width = extent.x + extent.y * abs(shift.x);
            origin = shift * vec2(extent.y, width);
            origin = clamp(origin, -extent * 0.5, extent * 0.5);
        }
        color = sampleFrame(screenUV + (p.yx * sin(angles) - origin) * pixel);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.DistortPerspective::class
)
internal val DistortPerspectiveFilter = VideoShader(
    body = """
        vec2 p = screenUV;
        if (clip < 0.5) {
            vec2 first = min(min(topLeft, topRight), min(bottomLeft, bottomRight));
            vec2 last = max(max(topLeft, topRight), max(bottomLeft, bottomRight));
            p = mix(first, last, p);
        }
        vec2 x = topRight - bottomRight;
        vec2 y = bottomLeft - bottomRight;
        vec2 delta = topLeft - topRight + bottomRight - bottomLeft;
        vec3 weights = cross(vec3(x.x, y.x, -delta.x), vec3(x.y, y.y, -delta.y));
        vec2 u = (topRight - topLeft) * weights.z + (topRight - p) * weights.x;
        vec2 v = (bottomLeft - topLeft) * weights.z + (bottomLeft - p) * weights.y;
        vec2 w = (topLeft - p) * weights.z;
        vec3 inversePoint = cross(vec3(u.x, v.x, w.x), vec3(u.y, v.y, w.y));
        if (abs(inversePoint.z) > 0.0000001) {
            vec2 coord = inversePoint.xy / inversePoint.z;
            color = all(lessThanEqual(abs(coord - 0.5), vec2(0.5))) ? sampleScreen(coord) : vec3(0.0);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.GEOMETRY)
internal val SquareToCircleFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_square_to_circle,
        help = R.string.video_filter_help_square_to_circle
    ),
    detailTitle = R.string.gmic_param_zoom,
    functions = CLIP_FRAME,
    body = """
        vec2 center = 0.5 + pixel * 0.5;
        vec2 p = (screenUV - center) * (100.0 / detail);
        float axis = max(abs(p.x), abs(p.y));
        float ratio = axis > 0.0 ? length(p) / axis : 1.0;
        float factor = amount < 0.0 ? 1.0 / ratio : ratio;
        color = sampleFrame(center + p * mix(1.0, factor, abs(amount) * 0.01));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.PolarCoordinates::class
)
internal val PolarCoordinatesFilter = VideoShader(
    body = """
        vec2 p = (screenUV - 0.5) / pixel;
        float radius = 0.5 / min(pixel.x, pixel.y);
        vec2 coord;
        if (type < 0.5) {
            float theta = dot(p, p) > 0.0 ? atan(p.x, -p.y) : 0.0;
            coord = vec2(1.0 - fract(theta / 6.2831853), length(p) / radius);
        } else if (type < 1.5) {
            float theta = screenUV.x * 6.2831853;
            coord = 0.5 - vec2(sin(theta), cos(theta)) * radius * screenUV.y * pixel;
        } else {
            coord = 0.5 + 0.25 * p / (pixel * max(dot(p, p), 0.0001));
        }
        color = sampleScreen(coord);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.Desqueeze::class
)
internal val DesqueezeFilter = VideoShader(
    body = """
        vec2 stretch = vertical > 0.5 ? vec2(1.0, factor) : vec2(factor, 1.0);
        vec2 coord = 0.5 + (screenUV - 0.5) * min(factor, 1.0) / stretch;
        color = sampleScreen(coord);
    """
)

@VideoFilterDefinition(group = FilterGroups.GEOMETRY)
internal val DrosteFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_droste,
        help = R.string.video_filter_help_droste
    ),
    amountTitle = R.string.iterations,
    detailTitle = R.string.scale,
    body = """
        vec2 p = screenUV - 0.5;
        float distanceToEdge = max(abs(p.x), abs(p.y)) * 2.0;
        float ratio = detail * 0.01;
        float depth = floor(log(max(distanceToEdge, 0.000001)) / log(ratio));
        color = sampleScreen(0.5 + p / pow(ratio, min(amount, depth)));
    """
)

@VideoFilterDefinition(group = FilterGroups.GEOMETRY)
internal val TunnelFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_tunnel,
        help = R.string.video_filter_help_tunnel
    ),
    amountTitle = R.string.texture_depth,
    detailTitle = R.string.angle,
    body = """
        vec2 p = screenUV - 0.5;
        float c = cos(radians(detail));
        float s = sin(radians(detail));
        mat2 turn = mat2(c, -s, s, c);
        for (int i = 0; i < 12; ++i) {
            if (float(i) >= amount) break;
            p = turn * (p / pixel) * pixel / 0.78;
            float edge = max(abs(p.x), abs(p.y));
            if (edge >= 0.5) break;
            float blend = 1.0 - smoothstep(0.35, 0.5, edge);
            color = mix(color, sampleScreen(p + 0.5), blend * 0.78);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.InversionFractal::class
)
internal val InversionFractalFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 q = toField(screenUV);
        for (int i = 0; i < 16; ++i) {
            if (float(i) >= iterations) break;
            if (mode < 0.5) q = abs(q) - vec2(0.4);
            else if (mode < 1.5) q = abs(q.yx) - vec2(0.35, 0.5);
            else q = mod(q + 0.5, 1.0) - 0.5;
            q *= intensity / max(dot(q, q), 0.01);
            q = clamp(q, vec2(-100.0), vec2(100.0));
        }
        color = sampleField(q);
    """
)

@VideoFilterDefinition(group = FilterGroups.GEOMETRY)
internal val EquirectangularProjectionFilter = VideoShader(
    info = FilterInfo(
        title = R.string.panorama,
        help = R.string.video_filter_help_equirectangular_projection
    ),
    amountTitle = R.string.gmic_param_fov,
    detailTitle = R.string.angle,
    body = """
        vec2 plane = (screenUV * 2.0 - 1.0) * (pixel.x / pixel) * tan(radians(amount) * 0.5);
        float longitude = atan(plane.x) + radians(detail);
        float latitude = atan(plane.y, sqrt(1.0 + plane.x * plane.x));
        color = sampleScreen(vec2(fract(0.5 + longitude / 6.2831853), 0.5 + latitude / 3.1415927));
    """
)

@VideoFilterDefinition(group = FilterGroups.GEOMETRY)
internal val NadirZenithFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_equirectangular_projection,
        help = R.string.filter_help_gmic_filter_equirectangular_projection
    ),
    amountTitle = R.string.gmic_param_mode,
    functions = CLIP_FRAME,
    body = """
        const float PI = 3.14159265359;
        vec2 p = (screenUV - 0.5 * pixel) / max(1.0 - pixel, pixel) - 0.5;
        p.x *= 2.0;
        if (amount == 0.0) {
            float pole = p.x < 0.0 ? 1.0 : -1.0;
            p.x += 0.5 * pole;
            float r = length(p);
            float longitude = r > 0.0 ? atan(p.x, -p.y * pole) : 0.0;
            float latitude = r > 0.0 ? pole * atan(1.0, 2.0 * r) : 0.0;
            vec2 coord = 0.5 + vec2(longitude * 0.5, latitude) / PI;
            color = sampleScreen((floor(coord / pixel) + 0.5) * pixel);
        } else {
            color = vec3(0.0);
            if (abs(p.y) > 0.125) {
                float pole = sign(p.y);
                float r = 0.5 / tan(abs(p.y) * PI);
                vec2 polar = vec2(sin(p.x * PI), -pole * cos(p.x * PI)) * r;
                if (abs(polar.x) <= 0.5) {
                    vec2 coord = 0.5 + vec2(0.5 * polar.x - 0.25 * pole, polar.y);
                    color = sampleFrame((floor(coord / pixel) + 0.5) * pixel);
                }
            }
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.GEOMETRY)
internal val StereographicProjectionFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_stereographic_projection,
        help = R.string.video_filter_help_stereographic_projection
    ),
    amountTitle = R.string.radius,
    detailTitle = R.string.angle,
    body = """
        vec2 p = (screenUV - 0.5) * max(pixel.x, pixel.y) / pixel;
        float theta = dot(p, p) > 0.0 ? atan(p.x, -p.y) : 0.0;
        float longitude = fract(0.5 + (theta + radians(detail)) / 6.2831853);
        float latitude = 1.0 - 2.0 * atan(length(p) / (amount * 0.005)) / 3.1415927;
        color = sampleScreen(vec2(longitude, latitude));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.Arc::class
)
internal val ArcFilter = VideoShader(
    body = """
        vec2 p = (screenUV - vec2(centreX, centreY)) / pixel;
        float theta = dot(p, p) > 0.0 ? atan(-p.y, -p.x) : 0.0;
        float unit = 2.0 * min(pixel.x, pixel.y);
        float distanceToCenter = length(p) * unit;
        float arc = mod(theta + radians(angle), 6.2831853);
        vec2 coord = vec2(arc / max(radians(spreadAngle), 0.00001),
            1.0 - (distanceToCenter - radius) / max(height, 0.00001));
        float edge = min(distanceToCenter - radius, radius + height - distanceToCenter);
        float coverage = clamp(edge / unit + 0.5, 0.0, 1.0);
        color = coord.x <= 1.0 ? sampleScreen(coord) * coverage : vec3(0.0);
    """
)
