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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects

import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.GlEffect
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.TimestampWrapper
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterBatchProgram
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.gpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.isAnimatedFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.LUT512x512Filter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.needsHistory
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MatrixFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.contains
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import kotlin.math.roundToInt

internal fun VideoParams.Filters.filterEffects(
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)? = null,
    indices: IntRange = filters.indices
): List<Effect> = buildList {
    val interval = range?.resolve(info)?.takeIf { it.startMs > 0 || it.endMs < info.durationMs }
    val batch = mutableListOf<VideoFilterBatchProgram.Pass>()

    fun addEffect(effect: GlEffect) {
        if (preview == null && interval != null) {
            add(TimestampWrapper(effect, interval.startMs * 1000, interval.endMs * 1000 - 1))
        } else add(effect)
    }

    fun flushBatch() {
        if (batch.size >= 4) {
            val passes = batch.toList()
            add(
                GlEffect { _, hdr ->
                    VideoFilterBatchProgram(
                        hdr = hdr,
                        passes = passes
                    )
                }
            )
        } else {
            batch.forEach { addEffect(it.filter.gpuEffect(at = it.at)) }
        }
        batch.clear()
    }

    indices.forEach { index ->
        val source = filters[index]
        val filter = transformation(source)
        if (preview == null && (!source.isVisible || filter is MatrixFilter && filter.strength == 0f)) {
            return@forEach
        }
        val active: (Long) -> VideoFilter<*>? = if (preview == null) {
            { timeUs -> filter.takeIf { interval == null || timeUs / 1000 in interval } }
        } else {
            var previous = source
            var activeFilter = filter
            fun(timeUs: Long): VideoFilter<*>? {
                val frame = preview()
                val params = frame.params as? VideoParams.Filters ?: return null
                if (params.showOriginal) return null
                val current = params.filters.getOrNull(index) ?: return null
                if (!current.isVisible || params.compositionKey[index] != compositionKey[index]) return null
                val time = frame.pausedPositionMs ?: (timeUs / 1000)
                if (params.range != null && time !in params.range) return null
                if (current !== previous) {
                    previous = current
                    activeFilter = params.transformation(current)
                }
                return activeFilter
            }
        }
        if (filter.batchable) {
            batch += VideoFilterBatchProgram.Pass(
                filter = filter,
                at = active
            )
            return@forEach
        }
        flushBatch()

        val effect = when {
            filter is VideoFilter.CubeLut -> {
                val lut = luts[filter.value.file.uri] ?: return@forEach
                if (preview == null) lut.effect(filter.strength)
                else lut.previewEffect { (active(it) as? VideoFilter.CubeLut)?.strength ?: 0 }
            }

            filter is MatrixFilter -> filter.effect(if (preview == null) null else active)
            preview == null -> filter.gpuEffect()
            else -> filter.gpuEffect(at = active)
        }
        addEffect(effect)
    }
    flushBatch()
}

internal val VideoFilter<*>.transformation: VideoFilter<*>
    get() = if (this is UiVideoFilter<*>) transformation else this

private fun VideoParams.Filters.transformation(filter: VideoFilter<*>): VideoFilter<*> {
    if (filter !is VideoFilter.LUT512x512) return filter.transformation
    val uri = filter.value.image.data as? String ?: return filter.transformation
    val table = luts[uri] ?: return filter.transformation
    return LUT512x512Filter(filter.value.copy(image = ImageModel(table)))
}

private val VideoFilter<*>.batchable: Boolean
    get() = this is GPUFilterTransformation && this !is VideoFilter.ChromaKey &&
            !needsHistory && !isAnimatedFilter && !multiPass

private val VideoFilter.CubeLut.strength: Int
    get() = (value.intensity * 100f).roundToInt()

private fun MatrixFilter.effect(at: ((Long) -> VideoFilter<*>?)?): RgbMatrix {
    if (at == null) {
        val matrix = matrix()
        return RgbMatrix { _, _ -> matrix }
    }

    val identity = GlUtil.create4x4IdentityMatrix()
    var previous: VideoFilter<*>? = null
    var matrix = identity
    return RgbMatrix { timeUs, _ ->
        val filter = at(timeUs)
        if (filter !== previous) {
            previous = filter
            matrix = (filter as? MatrixFilter)?.matrix() ?: identity
        }
        matrix
    }
}