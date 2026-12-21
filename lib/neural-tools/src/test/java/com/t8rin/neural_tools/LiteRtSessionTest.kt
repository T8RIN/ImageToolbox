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

package com.t8rin.neural_tools

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteRtSessionTest {

    @Test
    fun acceptsSmallRoundingErrors() {
        val reference = floatArrayOf(0f, 0.5f, 1f)
        assertTrue(LiteRtSession.matches(reference, floatArrayOf(0.001f, 0.498f, 1f)))
    }

    @Test
    fun rejectsBothAnIsolatedOutlierAndASystematicShift() {
        val reference = FloatArray(1024)
        val outlier = FloatArray(1024).apply { this[lastIndex] = 0.2f }
        assertFalse(LiteRtSession.matches(reference, outlier))
        assertFalse(LiteRtSession.matches(reference, FloatArray(1024) { 0.01f }))
    }

    @Test
    fun rejectsEmptyMismatchedAndNonFiniteResults() {
        val reference = floatArrayOf(0f)
        assertFalse(LiteRtSession.matches(floatArrayOf(), floatArrayOf()))
        assertFalse(LiteRtSession.matches(reference, FloatArray(2)))
        assertFalse(LiteRtSession.matches(reference, floatArrayOf(Float.NaN)))
        assertFalse(LiteRtSession.matches(floatArrayOf(Float.POSITIVE_INFINITY), reference))
    }
}