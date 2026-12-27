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

internal fun VideoParams.Trim.selection(durationMs: Long): List<VideoRange> = buildList {
    (intervals + range).sortedBy { it.startMs }.forEach { interval ->
        val start = interval.startMs
        val end = interval.endMs.takeIf { it > 0 }?.coerceAtMost(durationMs) ?: durationMs
        require(start in 0 until end)
        val previous = lastOrNull()
        if (previous != null && start <= previous.endMs) {
            this[lastIndex] = previous.copy(endMs = maxOf(previous.endMs, end))
        } else {
            add(
                VideoRange(
                    startMs = start,
                    endMs = end
                )
            )
        }
    }
}

internal fun List<VideoRange>.gaps(durationMs: Long): List<VideoRange> = buildList {
    var start = 0L
    this@gaps.forEach {
        if (start < it.startMs) add(
            VideoRange(
                startMs = start,
                endMs = it.startMs
            )
        )
        start = it.endMs
    }
    if (start < durationMs) add(VideoRange(start))
}

internal fun VideoParams.Cut.ranges(durationMs: Long): List<VideoRange> = when (this) {
    is VideoParams.Silence -> {
        require(analysis != null && removedMs < durationMs)
        cuts.gaps(durationMs)
    }

    is VideoParams.Trim -> trimmedRanges(durationMs)
}

private fun VideoParams.Trim.trimmedRanges(durationMs: Long): List<VideoRange> {
    val selected = selection(durationMs)
    if (!remove) return selected
    return selected.gaps(durationMs).also { require(it.isNotEmpty()) }
}