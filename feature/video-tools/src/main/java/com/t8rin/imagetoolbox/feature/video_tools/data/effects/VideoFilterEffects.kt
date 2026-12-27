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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterBatchProgram
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.gpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.matrix
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.multiPass
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.contains
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve

internal fun VideoParams.Filters.filterEffects(
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)? = null,
    indices: IntRange = layers.indices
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
            batch.forEach { addEffect(it.layer.gpuEffect(at = it.at)) }
        }
        batch.clear()
    }

    indices.forEach { index ->
        val layer = layers[index]
        if (preview == null && (!layer.enabled || layer.type.isMatrix && layer.amount == 0)) {
            return@forEach
        }
        val active: (Long) -> VideoFilter? = if (preview == null) {
            { timeUs -> layer.takeIf { interval == null || timeUs / 1000 in interval } }
        } else {
            fun(timeUs: Long): VideoFilter? {
                val frame = preview()
                val filters = frame.params as? VideoParams.Filters ?: return null
                if (filters.showOriginal) return null
                val current = filters.layers.getOrNull(index) ?: return null
                if (!current.enabled || filters.compositionKey[index] != compositionKey[index]) return null
                val time = frame.pausedPositionMs ?: (timeUs / 1000)
                return current.takeIf { filters.range == null || time in filters.range }
            }
        }
        if (layer.type.batchable) {
            batch += VideoFilterBatchProgram.Pass(
                layer = layer,
                at = active
            )
            return@forEach
        }
        flushBatch()

        val effect = if (preview == null) layer.effect() else layer.previewEffect(active)
        if (effect != null) addEffect(effect)
    }
    flushBatch()
}

private val Type.batchable: Boolean
    get() = when (this) {
        Type.CubeLut, Type.ChromaKey, Type.ToneCurves, Type.FilmGrain,
        Type.Waves, Type.Vhs, Type.Scanlines, Type.Glitch -> false

        else -> !isMatrix && !needsHistory && !multiPass
    }

private fun VideoFilter.effect(): GlEffect? = when {
    type.isMatrix -> {
        val matrix = matrix()
        RgbMatrix { _, _ -> matrix }
    }

    type == Type.CubeLut -> lut?.table?.effect(amount)
    else -> gpuEffect()
}

private fun VideoFilter.previewEffect(at: (Long) -> VideoFilter?): GlEffect? = when {
    type.isMatrix -> {
        val identity = GlUtil.create4x4IdentityMatrix()
        var previous: VideoFilter? = null
        var matrix = identity
        RgbMatrix { timeUs, _ ->
            val filter = at(timeUs)
            if (filter !== previous) {
                previous = filter
                matrix = filter?.matrix() ?: identity
            }
            matrix
        }
    }

    type == Type.CubeLut -> lut?.table?.previewEffect(strength = { at(it)?.amount ?: 0 })
    else -> gpuEffect(at = at)
}