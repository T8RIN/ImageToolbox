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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Monochrome.Value
import jp.co.cyberagent.android.gpuimage.filter.GPUImageMonochromeFilter

@FilterDefinition(group = FilterGroups.COLOR)
internal class MonochromeFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Monochrome {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) =
        GPUImageMonochromeFilter.MONOCHROME_FRAGMENT_SHADER

    override fun VideoGpuImageFilter.configure() {
        set(
            name = "intensity",
            value = value.intensity
        )
        GLES20.glUniform3fv(uniform("filterColor"), 1, value.color.colorInt.rgb(), 0)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.monochrome, R.string.filter_help_monochrome)

        override val parameters = structuredParameters {
            Value::intensity.float(R.string.strength, 1f, 0f..1f)
            Value::color.color(
                R.string.color, ColorModel(0xFF99734D.toInt()), allowAlpha = true
            )
        }
    }
}