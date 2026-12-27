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

internal class VideoFrameHistory(
    private val preview: Boolean,
    exportSize: Int = 1
) {
    val size = if (preview) 3 else exportSize
    var index = 0
        private set
    val previousIndex get() = (index + size - 1) % size
    var previousUs = -1L
        private set
    private var currentUs = -1L
    private var earlierUs = -1L

    fun advance(timeUs: Long) {
        if (timeUs == currentUs) return
        if (timeUs < currentUs) {
            if (preview && timeUs == previousUs) {
                index = previousIndex
                currentUs = previousUs
                previousUs = earlierUs
                earlierUs = -1L
                return
            }
            clear()
        }
        index = (index + 1) % size
        earlierUs = previousUs
        previousUs = currentUs
        currentUs = timeUs
    }

    fun bypass(timeUs: Long) {
        if (timeUs != currentUs && timeUs != previousUs) clear()
    }

    fun clear() {
        currentUs = -1L
        previousUs = -1L
        earlierUs = -1L
    }
}