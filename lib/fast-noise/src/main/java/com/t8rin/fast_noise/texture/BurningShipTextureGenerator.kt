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

package com.t8rin.fast_noise.texture

import com.t8rin.fast_noise.texture.internal.TextureType

data class BurningShipTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.0035f,
    val iterationDetail: Float = 0.82f,
    val centerOffset: Float = 0.44f,
    val boundarySharpness: Float = 0.86f,
    val glow: Float = 0.62f,
    val contrast: Float = 1.7f,
    val backgroundColor: Int = 0xFF050207.toInt(),
    val primaryColor: Int = 0xFF5A1728.toInt(),
    val secondaryColor: Int = 0xFFE54522.toInt(),
    val highlightColor: Int = 0xFFFFD56A.toInt()
) : ProceduralTextureParameters

class BurningShipTextureGenerator :
    NativeProceduralTextureGenerator<BurningShipTextureParameters>(TextureType.BURNING_SHIP) {
    override fun colors(parameters: BurningShipTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: BurningShipTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.iterationDetail,
        parameters.centerOffset,
        parameters.boundarySharpness,
        parameters.glow,
        parameters.contrast
    )
}