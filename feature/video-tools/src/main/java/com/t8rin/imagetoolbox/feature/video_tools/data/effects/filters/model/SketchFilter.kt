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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Sketch.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class SketchFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Sketch {

    override val multiPass get() = true

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = if (firstPass == null) {
        morphologyShader(
            vertical = false,
            flipY = false
        )
    } else sketchShader(flipY = firstPass.isThumbnail)

    override fun VideoGpuImageFilter.configure() {
        set(
            name = "kernelSize",
            value = value.kernelSize
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.sketch, R.string.filter_help_sketch)

        override val parameters = structuredParameters {
            Value::kernelSize.float(default = 5f, range = 3f..9f, roundTo = 0)
        }
    }
}

private fun sketchShader(flipY: Boolean) = """
precision highp float;
varying highp vec2 textureCoordinate;
uniform sampler2D inputImageTexture;
uniform sampler2D original;
uniform vec2 pixel;
uniform float kernelSize;

vec2 reflect101(vec2 uv) {
    vec2 span = max(1.0 - pixel, pixel);
    vec2 p = mod(uv - 0.5 * pixel, 2.0 * span);
    return 0.5 * pixel + span - abs(p - span);
}

vec3 dilate(vec2 uv) {
    vec3 value = vec3(0.0);
    for (int i = 0; i < 9; i++) {
        if (float(i) >= kernelSize) break;
        float dy = (floor(kernelSize * 0.5) - float(i)) * pixel.y;
        value = max(value, texture2D(inputImageTexture, reflect101(uv + vec2(0.0, dy))).rgb);
    }
    return value;
}

vec3 median(vec3 a, vec3 b, vec3 c) {
    return max(min(a, b), min(max(a, b), c));
}

void main() {
    vec2 uv = textureCoordinate;
    vec3 lower = vec3(0.0);
    vec3 upper = vec3(1.0);
    vec3 middle[3];
    vec2 offset = vec2(pixel.x * 12.0, 0.0);
    for (int i = 0; i < 3; i++) {
        vec2 point = uv + vec2(0.0, (float(i) - 1.0) * pixel.y * 12.0);
        vec3 a = dilate(point - offset);
        vec3 b = dilate(point);
        vec3 c = dilate(point + offset);
        lower = max(lower, min(a, min(b, c)));
        upper = min(upper, max(a, max(b, c)));
        middle[i] = median(a, b, c);
    }
    vec3 paper = median(lower, median(middle[0], middle[1], middle[2]), upper);
    ${if (flipY) "uv.y = 1.0 - uv.y;" else ""}
    vec4 src = texture2D(original, uv);
    gl_FragColor = vec4(1.0 - abs(src.rgb - paper), src.a);
}
"""