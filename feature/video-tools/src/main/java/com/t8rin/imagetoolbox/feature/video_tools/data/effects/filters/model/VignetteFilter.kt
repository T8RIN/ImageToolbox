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
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.rgb
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Vignette.Value
import jp.co.cyberagent.android.gpuimage.filter.GPUImageVignetteFilter

@FilterDefinition(group = FilterGroups.LIGHT)
internal class VignetteFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Vignette {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) =
        GPUImageVignetteFilter.VIGNETTING_FRAGMENT_SHADER

    override fun VideoGpuImageFilter.configure() {
        GLES20.glUniform2f(uniform("vignetteCenter"), 0.5f, 0.5f)
        GLES20.glUniform3fv(uniform("vignetteColor"), 1, value.color.colorInt.rgb(), 0)
        set(
            name = "vignetteStart",
            value = value.start
        )
        set(
            name = "vignetteEnd",
            value = if (value.start == value.end) value.start + 0.00001f else value.end
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.vignette, R.string.filter_help_vignette)

        override val parameters = structuredParameters {
            Value::start.float(R.string.start, 0.3f, -2f..2f)
            Value::end.float(R.string.end, 0.75f, -2f..2f)
            Value::color.color(R.string.color, ColorModel(0xFF000000.toInt()), allowAlpha = true)
        }
    }
}