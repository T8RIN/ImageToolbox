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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Laplacian.Value
import jp.co.cyberagent.android.gpuimage.filter.GPUImage3x3TextureSamplingFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageLaplacianFilter

@FilterDefinition(group = FilterGroups.SIMPLE)
internal class LaplacianFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Laplacian {

    override val vertexShader get() = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) =
        GPUImageLaplacianFilter.LAPLACIAN_FRAGMENT_SHADER

    override fun VideoGpuImageFilter.configure() {
        val kernel = floatArrayOf(
            0.5f, 1f, 0.5f,
            1f, -6f, 1f,
            0.5f, 1f, 0.5f
        )
        GLES20.glUniformMatrix3fv(uniform("convolutionMatrix"), 1, false, kernel, 0)
        set(
            name = "filterOpacity",
            value = value.strength / 100f
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.laplacian,
            help = R.string.filter_help_laplacian
        )

        override val parameters = structuredParameters {
            Value::strength.int(default = 100, range = 0..100)
        }
    }
}