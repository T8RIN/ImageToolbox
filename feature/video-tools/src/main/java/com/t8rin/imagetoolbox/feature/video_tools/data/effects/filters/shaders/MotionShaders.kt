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

import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val ChannelDelayFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_channel_delay,
        help = R.string.video_filter_help_channel_delay
    ),
    amountTitle = R.string.trail_persistence,
    detailTitle = R.string.balance,
    body = """
        if (hasPrevious) {
            vec3 last = texture2D(previous, uv).rgb;
            float bias = detail * 0.01;
            vec2 weights = vec2(1.0 - max(bias, 0.0), 1.0 + min(bias, 0.0));
            color.rb = mix(color.rb, last.rb, weights * (amount * 0.01));
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val SlitScanFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_slit_scan,
        help = R.string.video_filter_help_slit_scan
    ),
    amountTitle = R.string.speed,
    detailTitle = R.string.just_size,
    body = """
        if (hasPrevious) {
            float scan = fract(seconds * amount * 0.006 + 0.5);
            float distanceToScan = abs(fract(screenUV.y - scan + 0.5) - 0.5);
            float halfWidth = detail * 0.005;
            float hold = smoothstep(halfWidth * 0.8, halfWidth, distanceToScan);
            color = mix(color, texture2D(previous, uv).rgb, hold);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val ZoomFeedbackFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_zoom_feedback,
        help = R.string.video_filter_help_zoom_feedback
    ),
    amountTitle = R.string.trail_persistence,
    detailTitle = R.string.zoom,
    body = """
        if (hasPrevious) {
            vec2 point = (uv - 0.5) / (1.0 + detail * 0.01) + 0.5;
            color = mix(color, texture2D(previous, point).rgb, amount * 0.01);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val SpinFeedbackFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_spin_feedback,
        help = R.string.video_filter_help_spin_feedback
    ),
    amountTitle = R.string.trail_persistence,
    detailTitle = R.string.angle,
    body = """
        if (hasPrevious) {
            float angle = radians(flipY ? detail : -detail);
            float c = cos(angle), s = sin(angle);
            vec2 point = mat2(c, s, -s, c) * ((uv - 0.5) / pixel) * pixel + 0.5;
            point = 1.0 - abs(mod(point, 2.0) - 1.0);
            color = mix(color, texture2D(previous, point).rgb, amount * 0.01);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val ShadowTrailsFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_shadow_trails,
        help = R.string.video_filter_help_shadow_trails
    ),
    amountTitle = R.string.trail_persistence,
    detailTitle = R.string.threshold,
    body = """
        if (hasPrevious) {
            vec3 last = texture2D(previous, uv).rgb;
            float light = dot(last, vec3(0.2126, 0.7152, 0.0722));
            float limit = detail * 0.01;
            float shadow = 1.0 - smoothstep(limit * 0.75, limit, light);
            color = mix(color, last, shadow * smoothstep(0.0, 0.05, luma - light) * amount * 0.01);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val MotionContourFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_motion_contour,
        help = R.string.video_filter_help_motion_contour
    ),
    amountTitle = R.string.intensity,
    detailTitle = R.string.sensitivity,
    body = """
        if (hasPrevious) {
            vec3 weights = vec3(0.2126, 0.7152, 0.0722);
            vec2 stepSize = pixel * max(1.0, 0.002 / max(pixel.x, pixel.y));
            vec2 x = vec2(stepSize.x, 0.0), y = vec2(0.0, stepSize.y);
            float dx = dot(sampleAt(uv + x) - sampleAt(uv - x), weights);
            float dy = dot(sampleAt(uv + y) - sampleAt(uv - y), weights);
            float delta = luma - dot(texture2D(previous, uv).rgb, weights);
            float threshold = mix(0.26, 0.005, detail * 0.01);
            float motion = smoothstep(threshold, threshold + 0.08, abs(delta));
            float edge = smoothstep(0.025, 0.18, length(vec2(dx, dy)));
            vec3 ink = delta > 0.0 ? vec3(0.05, 1.0, 1.0) : vec3(1.0, 0.36, 0.08);
            color = mix(color, ink, edge * motion * amount * 0.01);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val MotionSmearFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_motion_smear,
        help = R.string.video_filter_help_motion_smear
    ),
    detailTitle = R.string.distance,
    body = """
        if (hasPrevious) {
            vec3 weights = vec3(0.2126, 0.7152, 0.0722);
            vec2 stride = pixel * max(1.0, 0.002 / max(pixel.x, pixel.y));
            vec2 x = vec2(stride.x, 0.0), y = vec2(0.0, stride.y);
            vec2 gradient = vec2(
                dot(sampleAt(uv + x) - sampleAt(uv - x), weights),
                dot(sampleAt(uv + y) - sampleAt(uv - y), weights)
            );
            float delta = luma - dot(texture2D(previous, uv).rgb, weights);
            vec2 flow = gradient * delta / (dot(gradient, gradient) + delta * delta + 0.005);
            vec2 offset = flow * pixel * (detail * 0.25);
            vec3 smear = color;
            for (int i = 1; i <= 8; i++) {
                smear += sampleAt(uv + offset * float(i));
            }
            color = mix(color, smear / 9.0, amount * 0.01);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val RollingShutterFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_rolling_shutter,
        help = R.string.video_filter_help_rolling_shutter
    ),
    detailTitle = R.string.angle,
    body = """
        if (hasPrevious) {
            vec2 direction = vec2(sin(radians(detail)), cos(radians(detail))) / pixel;
            float progress = dot(screenUV - 0.5, direction) / (abs(direction.x) + abs(direction.y));
            color = mix(color, texture2D(previous, uv).rgb, (0.5 - progress) * amount * 0.01);
        }
    """
)