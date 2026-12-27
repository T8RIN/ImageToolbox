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

data class VideoRange(
    val startMs: Long = 0,
    val endMs: Long = 0
)

internal operator fun VideoRange.contains(timeMs: Long): Boolean =
    timeMs >= startMs && (endMs == 0L || timeMs < endMs)

internal val VideoParams.range: VideoRange?
    get() = when (this) {
        is VideoParams.Trim -> range
        is VideoParams.Filters -> range
        is VideoParams.Speed -> range.takeIf { variable }
        is VideoParams.Images -> range.takeUnless { mode == VideoFrameMode.Selected }
        is VideoParams.ContactSheet -> range
        is VideoParams.ToAnimation -> range
        is VideoParams.Watermark -> range
        else -> null
    }

internal fun VideoRange.resolve(info: VideoInfo): VideoRange {
    val minimum = info.frameDurationMs.toLong().coerceAtMost(info.durationMs)
    val start = startMs.coerceIn(0, info.durationMs - minimum)
    val end = endMs.takeIf { it > 0 }?.coerceIn(start + minimum, info.durationMs) ?: info.durationMs
    return if (start == startMs && end == endMs) this else VideoRange(
        startMs = start,
        endMs = end
    )
}

internal fun Long.videoTime(withMillis: Boolean = true): String = buildString {
    fun appendPart(number: Long) = append(number.toString().padStart(2, '0'))
    if (this@videoTime >= 3_600_000) {
        appendPart(this@videoTime / 3_600_000)
        append(':')
    }
    appendPart(this@videoTime / 60_000 % 60)
    append(':')
    appendPart(this@videoTime / 1000 % 60)
    if (withMillis) {
        append('.')
        append((this@videoTime % 1000).toString().padStart(3, '0'))
    }
}