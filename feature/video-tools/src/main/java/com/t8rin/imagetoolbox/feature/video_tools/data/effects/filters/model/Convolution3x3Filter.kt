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

import android.opengl.GLES20
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Convolution3x3.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class Convolution3x3Filter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Convolution3x3 {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform mat3 kernel;
        uniform vec2 pixel;
        uniform bool flipY;

        vec2 reflect101(vec2 uv) {
            vec2 span = max(1.0 - pixel, pixel);
            vec2 p = mod(uv - 0.5 * pixel, 2.0 * span);
            return 0.5 * pixel + span - abs(p - span);
        }

        void main() {
            vec3 sum = vec3(0.0);
            vec2 stepSize = vec2(pixel.x, flipY ? -pixel.y : pixel.y);
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) {
                    vec2 delta = vec2(float(x - 1), float(y - 1)) * stepSize;
                    sum += kernel[y][x] * texture2D(inputImageTexture, reflect101(textureCoordinate + delta)).rgb;
                }
            }
            gl_FragColor = vec4(sum, 1.0);
        }
    """

    override fun VideoGpuImageFilter.configure() {
        GLES20.glUniformMatrix3fv(uniform("kernel"), 1, false, value.kernel, 0)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.convolution3x3, R.string.filter_help_convolution3x3)

        override val parameters = structuredParameters {
            Value::kernel.array(columns = 3) {
                floatArrayOf(
                    0.0f, 0.0f, 0.0f,
                    0.0f, 1.0f, 0.0f,
                    0.0f, 0.0f, 0.0f
                )
            }
        }
    }
}