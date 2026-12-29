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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilter

internal abstract class GPUFilterTransformation {

    open val vertexShader: String get() = GPUImageFilter.NO_FILTER_VERTEX_SHADER
    open val multiPass: Boolean get() = false

    abstract fun fragmentShader(firstPass: VideoGpuImageFilter?): String

    open fun VideoGpuImageFilter.configure() = Unit

    open fun createPasses(isThumbnail: Boolean) = buildList<VideoGpuImageFilter> {
        addPair(isThumbnail)
    }

    protected fun MutableList<VideoGpuImageFilter>.addPair(
        isThumbnail: Boolean,
        pass: GPUFilterTransformation? = null,
        source: VideoGpuImageFilter? = null
    ) {
        val filter = this@GPUFilterTransformation as VideoFilter<*>
        val first = VideoGpuImageFilter(
            filter = filter,
            source = source,
            isThumbnail = isThumbnail,
            pass = pass
        )
        add(first)
        add(
            VideoGpuImageFilter(
                filter = filter,
                firstPass = first,
                pass = pass
            )
        )
    }
}