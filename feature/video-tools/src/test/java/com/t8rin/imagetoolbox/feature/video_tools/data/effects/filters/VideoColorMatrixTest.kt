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

import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GrayscaleFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MatrixFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSepiaFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoColorMatrixTest {

    private val fixed = GeneratedVideoFilterCatalog.registrations
        .map { it.create(null) }
        .filter { it.transformation is MatrixFilter && it !is VideoFilter.Grayscale }

    private val UiVideoFilter<*>.matrix get() = (transformation as MatrixFilter).matrix()

    @Test
    fun colorGradesPreserveAlphaAndInterpolateFromIdentity() {
        for (filter in fixed) {
            val full = filter.matrix
            assertEquals(16, full.size)
            assertTrue(filter.serializationKey, full.all(Float::isFinite))
            assertEquals(1f, full[15], 0f)
            for (index in listOf(3, 7, 11)) assertEquals(0f, full[index], 0f)
            val neutral = filter.copy(filter.withSingleNumber(0f)).matrix
            val partial = filter.copy(filter.withSingleNumber(0.25f)).matrix
            for (i in full.indices) {
                val identity = if (i % 5 == 0) 1f else 0f
                assertEquals(identity, neutral[i], 0f)
                assertEquals(identity * 0.75f + full[i] * 0.25f, partial[i], 0.00001f)
            }
        }
    }

    @Test
    fun fixedGradesAreDistinct() {
        assertEquals(fixed.size, fixed.distinctBy { it.matrix.toList() }.size)
    }

    @Test
    fun grayscaleUsesAllThreeWeights() {
        val red = GrayscaleFilter(
            value = VideoFilterValues.grayscale(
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
            UiSepiaFilter().matrix,
            0.00001f
        )
    }
}