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
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.feature.filters.data.AndroidFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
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
            VideoFilter.SimpleThresholdDithering::class,
            VideoFilter.BayerTwoDithering::class,
            VideoFilter.BayerThreeDithering::class,
            VideoFilter.BayerFourDithering::class,
            VideoFilter.BayerEightDithering::class,
            VideoFilter.BayerSixteenDithering::class,
            VideoFilter.Clustered2x2Dithering::class,
            VideoFilter.Clustered4x4Dithering::class,
            VideoFilter.Clustered8x8Dithering::class,
            VideoFilter.ClusteredDotDithering::class,
            VideoFilter.HorizontalLinesDithering::class,
            VideoFilter.VerticalLinesDithering::class,
            VideoFilter.DiagonalLinesDithering::class,
            VideoFilter.CrosshatchMatrixDithering::class,
            VideoFilter.WaveLinesDithering::class,
            VideoFilter.HexagonalDotDithering::class,
            VideoFilter.SpiralHalftoneDithering::class,
            VideoFilter.DiamondDithering::class,
            VideoFilter.BlueNoiseDithering::class
        )
        for (type in filters) {
            val filter = GeneratedVideoFilterCatalog.create(type)
            val photo = UiFilter.Group.Dithering.filters(canAddTemplates = true)
                .single { it.title == filter.title }
                .copy(filter.value)
            val expected = provider.filterToTransformation(photo).transform(
                input = source(),
                size = size
            )
            val actual = VideoFilterThumbnail(filter.transformation).transform(
                input = source(),
                size = size
            )
            assertTrue(filter.serializationKey, expected.sameAs(actual))
        }
    }
}