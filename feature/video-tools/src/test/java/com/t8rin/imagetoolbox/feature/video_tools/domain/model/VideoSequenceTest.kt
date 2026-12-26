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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSequenceTest {

    private val portrait = VideoInfo(1080, 1920, 1000)
    private val photo = VideoInfo(4000, 3000, 3000, isImage = true)
    private val clips = listOf(VideoClip(portrait, "clip"), VideoClip(photo, "photo", 800))

    @Test
    fun automaticSizeFollowsTheFirstClipAfterReordering() {
        val original = VideoParams.Merge(clips = clips)
        val reversed = original.copy(clips = clips.reversed())
        assertEquals(1080 to 1920, original.outputSize(portrait))
        assertEquals(1920 to 1440, reversed.outputSize(portrait))
        assertEquals(1800L, reversed.durationMs)
        assertEquals(640 to 1440, reversed.copy(width = 640).outputSize(portrait))
        assertEquals(640 to 480, reversed.copy(width = 640, height = 480).outputSize(portrait))
    }

    @Test
    fun removingAShortClipExtendsTheCollageAndRestoresSingleVideoPlayback() {
        val shorter = VideoClip(portrait.copy(durationMs = 200), "short")
        val collage = VideoParams.Collage(clips = listOf(clips.first(), shorter))
        assertTrue(collage.multiVideo)
        assertEquals(200L, collage.durationMs)
        val single = collage.copy(clips = collage.clips.dropLast(1))
        assertFalse(single.multiVideo)
        assertEquals(1000L, single.durationMs)
    }

    @Test
    fun holdTimeAffectsPlaybackOnlyAfterSelectingAFrame() {
        val empty = VideoParams.Freeze()
        val selected = empty.copy(image = "still")
        assertEquals(empty.compositionKey, empty.copy(durationMs = 500).compositionKey)
        assertNotEquals(empty.compositionKey, selected.compositionKey)
        assertNotEquals(selected.compositionKey, selected.copy(durationMs = 500).compositionKey)
    }

    @Test
    fun frameSelectionTracksTheOriginalVideoAfterChangingHoldTime() {
        val freeze = VideoParams.Freeze(positionMs = 350, durationMs = 200, image = "still")
        assertEquals(349L, freeze.sourcePosition(349))
        assertEquals(350L, freeze.sourcePosition(350))
        assertEquals(350L, freeze.sourcePosition(550))
        assertEquals(351L, freeze.sourcePosition(551))
        assertEquals(350L, freeze.copy(durationMs = 500).sourcePosition(551))
        assertEquals(551L, freeze.copy(image = null).sourcePosition(551))
    }
}