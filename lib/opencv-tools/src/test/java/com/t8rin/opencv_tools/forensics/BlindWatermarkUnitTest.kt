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

package com.t8rin.opencv_tools.forensics

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class BlindWatermarkUnitTest {

    @Test
    fun blindWatermarkStringBitRoundTripHandlesEmptyAndUnicode() {
        assertEquals(0, BlindWatermarkCodec.stringToBits("").size)
        val bits = BlindWatermarkCodec.stringToBits("ImageToolbox 2026 Blind Watermark")
        val asDoubles = DoubleArray(bits.size) { if (bits[it]) 1.0 else 0.0 }
        assertEquals("ImageToolbox 2026 Blind Watermark", BlindWatermarkCodec.bitsToString(asDoubles))
    }

    @Test
    fun numpyRandomStateMatchesPythonReference() {
        val r1 = NumpyRandomState(1L)
        val idx = IntArray(10) { it }
        r1.shuffle(idx)
        assertArrayEquals(intArrayOf(2, 9, 6, 4, 0, 3, 1, 7, 8, 5), idx)

        val r2 = NumpyRandomState(42L)
        val argsort = r2.randomArgsortRows(2, 16)
        assertArrayEquals(
            intArrayOf(10, 6, 5, 4, 14, 15, 13, 0, 3, 8, 9, 2, 12, 7, 1, 11),
            argsort[0]
        )
        assertArrayEquals(
            intArrayOf(13, 5, 15, 10, 3, 6, 0, 7, 2, 8, 11, 1, 12, 14, 4, 9),
            argsort[1]
        )
    }
}
