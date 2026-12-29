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
import com.t8rin.imagetoolbox.core.data.testJsonParser
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.feature.filters.data.AndroidFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.data.decodeVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.data.encodeVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

class VideoMorphologyTest {

    @Test
    fun smallKernelsKeepTheirShapeAfterTemplateRestore() = runBlocking(Dispatchers.Default) {
        val provider = AndroidFilterProvider()
        val parser = testJsonParser()
        val size = IntegerSize(
            width = 24,
            height = 16
        )
        val kernels = listOf(
            VideoFilter.Dilation::class to VideoFilterValues::dilation,
            VideoFilter.Erode::class to VideoFilterValues::erode,
            VideoFilter.Opening::class to VideoFilterValues::opening,
            VideoFilter.Closing::class to VideoFilterValues::closing,
            VideoFilter.TopHat::class to VideoFilterValues::topHat,
            VideoFilter.BlackHat::class to VideoFilterValues::blackHat,
            VideoFilter.MorphologicalGradient::class to VideoFilterValues::morphologicalGradient
        )

        suspend fun checkKernel(width: Int, circle: Boolean) {
            val filters = kernels.map { [type, parameters] ->
                GeneratedVideoFilterCatalog.create(type, parameters(width.toFloat(), circle))
            }
            val template = TemplateFilter("Small", filters)
            val json = requireNotNull(parser.encodeVideoFilterTemplates(listOf(template)))
            val restored = requireNotNull(
                parser.decodeVideoFilterTemplates(
                    json = json,
                    strict = true
                )
            )
            assertEquals(template.name, restored.single().name)
            val saved = restored.single().filters
            assertEquals(filters.size, saved.size)
            for ([index, filter] in saved.withIndex()) {
                val original = filters[index]
                assertEquals(original::class, filter::class)
                assertEquals(original.value, filter.value)
                assertEquals(original.isVisible, filter.isVisible)
                val photo = UiFilter.Group.Effects.filters(canAddTemplates = true)
                    .single { it.title == original.title }
                    .copy(filter.value)
                assertEquals(
                    requireNotNull(parser.toJson(filter.value, filter.value.javaClass)),
                    parser.toJson(photo.value, photo.value.javaClass)
                )
                val input = createBitmap(
                    width = size.width,
                    height = size.height
                ).apply {
                    eraseColor(Color.rgb(100, 100, 100))
                    setPixel(6, 8, Color.rgb(200, 200, 200))
                    setPixel(18, 8, Color.BLACK)
                }
                val result = provider.filterToTransformation(photo).transform(
                    input = input,
                    size = size
                )
                for (y in 6..10) {
                    for (x in 4..20) {
                        val dx = minOf(abs(x - 6), abs(x - 18))
                        val dy = abs(y - 8)
                        val center = dx == 0 && dy == 0
                        val bright = x < 12
                        val inside = when {
                            width < 3 -> center
                            circle && width < 5 -> dx + dy <= 1
                            else -> maxOf(dx, dy) <= 1
                        }
                        val expected = when {
                            width < 3 -> when (filter) {
                                is VideoFilter.TopHat, is VideoFilter.BlackHat,
                                is VideoFilter.MorphologicalGradient -> 0
                                else -> Color.red(input.getPixel(x, y))
                            }

                            else -> when (filter) {
                                is VideoFilter.Dilation -> if (bright && inside) 200 else 100
                                is VideoFilter.Erode -> if (!bright && inside) 0 else 100
                                is VideoFilter.Opening -> if (!bright && center) 0 else 100
                                is VideoFilter.Closing -> if (bright && center) 200 else 100
                                is VideoFilter.TopHat -> if (bright && center) 100 else 0
                                is VideoFilter.BlackHat -> if (!bright && center) 100 else 0
                                is VideoFilter.MorphologicalGradient -> if (inside) 100 else 0
                                else -> error(original.serializationKey)
                            }
                        }
                        assertEquals(
                            "${original.serializationKey} size=$width circle=$circle ($x, $y)",
                            expected,
                            Color.red(result.getPixel(x, y))
                        )
                    }
                }
            }
        }

        for (width in 1..5) checkKernel(
            width = width,
            circle = true
        )
        checkKernel(
            width = 3,
            circle = false
        )
    }
}