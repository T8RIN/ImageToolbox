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

package com.t8rin.crop.advanced.task

import kotlin.math.roundToInt

internal data class CropBounds(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

internal object CropBoundsCalculator {

    fun calculateScales(
        sourceWidth: Int,
        sourceHeight: Int,
        imageWidth: Float,
        imageHeight: Float,
        cropWidth: Float,
        cropHeight: Float,
        fixedAspectRatio: Boolean
    ): Pair<Float, Float> {
        // Both preview pixels and the displayed bounds can be rounded independently.
        val scaleX = imageWidth / sourceWidth
        val scaleY = imageHeight / sourceHeight
        if (!fixedAspectRatio) return scaleX to scaleY

        val scale = if (cropWidth / imageWidth >= cropHeight / imageHeight) scaleX else scaleY
        return scale to scale
    }

    fun calculate(
        cropLeft: Float,
        cropTop: Float,
        cropWidth: Float,
        cropHeight: Float,
        imageLeft: Float,
        imageTop: Float,
        scaleX: Float,
        scaleY: Float
    ): CropBounds = CropBounds(
        left = ((cropLeft - imageLeft) / scaleX).roundToInt(),
        top = ((cropTop - imageTop) / scaleY).roundToInt(),
        width = (cropWidth / scaleX).roundToInt().coerceAtLeast(1),
        height = (cropHeight / scaleY).roundToInt().coerceAtLeast(1)
    )
}