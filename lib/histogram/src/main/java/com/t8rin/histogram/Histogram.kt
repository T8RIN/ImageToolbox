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

package com.t8rin.histogram

import android.graphics.Bitmap
import com.t8rin.trickle.HistogramGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

data class Histogram(
    val redData: List<Double>,
    val greenData: List<Double>,
    val blueData: List<Double>,
    val brightnessData: List<Double>
) {
    companion object {
        val Empty by lazy {
            Histogram(
                redData = listOf(0.0, 0.0),
                greenData = listOf(0.0, 0.0),
                blueData = listOf(0.0, 0.0),
                brightnessData = listOf(0.0, 0.0)
            )
        }

        suspend fun from(
            bitmap: Bitmap
        ): Histogram = runInterruptible(Dispatchers.Default) {
            val data = HistogramGenerator.generate(bitmap).map { floats ->
                floats.map { it.toDouble() }
            }

            val [redData, greenData, blueData, whiteData] = data

            Histogram(
                redData = redData,
                greenData = greenData,
                blueData = blueData,
                brightnessData = whiteData
            )
        }
    }
}