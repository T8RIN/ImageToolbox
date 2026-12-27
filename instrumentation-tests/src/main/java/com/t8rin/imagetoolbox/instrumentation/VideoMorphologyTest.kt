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
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterValues
import com.t8rin.imagetoolbox.feature.filters.data.AndroidFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.data.decodeVideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.data.encodeVideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.ui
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
        val filters = listOf(
            Type.Dilation to FilterValues::dilation,
            Type.Erode to FilterValues::erode,
            Type.Opening to FilterValues::opening,
            Type.Closing to FilterValues::closing,
            Type.TopHat to FilterValues::topHat,
            Type.BlackHat to FilterValues::blackHat,
            Type.MorphologicalGradient to FilterValues::morphologicalGradient
        )

        suspend fun checkKernel(width: Int, circle: Boolean) {
            val layers = filters.map { [type, parameters] ->
                VideoFilter(
                    type = type,
                    parameters = parameters(width.toFloat(), circle)
                )
            }
            val library = VideoFilterLibrary(templates = mapOf("Small" to layers))
            val json = requireNotNull(parser.encodeVideoFilterLibrary(library))
            val restored = requireNotNull(
                parser.decodeVideoFilterLibrary(
                    json = json,
                    strict = true
                )
            )
            assertEquals(library, restored)
            for (layer in restored.templates.getValue("Small")) {
                val photo = requireNotNull(layer.type.ui.editor(layer))
                assertEquals(layer.parameters, photo.value)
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
                            width < 3 -> when (layer.type) {
                                Type.TopHat, Type.BlackHat, Type.MorphologicalGradient -> 0
                                else -> Color.red(input.getPixel(x, y))
                            }

                            else -> when (layer.type) {
                                Type.Dilation -> if (bright && inside) 200 else 100
                                Type.Erode -> if (!bright && inside) 0 else 100
                                Type.Opening -> if (!bright && center) 0 else 100
                                Type.Closing -> if (bright && center) 200 else 100
                                Type.TopHat -> if (bright && center) 100 else 0
                                Type.BlackHat -> if (!bright && center) 100 else 0
                                Type.MorphologicalGradient -> if (inside) 100 else 0
                                else -> error(layer.type)
                            }
                        }
                        assertEquals(
                            "${layer.type} size=$width circle=$circle ($x, $y)",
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