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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Sobel.Value
import jp.co.cyberagent.android.gpuimage.filter.GPUImage3x3TextureSamplingFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSobelEdgeDetectionFilter

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class SobelFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Sobel {

    override val vertexShader get() = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) =
        GPUImageSobelEdgeDetectionFilter.SOBEL_EDGE_DETECTION.withLuminance()

    override fun VideoGpuImageFilter.configure() {
        set(
            name = "texelWidth",
            value = value.lineWidth / outputWidth
        )
        set(
            name = "texelHeight",
            value = value.lineWidth / outputHeight
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.sobel_edge, R.string.filter_help_sobel_edge)

        override val parameters = structuredParameters {
            Value::lineWidth.float(R.string.line_width, 1f, 1f..25f, roundTo = 0)
        }
    }
}

internal fun String.withLuminance() = """
    highp vec4 sampleLuminance(lowp sampler2D sourceTexture, highp vec2 uv) {
        highp vec4 color = texture2D(sourceTexture, uv);
        return vec4(vec3(dot(color.rgb, vec3(0.2125, 0.7154, 0.0721))), color.a);
    }
    #define texture2D sampleLuminance
    $this
    #undef texture2D
"""