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

package com.t8rin.imagetoolbox.instrumentation

import android.graphics.Color
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.filters.data.AndroidFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.ui
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoDitheringTest {

    @Test
    fun orderedDitheringMatchesPhotoAcrossTileBoundaries() = runBlocking(Dispatchers.Default) {
        val provider = AndroidFilterProvider()
        val size = IntegerSize(
            width = 128,
            height = 96
        )
        val pixels = IntArray(size.width * size.height) { index ->
            val x = index % size.width
            val y = index / size.width
            Color.rgb(
                (x * 7 + y * 11) % 256,
                (x * 5 + y * 13) % 256,
                (x * 3 + y * 17) % 256
            )
        }

        fun source() = createBitmap(
            width = size.width,
            height = size.height
        ).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }

        val filters = listOf(
            Type.SimpleThresholdDithering,
            Type.BayerTwoDithering,
            Type.BayerThreeDithering,
            Type.BayerFourDithering,
            Type.BayerEightDithering,
            Type.BayerSixteenDithering,
            Type.Clustered2x2Dithering,
            Type.Clustered4x4Dithering,
            Type.Clustered8x8Dithering,
            Type.ClusteredDotDithering,
            Type.HorizontalLinesDithering,
            Type.VerticalLinesDithering,
            Type.DiagonalLinesDithering,
            Type.CrosshatchMatrixDithering,
            Type.WaveLinesDithering,
            Type.HexagonalDotDithering,
            Type.SpiralHalftoneDithering,
            Type.DiamondDithering,
            Type.BlueNoiseDithering
        )
        for (type in filters) {
            val layer = type.newFilter()
            val photo = requireNotNull(type.ui.editor(layer))
            val expected = provider.filterToTransformation(photo).transform(
                input = source(),
                size = size
            )
            val actual = VideoFilterThumbnail(layer).transform(
                input = source(),
                size = size
            )
            assertTrue(type.name, expected.sameAs(actual))
        }
    }
}