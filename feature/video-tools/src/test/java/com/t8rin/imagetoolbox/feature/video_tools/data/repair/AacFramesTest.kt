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

package com.t8rin.imagetoolbox.feature.video_tools.data.repair

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AacFramesTest {

    @Test
    fun detectsMonoFramesWithDifferentFillAndEndPadding() {
        val first = "00c82a028380".hexToByteArray()
        val second = "00c83503eb184438".hexToByteArray()
        val third = "00c83503eb190429696978".hexToByteArray()
        val data = first + second + third + second + first

        val frames = requireNotNull(AacFrames.detect(data))
        assertEquals(1, frames.channels)
        assertEquals(8, frames.averageSize)
        assertEquals(listOf(6, 8, 11, 8, 6), frames.split(data))
    }

    @Test
    fun detectsStereoAndKeepsOnlyCompleteFramesWhenRecordingStops() {
        val first = "211a83207d61903eb1c0".hexToByteArray()
        val second = "211a83207d61903eb1844380".hexToByteArray()
        val third = "211a83207d61903eb1904296969780".hexToByteArray()
        val data = first + second + third + second

        val frames = requireNotNull(AacFrames.detect(data))
        assertEquals(2, frames.channels)
        assertEquals(listOf(10, 12, 15, 12), frames.split(data + first.copyOf(6)))
        assertTrue(AacFrames(1, 12).split(data).isEmpty())
    }

    @Test
    fun partialPacketWithAnEndPatternDoesNotExtendAConstantBitrateTrack() {
        val frame = "211a83207d61903eb1904296969780".hexToByteArray()
        val data = frame + frame + frame + frame + frame
        val frames = AacFrames(channels = 2, averageSize = frame.size)
        val expected = List(5) { frame.size }
        assertEquals(expected, frames.split(data + frame.copyOf(1)))
        assertEquals(expected, frames.split(data + frame.copyOf(8)))
    }

    @Test
    fun rejectsBadSectionLengthsMissingEndAndInsufficientEvidence() {
        val frames = AacFrames(channels = 1, averageSize = 6)
        assertTrue(frames.split("00c83503ef1c".hexToByteArray()).isEmpty())
        assertTrue(frames.split("00c83503eb10".hexToByteArray()).isEmpty())
        assertNull(AacFrames.detect("00c83503eb1c".hexToByteArray()))
        assertNull(AacFrames.detect(ByteArray(1024)))
    }
}