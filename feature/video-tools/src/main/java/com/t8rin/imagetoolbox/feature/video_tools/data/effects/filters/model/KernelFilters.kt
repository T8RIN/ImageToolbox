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
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders.REFLECT_101

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.ColorMatrix3x3::class
)
internal val ColorMatrix3x3Filter = VideoGpuEffect(
    fragment = {
        """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform mat3 matrix;

        void main() {
            vec4 source = texture2D(inputImageTexture, textureCoordinate);
            gl_FragColor = vec4(source.rgb * matrix, source.a);
        }
        """
    },
    configure = {
        val matrix = (it.parameters as Filter.ColorMatrix3x3.Value).matrix
        GLES20.glUniformMatrix3fv(uniform("matrix"), 1, false, matrix, 0)
    }
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Convolution3x3::class
)
internal val Convolution3x3Filter = VideoGpuEffect(
    fragment = {
        """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform mat3 kernel;
        uniform vec2 pixel;
        uniform bool flipY;

        $REFLECT_101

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
    },
    configure = {
        val kernel = (it.parameters as Filter.Convolution3x3.Value).kernel
        GLES20.glUniformMatrix3fv(uniform("kernel"), 1, false, kernel, 0)
    }
)