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

import com.t8rin.imagetoolbox.core.filters.domain.model.params.GrayscaleParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoColorMatrixTest {

    @Test
    fun colorGradesPreserveAlphaAndInterpolateFromIdentity() {
        for (type in Type.entries.filter { it.isMatrix }) {
            val layer = VideoFilter(
                type = type,
                parameters = if (type == Type.Grayscale) {
                    GrayscaleParams(
                        colorRed = 0.2f,
                        colorGreen = 0.7f,
                        colorBlue = 0.1f
                    )
                } else null
            )
            val full = layer.matrix()
            assertEquals(16, full.size)
            assertTrue(type.name, full.all(Float::isFinite))
            assertEquals(1f, full[15], 0f)
            for (index in listOf(3, 7, 11)) assertEquals(0f, full[index], 0f)
            val neutral = layer.copy(amount = 0).matrix()
            val partial = layer.copy(amount = 25).matrix()
            for (i in full.indices) {
                val identity = if (i % 5 == 0) 1f else 0f
                assertEquals(identity, neutral[i], 0f)
                assertEquals(identity * 0.75f + full[i] * 0.25f, partial[i], 0.00001f)
            }
        }
    }

    @Test
    fun fixedGradesAreDistinct() {
        val fixed = Type.entries.filter { it.isMatrix && it != Type.Grayscale }
        assertEquals(fixed.size, fixed.distinctBy { VideoFilter(it).matrix().toList() }.size)
    }

    @Test
    fun grayscaleUsesAllThreeWeights() {
        val red = VideoFilter(
            type = Type.Grayscale,
            parameters = GrayscaleParams(
                colorRed = 1f,
                colorGreen = 0f,
                colorBlue = 0f
            )
        )
        assertArrayEquals(
            floatArrayOf(
                1f, 1f, 1f, 0f,
                0f, 0f, 0f, 0f,
                0f, 0f, 0f, 0f,
                0f, 0f, 0f, 1f
            ),
            red.matrix(),
            0f
        )
    }

    @Test
    fun sepiaStoresTheRgbOutputOfEachPrimaryAsOneColumn() {
        assertArrayEquals(
            floatArrayOf(
                0.393f, 0.349f, 0.272f, 0f,
                0.769f, 0.686f, 0.534f, 0f,
                0.189f, 0.168f, 0.131f, 0f,
                0f, 0f, 0f, 1f
            ),
            VideoFilter(
                type = Type.Sepia,
                amount = 100
            ).matrix(),
            0.00001f
        )
    }
}