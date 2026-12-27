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

data class VideoTransition(
    val type: Type = Type.None,
    val durationMs: Int = 500,
    val smooth: Boolean = true
) {
    companion object {
        const val MAX_DURATION_MS = 5000L
    }

    enum class Type {
        None, Crossfade, PushLeft, PushUp, SlideLeft, SlideUp, Zoom, Spin, FadeBlack
    }
}

internal class TransitionTimeline(
    val clips: List<VideoClip>,
    default: VideoTransition,
    overrides: Map<String, VideoTransition>
) {
    private val transitions = clips.dropLast(1).map { overrides[it.uri] ?: default }

    val cuts = transitions.mapIndexed { index, transition ->
        val duration = if (transition.type == VideoTransition.Type.None) 0
        else transition.durationMs.coerceIn(0, maximumDuration(index))
        transition.copy(durationMs = duration)
    }

    fun maximumDuration(index: Int): Int {
        fun available(clip: VideoClip, adjacent: Int): Long {
            if (clip.info.isImage) return VideoTransition.MAX_DURATION_MS
            val other = transitions.getOrNull(adjacent)
            if (other == null || other.type == VideoTransition.Type.None) return clip.durationMs
            return maxOf(clip.durationMs / 2, clip.durationMs - other.durationMs)
        }

        return minOf(
            VideoTransition.MAX_DURATION_MS,
            available(
                clip = clips[index],
                adjacent = index - 1
            ),
            available(
                clip = clips[index + 1],
                adjacent = index + 1
            )
        ).toInt()
    }

    fun minimumSlideDuration(index: Int): Long =
        maxOf(100L, overlap(index - 1).toLong() + overlap(index))

    fun clipDuration(index: Int): Long {
        val clip = clips[index]
        if (!clip.info.isImage) return clip.durationMs
        return maxOf(clip.durationMs, minimumSlideDuration(index))
    }

    val playlist = if (clips.isEmpty()) null else VideoPlaylist(
        clips.indices.map { clipDuration(it) - overlap(it) }
    )

    val durationMs: Long get() = playlist?.durationMs ?: 0L

    fun overlap(index: Int): Int = cuts.getOrNull(index)?.durationMs ?: 0

    fun videoStartBetween(previousMs: Long, timeMs: Long): Long? {
        val playlist = playlist ?: return null
        val index = playlist.positionAt(timeMs).first
        val start = playlist.starts[index]
        if (start <= previousMs || clips[index].info.isImage) return null
        val previous = index - 2
        if (previous < 0 || clips[previous].info.isImage) return start
        return start.takeIf { playlist.starts[previous] + clipDuration(previous) < it }
    }

    fun previewRange(index: Int): LongRange {
        val starts = requireNotNull(playlist).starts
        val join = starts[index + 1]
        val previousEnd = starts[index] + overlap(index - 1)
        val nextStart = starts.getOrNull(index + 2) ?: durationMs
        val from = if (overlap(index) > 0) join else maxOf(previousEnd, join - 500)
        val to = minOf(nextStart - 1, join + overlap(index) + 500)
        return from..maxOf(from, to)
    }

    fun fade(index: Int) = VideoFade(
        inMs = overlap(index - 1),
        outMs = overlap(index)
    )
}