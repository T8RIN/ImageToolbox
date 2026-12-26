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

class VideoSplitTest {

    private val info = VideoInfo(width = 320, height = 240, durationMs = 2000, fps = 30f)

    @Test
    fun customCutsAreOrderedAndIgnoreDuplicatesAndEndpoints() {
        val params = VideoParams.Split(
            mode = VideoSplitMode.Points,
            points = listOf(1850, 0, 400, 1850, 2000, 2400)
        )
        assertEquals(
            listOf(VideoRange(0, 400), VideoRange(400, 1850), VideoRange(1850, 2000)),
            params.ranges(info)
        )
    }

    @Test
    fun cutsWithTheSameNextFrameCannotCreateAnEmptyClip() {
        val params = VideoParams.Split(mode = VideoSplitMode.Points, points = listOf(67))
        assertFalse(params.canAddPoint(info, 0))
        assertFalse(params.canAddPoint(info, 100))
        assertFalse(params.canAddPoint(info, 1999))
        assertTrue(params.canAddPoint(info, 101))
        assertEquals(
            listOf(VideoRange(0, 67), VideoRange(67, 2000)),
            params.copy(points = listOf(100, 67, 1999)).ranges(info)
        )
    }

    @Test
    fun twoFramesCanBeSplitEvenWhenTheirDurationIsRoundedDown() {
        for (fps in listOf(24f, 30f, 60f)) {
            val input = info.copy(durationMs = (2000 / fps).toLong(), fps = fps)
            val cut = (1000 / fps).toLong()
            val expected = listOf(VideoRange(0, cut), VideoRange(cut, input.durationMs))
            assertEquals(expected, VideoParams.Split().ranges(input))
            val interval = VideoParams.Split(mode = VideoSplitMode.Interval, intervalMs = cut)
            val manual = VideoParams.Split(mode = VideoSplitMode.Points)
            assertEquals(expected, interval.ranges(input))
            assertTrue(manual.canAddPoint(input, cut))

            val single = input.copy(durationMs = cut)
            assertFalse(manual.canAddPoint(single, cut / 2))
            assertEquals(listOf(VideoRange(0, cut)), VideoParams.Split().ranges(single))
        }
    }

    @Test
    fun automaticCutsLeaveOneFrameForEachPartWhenDurationRoundsUp() {
        val input = info.copy(durationMs = 68, sizeBytes = 1_500_000)
        val expected = listOf(VideoRange(0, 33), VideoRange(33, 68))
        assertEquals(33..33, input.splitIntervals)
        assertEquals(1, input.maxSplitSizeMb)
        assertEquals(expected, VideoParams.Split().ranges(input))
        assertEquals(expected, VideoParams.Split(mode = VideoSplitMode.Interval).ranges(input))
        assertEquals(expected, VideoParams.Split(mode = VideoSplitMode.Size).ranges(input))
        assertEquals(
            listOf(VideoRange(0, 33), VideoRange(33, 66), VideoRange(66, 102)),
            VideoParams.Split(parts = 3).ranges(input.copy(durationMs = 102))
        )
    }

    @Test
    fun fractionalFpsDoesNotMergeAdjacentParts() {
        val input = info.copy(durationMs = 976, fps = 59.94f)
        val ranges = VideoParams.Split(parts = 58).ranges(input)
        assertEquals(58, ranges.size)
        assertEquals(input.durationMs, ranges.last().endMs)
    }

    @Test
    fun countAndSizeCoverTheWholeInput() {
        val expected = listOf(VideoRange(0, 333), VideoRange(333, 666), VideoRange(666, 1000))
        val input = info.copy(durationMs = 1000, sizeBytes = 5L * 1024 * 1024)
        assertEquals(expected, VideoParams.Split(parts = 3).ranges(input))
        assertEquals(
            expected,
            VideoParams.Split(mode = VideoSplitMode.Size, sizeMb = 2).ranges(input)
        )
    }

    @Test
    fun changingModePreservesEachSelectionAndUsesOnlyTheActiveOne() {
        val input = info.copy(sizeBytes = 5L * 1024 * 1024)
        val manual = VideoParams.Split(mode = VideoSplitMode.Points, points = listOf(400, 1200))
        val interval = manual.copy(mode = VideoSplitMode.Interval, intervalMs = 500)
        val size = interval.copy(mode = VideoSplitMode.Size, sizeMb = 1)
        val parts = size.copy(mode = VideoSplitMode.Parts, parts = 2)
        assertEquals(2, parts.ranges(input).size)
        assertEquals(5, parts.copy(mode = VideoSplitMode.Size).ranges(input).size)
        assertEquals(4, parts.copy(mode = VideoSplitMode.Interval).ranges(input).size)
        val restored = parts.copy(mode = VideoSplitMode.Points)
        assertEquals(manual.ranges(input), restored.ranges(input))
        assertEquals(listOf(VideoRange(0, 2000)), restored.copy(points = emptyList()).ranges(input))
    }

    @Test
    fun lastIntervalIsClippedToDuration() {
        val params = VideoParams.Split(mode = VideoSplitMode.Interval, intervalMs = 600)
        assertEquals(
            listOf(VideoRange(0, 600), VideoRange(600, 1200), VideoRange(1200, 1400)),
            params.ranges(info.copy(durationMs = 1400))
        )
        assertEquals(
            listOf(VideoRange(0, 600), VideoRange(600, 1200)),
            params.ranges(info.copy(durationMs = 1200))
        )
    }

    @Test
    fun intervalKeepsSubFrameTailWithPreviousClip() {
        val params = VideoParams.Split(mode = VideoSplitMode.Interval, intervalMs = 3333)
        assertEquals(
            listOf(VideoRange(0, 3333), VideoRange(3333, 6666), VideoRange(6666, 10000)),
            params.ranges(info.copy(durationMs = 10000))
        )
        assertEquals(
            VideoRange(9999, 10032),
            params.ranges(info.copy(durationMs = 10032)).last()
        )
    }
}