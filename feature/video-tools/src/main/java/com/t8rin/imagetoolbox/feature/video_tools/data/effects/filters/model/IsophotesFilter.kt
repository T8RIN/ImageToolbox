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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Isophotes.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class IsophotesFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Isophotes {

    override val multiPass get() = true

    override fun createPasses(isThumbnail: Boolean) = buildList<VideoGpuImageFilter> {
        addPair(isThumbnail, IsophotesBlur)
        add(VideoGpuImageFilter(this@IsophotesFilter))
    }

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform vec2 pixel;
        uniform float levels;
        uniform float smoothness;

        float luminance(vec3 value) {
            vec3 rgb = mix(value / 12.92, pow((value + 0.055) / 1.055, vec3(2.4)), step(0.04045, value));
            float y = dot(rgb, vec3(0.2224884, 0.71690369, 0.06060791));
            return y < 0.0031308 ? 12.92 * y : 1.055 * pow(y, 1.0 / 2.4) - 0.055;
        }

        void main() {
            vec2 uv = textureCoordinate;
            vec3 source = texture2D(inputImageTexture, uv).rgb;
            $ISOPHOTE_FILL
        }
    """

    override fun VideoGpuImageFilter.configure() {
        set(
            name = "smoothness",
            value = value.smoothness.toFloat()
        )
        set(
            name = "levels",
            value = value.levels.toFloat()
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_isophotes,
            help = R.string.video_filter_help_isophotes
        )

        override val parameters = structuredParameters {
            Value::levels.int(R.string.levels, 8, 1..256)
            Value::smoothness.int(R.string.gmic_param_smoothness, 4, 0..10)
        }
    }
}

private object IsophotesBlur : GPUFilterTransformation() {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = blurShader()

    override fun VideoGpuImageFilter.configure() {
        val smoothness = (currentFilter as VideoFilter.Isophotes).value.smoothness
        bindBlurKernel(
            radius = 3f * smoothness,
            sigma = smoothness.coerceAtLeast(1).toFloat()
        )
    }
}

private const val ISOPHOTE_FILL = """
    float bands = levels - 1.0;
    float value = luminance(source) * bands;
    float band = floor(value);
    float low = value;
    float high = value;
    vec3 total = source;
    float sum = 1.0;
    for (int i = 0; i < 8; i++) {
        float angle = float(i) * 0.7853981634;
        vec2 dir = vec2(cos(angle), sin(angle)) * pixel;
        for (int j = 0; j < 4; j++) {
            float radius = j == 0 ? 1.0 : (1.0 + smoothness) * float(j);
            vec3 tap = texture2D(inputImageTexture, uv + dir * radius).rgb;
            float sampleValue = luminance(tap) * bands;
            if (j == 0) {
                low = min(low, sampleValue);
                high = max(high, sampleValue);
            }
            if (floor(sampleValue) != band) break;
            total += tap * radius;
            sum += radius;
        }
    }
    float width = min(0.48, (high - low) * 0.20);
    float distanceToLine = abs(value - floor(value + 0.5));
    float ink = width < 0.0001 ? 0.0 : 1.0 - smoothstep(width * 0.5, width * 1.5, distanceToLine);
    gl_FragColor = vec4((total / sum) * (1.0 - ink), 1.0);
"""