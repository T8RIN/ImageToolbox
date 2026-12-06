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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class NoiseSpectrumUnitTest {

    @Test
    fun noiseStatsDetectsConsistentVsInconsistentPatches() {
        val w = 128
        val h = 128
        val n = w * h

        // Uniform mild noise across all 16 (32x32) blocks
        val uniform = DoubleArray(n) { if (it % 2 == 0) 2.0 else -2.0 }
        val consistent = ForensicsStats.computeNoiseStats(uniform, uniform, uniform, w, h, 32)
        assertEquals(16, consistent.totalBlocks)
        assertTrue(consistent.isConsistent)
        assertEquals(0, consistent.anomalousBlocks)

        // Add high-noise spliced region in top-left 32x32 block
        val patched = uniform.copyOf()
        for (y in 0 until 32) {
            for (x in 0 until 32) {
                patched[y * w + x] = if ((x + y) % 2 == 0) 40.0 else -40.0
            }
        }
        val inconsistent = ForensicsStats.computeNoiseStats(patched, patched, patched, w, h, 32)
        assertFalse(inconsistent.isConsistent)
        assertTrue(inconsistent.cv > 0.6)
        assertTrue(inconsistent.anomalousBlocks >= 1)
    }

    @Test
    fun spectrumStatsClassifiesNaturalAndPeriodicPatterns() {
        val w = 128
        val h = 128
        val cx = w / 2.0
        val cy = h / 2.0
        val natural = DoubleArray(w * h) { i ->
            val x = i % w
            val y = i / w
            val r = hypot(x - cx, y - cy) / 64.0
            (1.0 - r.coerceIn(0.0, 1.0)) * 0.8 + 0.1
        }
        val natStats = ForensicsStats.computeSpectrumStats(natural, w, h)
        assertEquals(SpectrumVerdict.NATURAL, natStats.verdict)

        val periodic = natural.copyOf()
        // Inject 4 symmetric off-axis periodic spikes
        val spikes = listOf(20 to 20, 108 to 20, 20 to 108, 108 to 108)
        for ((sx, sy) in spikes) {
            periodic[sy * w + sx] = 5.0
        }
        val perStats = ForensicsStats.computeSpectrumStats(periodic, w, h)
        assertEquals(SpectrumVerdict.PERIODIC_PATTERNS, perStats.verdict)
        assertTrue(perStats.periodicPeaksCount >= 4)
    }
}
