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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilter

internal val Type.multiPass: Boolean
    get() = (registration.effect as? VideoGpuEffect)?.multiPass == true

internal fun Type.passes(isThumbnail: Boolean): List<VideoGpuImageFilter> = buildList {
    fun addPair(type: Type, source: VideoGpuImageFilter? = null) {
        val first = VideoGpuImageFilter(
            type = type,
            source = source,
            isThumbnail = isThumbnail
        )
        add(first)
        add(
            VideoGpuImageFilter(
                type = type,
                firstPass = first
            )
        )
    }

    when (this@passes) {
        Type.Opening, Type.TopHat -> {
            addPair(Type.Erode)
            addPair(Type.Dilation)
        }

        Type.Closing, Type.BlackHat -> {
            addPair(Type.Dilation)
            addPair(Type.Erode)
        }

        Type.MorphologicalGradient -> {
            addPair(Type.Erode)
            addPair(
                type = Type.MorphologicalGradient,
                source = first()
            )
        }

        Type.Isophotes -> {
            addPair(Type.GaussianBlur)
            add(VideoGpuImageFilter(type = Type.Isophotes))
        }

        else -> addPair(this@passes)
    }
    if (this@passes == Type.TopHat || this@passes == Type.BlackHat) {
        add(
            VideoGpuImageFilter(
                type = this@passes,
                firstPass = first()
            )
        )
    }
}

internal class VideoMultiPassProgram(
    type: Type,
    hdr: Boolean,
    private val at: (Long) -> VideoFilter?
) : VideoFilterChainProgram(hdr) {

    override val filters = type.passes(isThumbnail = false)

    override fun activeFilters(timeUs: Long): List<GPUImageFilter> {
        val layer = at(timeUs) ?: return emptyList()
        filters.forEach { it.layer = layer }
        return filters
    }
}