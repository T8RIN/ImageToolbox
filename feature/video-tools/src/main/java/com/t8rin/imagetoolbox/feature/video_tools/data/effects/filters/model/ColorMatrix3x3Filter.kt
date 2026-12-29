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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ColorMatrix3x3.Value

@FilterDefinition(group = FilterGroups.COLOR)
internal class ColorMatrix3x3Filter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.ColorMatrix3x3 {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform mat3 matrix;

        void main() {
            vec4 source = texture2D(inputImageTexture, textureCoordinate);
            gl_FragColor = vec4(source.rgb * matrix, source.a);
        }
    """

    override fun VideoGpuImageFilter.configure() {
        GLES20.glUniformMatrix3fv(uniform("matrix"), 1, false, value.matrix, 0)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.color_matrix_3x3, R.string.filter_help_color_matrix_3x3)

        override val parameters = structuredParameters {
            Value::matrix.array(columns = 3) {
                floatArrayOf(
                    1.0f, 0.0f, 0.0f,
                    0.0f, 1.0f, 0.0f,
                    0.0f, 0.0f, 1.0f,
                )
            }
        }
    }
}