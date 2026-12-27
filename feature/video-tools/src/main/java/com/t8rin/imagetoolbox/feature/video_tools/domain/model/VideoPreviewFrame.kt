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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

internal data class VideoPreviewFrame(
    val params: VideoParams,
    val pausedPositionMs: Long? = null
)

internal fun VideoParams.previewStartMs(
    info: VideoInfo,
    positionMs: Long,
    durationMs: Long
): Long {
    if (!multiVideo) return positionMs

    val frameMs = when (this) {
        is VideoParams.Merge -> clips.last().info.frameDurationMs
        is VideoParams.Sequence -> clips.maxOf { it.info.frameDurationMs }
        is VideoParams.Overlay -> maxOf(info.frameDurationMs, this.info?.frameDurationMs ?: 0)
        is VideoParams.Filters -> {
            val background = layers[backgroundIndex].chromaKey?.background
            maxOf(info.frameDurationMs, background?.info?.frameDurationMs ?: 0)
        }

        else -> info.frameDurationMs
    }
    return positionMs.coerceAtMost((durationMs - frameMs).coerceAtLeast(0L))
}