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

package com.t8rin.imagetoolbox.core.domain.image.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageFramesTest {

    private val frames = listOf("a", "b", "a", "c")

    @Test
    fun manualSelectionKeepsFrameOrderAndIgnoresInvalidOrRepeatedPositions() {
        val selection = ImageFrames.ManualSelection(listOf(4, 1, 0, 4, 3, 5))
        assertEquals(listOf("a", "a", "c"), selection.selectFrom(frames))
    }

    @Test
    fun selectingAllAndClearingSelection() {
        assertEquals(frames, ImageFrames.All.selectFrom(frames))
        assertEquals(
            emptyList<String>(),
            ImageFrames.ManualSelection(emptyList()).selectFrom(frames)
        )
    }
}