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
import com.t8rin.imagetoolbox.core.domain.utils.NEAREST_ODD_ROUNDING
import com.t8rin.imagetoolbox.core.domain.utils.roundToNearestOdd
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.label
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.MotionBlur.Value
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@FilterDefinition(group = FilterGroups.BLUR)
internal class MotionBlurFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.MotionBlur {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = blurShader(
        kernel = """
            for (int i = 1; i <= 100; i++) {
                if (float(i) > radius) break;
                vec2 offset = stepSize * float(i);
                sum += sampleAt(uv + offset) + sampleAt(uv - offset);
            }
            total = radius * 2.0 + 1.0;
            vec3 color = sum / total;
        """
    )

    override fun VideoGpuImageFilter.configure() {
        val radians = value.angle * PI / 180.0
        val y = sin(radians).toFloat() / outputHeight
        GLES20.glUniform2f(
            uniform("stepSize"),
            cos(radians).toFloat() / outputWidth,
            if (isThumbnail) y else -y
        )
        set(
            name = "radius",
            value = (roundToNearestOdd(value.kernelSize.toFloat()) - 1f) / 2f
        )
        bindEdgeMode(value.edgeMode)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.motion_blur, R.string.filter_help_motion_blur)

        override val parameters = structuredParameters {
            Value::kernelSize.int(R.string.just_size, 25, 0..201, roundTo = NEAREST_ODD_ROUNDING)
            Value::angle.float(R.string.angle, 45f, 0f..360f)
            Value::edgeMode.enum(
                R.string.edge_mode,
                label = { it.label }) { BlurEdgeMode.Reflect101 }
        }
    }
}