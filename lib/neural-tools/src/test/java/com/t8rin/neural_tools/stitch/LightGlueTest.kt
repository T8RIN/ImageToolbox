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

package com.t8rin.neural_tools.stitch

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.LongBuffer

class LightGlueTest {
    @Test
    fun skipsInvalidIndicesWithoutLosingValidMatches() {
        val source = LightGlue.Features(floatArrayOf(), floatArrayOf(1f, 2f), floatArrayOf())
        val target =
            LightGlue.Features(floatArrayOf(), floatArrayOf(3f, 4f, 5f, 6f), floatArrayOf())
        val pairs = LongBuffer.wrap(longArrayOf(-1, 0, 0, 2, 1L shl 32, 0, 0, 1, 0, 0))

        assertEquals(
            listOf(LightGlue.Match(1f, 2f, 5f, 6f), LightGlue.Match(1f, 2f, 3f, 4f)),
            source.matchesWith(target, pairs)
        )
    }
}