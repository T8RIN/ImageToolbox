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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ZoomBlur.Value
import jp.co.cyberagent.android.gpuimage.filter.GPUImageZoomBlurFilter

@FilterDefinition(group = FilterGroups.BLUR)
internal class ZoomBlurFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.ZoomBlur {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = GPUImageZoomBlurFilter.ZOOM_BLUR_FRAGMENT_SHADER

    override fun VideoGpuImageFilter.configure() {
        bindBlurCenter(value.blurCenterX, value.blurCenterY)
        set(
            name = "blurSize",
            value = value.blurSize
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.zoom_blur, R.string.filter_help_zoom_blur)

        override val parameters = structuredParameters {
            Value::blurCenterX.float(R.string.blur_center_x, 0.5f, 0f..1f)
            Value::blurCenterY.float(R.string.blur_center_y, 0.5f, 0f..1f)
            Value::blurSize.float(R.string.blur_size, 5f, 0f..10f)
        }
    }
}