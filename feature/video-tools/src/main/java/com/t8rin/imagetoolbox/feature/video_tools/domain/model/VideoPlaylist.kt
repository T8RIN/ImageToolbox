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

internal class VideoPlaylist(durations: List<Long>) {

    val durationMs: Long
    val starts: List<Long>

    init {
        require(durations.isNotEmpty())
        val offsets = ArrayList<Long>(durations.size)
        durationMs = durations.fold(0L) { total, duration ->
            require(duration >= 0)
            offsets.add(total)
            total + duration
        }
        require(durationMs > 0)
        starts = offsets
    }

    fun positionAt(timeMs: Long): Pair<Int, Long> {
        val time = timeMs.coerceIn(0, durationMs - 1)
        var index = starts.binarySearch(time).let { if (it < 0) -it - 2 else it }
        while (starts.getOrNull(index + 1) == time) index++
        return index to time - starts[index]
    }
}