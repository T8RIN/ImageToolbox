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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Emboss.Value
import jp.co.cyberagent.android.gpuimage.filter.GPUImage3x3ConvolutionFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImage3x3TextureSamplingFilter

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class EmbossFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Emboss {

    override val vertexShader get() = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) =
        GPUImage3x3ConvolutionFilter.THREE_X_THREE_TEXTURE_SAMPLING_FRAGMENT_SHADER

    override fun VideoGpuImageFilter.configure() {
        set(
            name = "texelHeight",
            value = (if (isThumbnail) 1f else -1f) / outputHeight
        )
        val fraction = value.intensity
        val kernel = floatArrayOf(
            -2 * fraction, -fraction, 0f,
            -fraction, 1f, fraction,
            0f, fraction, 2 * fraction
        )
        GLES20.glUniformMatrix3fv(uniform("convolutionMatrix"), 1, false, kernel, 0)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.emboss, R.string.filter_help_emboss)

        override val parameters = structuredParameters {
            Value::intensity.float(default = 1f, range = 0f..4f)
        }
    }
}