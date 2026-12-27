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

import kotlin.math.ceil
import kotlin.math.roundToInt

enum class VideoSplitMode {
    Parts, Interval, Size, Points
}

internal val VideoInfo.frameDurationMs: Int
    get() = if (fps > 0) ceil(1000.0 / fps).toInt().coerceAtLeast(1) else 1

private fun VideoInfo.frameTimeMs(frame: Long): Long =
    if (fps > 0) (frame * 1000.0 / fps).toLong() else frame

internal val VideoInfo.splitIntervals: IntRange
    get() {
        val minimum = maxOf(frameTimeMs(1), (durationMs + 999) / 1000, 1L).toInt()
        val maximum = frameTimeMs(maxSplitParts - 1L).toInt()
        return minimum..maxOf(minimum, maximum)
    }

internal val VideoInfo.maxSplitSizeMb: Int
    get() = ((sizeBytes - 1) / (1024 * 1024)).toInt()

internal fun VideoParams.Split.interval(info: VideoInfo): Long {
    val range = info.splitIntervals
    return (intervalMs.takeIf { it > 0 } ?: (info.durationMs / 2))
        .coerceIn(range.first.toLong(), range.last.toLong())
}

internal fun VideoParams.Split.targetSizeMb(info: VideoInfo): Int =
    sizeMb.takeIf { it > 0 } ?: (info.maxSplitSizeMb / 2).coerceAtLeast(1)

internal val VideoInfo.maxSplitParts: Int
    get() = if (fps > 0) {
        (durationMs * fps.toDouble() / 1000).roundToInt().coerceAtLeast(1)
    } else durationMs.toInt().coerceAtLeast(1)

private fun VideoInfo.splitFrame(timeMs: Long): Int? {
    if (timeMs !in 1 until durationMs) return null
    val frame = if (fps > 0) ceil(timeMs * fps.toDouble() / 1000).toInt() else timeMs.toInt()
    return frame.takeIf { it in 1 until maxSplitParts }
}

internal fun VideoParams.Split.canAddPoint(info: VideoInfo, positionMs: Long): Boolean {
    val frame = info.splitFrame(positionMs) ?: return false
    return points.none { info.splitFrame(it) == frame }
}

internal fun VideoParams.Split.ranges(info: VideoInfo): List<VideoRange> {
    val durationMs = info.durationMs
    val cuts = when (mode) {
        VideoSplitMode.Points -> points.sorted()
        VideoSplitMode.Interval -> {
            val interval = interval(info)
            (interval until durationMs step interval).toList()
        }

        VideoSplitMode.Parts, VideoSplitMode.Size -> {
            val count = if (mode == VideoSplitMode.Size) {
                ceil(info.sizeBytes / (targetSizeMb(info) * 1024.0 * 1024)).toInt()
            } else parts
            val frames = info.maxSplitParts
            val total = count.coerceIn(1, frames)
            (1 until total).map { index ->
                info.frameTimeMs(frames.toLong() * index / total)
            }
        }
    }

    return buildList {
        var start = 0L
        var previousFrame = 0
        for (cut in cuts) {
            val frame = info.splitFrame(cut) ?: continue
            if (frame == previousFrame) continue
            add(
                VideoRange(
                    startMs = start,
                    endMs = cut
                )
            )
            start = cut
            previousFrame = frame
        }
        add(
            VideoRange(
                startMs = start,
                endMs = durationMs
            )
        )
    }
}