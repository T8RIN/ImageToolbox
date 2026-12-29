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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Levels.Value
import jp.co.cyberagent.android.gpuimage.filter.GPUImageLevelsFilter

@FilterDefinition(group = FilterGroups.LIGHT)
internal class LevelsFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.Levels {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = GPUImageLevelsFilter.LEVELS_FRAGMET_SHADER

    override fun VideoGpuImageFilter.configure() {
        GLES20.glUniform3f(uniform("levelMinimum"), value.lowInput, value.lowInput, value.lowInput)
        val high = if (value.highInput == value.lowInput) value.lowInput + 0.00001f else value.highInput
        GLES20.glUniform3f(uniform("levelMaximum"), high, high, high)
        GLES20.glUniform3f(uniform("levelMiddle"), 1f, 1f, 1f)
        GLES20.glUniform3f(uniform("minOutput"), value.lowOutput, value.lowOutput, value.lowOutput)
        GLES20.glUniform3f(uniform("maxOutput"), value.highOutput, value.highOutput, value.highOutput)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.levels, R.string.filter_help_levels)

        override val parameters = structuredParameters {
            Value::lowInput.float(R.string.low_input, 0f, 0f..1f)
            Value::highInput.float(R.string.high_input, 1f, 0f..1f)
            Value::lowOutput.float(R.string.low_output, 0f, 0f..1f)
            Value::highOutput.float(R.string.high_output, 1f, 0f..1f)
        }
    }
}