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
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoRangeTest {

    private val video = VideoInfo(
        width = 320,
        height = 240,
        durationMs = 8000,
        fps = 24f
    )

    @Test
    fun switchingToAShorterVideoKeepsTheOriginalSelection() {
        val selection = VideoRange(
            startMs = 5000,
            endMs = 7200
        )
        val shorter = video.copy(durationMs = 2000)
        assertEquals(
            VideoRange(
                startMs = 1958,
                endMs = 2000
            ),
            selection.resolve(shorter)
        )
        assertEquals(
            VideoRange(
                startMs = 1966,
                endMs = 2000
            ),
            selection.resolve(shorter.copy(fps = 30f))
        )
        assertEquals(selection, selection.resolve(video))
    }

    @Test
    fun endFollowsEachVideoAndHonorsItsFrameDuration() {
        val selection = VideoRange(startMs = 1000)
        assertEquals(
            VideoRange(
                startMs = 1000,
                endMs = 8000
            ),
            selection.resolve(video)
        )
        assertEquals(
            VideoRange(
                startMs = 1000,
                endMs = 2000
            ),
            selection.resolve(video.copy(durationMs = 2000))
        )
        assertEquals(
            VideoRange(
                startMs = 0,
                endMs = 100
            ),
            VideoRange(
                startMs = 0,
                endMs = 42
            ).resolve(video.copy(fps = 10f))
        )
        assertEquals(
            VideoRange(
                startMs = 0,
                endMs = 30
            ),
            selection.resolve(video.copy(durationMs = 30))
        )
    }

    @Test
    fun watermarkStartsAtTheFirstSelectedFrameAndExcludesTheEnd() {
        val range = VideoRange(
            startMs = 1000,
            endMs = 2000
        )
        assertFalse(999L in range)
        assertTrue(1000L in range)
        assertTrue(1999L in range)
        assertFalse(2000L in range)
        assertTrue(2000L in VideoRange(startMs = 1000))
    }

    @Test
    fun changingTheSelectedVideoPreservesSharedSettings() {
        val params = VideoParams.ContactSheet(
            range = VideoRange(
                startMs = 1200,
                endMs = 5200
            ),
            columns = 6
        )
        val shorter = video.copy(durationMs = 2000)
        assertEquals(
            params.copy(
                range = VideoRange(
                    startMs = 1200,
                    endMs = 2000
                )
            ),
            params.copy(range = params.range.resolve(shorter))
        )
    }
}