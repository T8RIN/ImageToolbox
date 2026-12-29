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

data class PolarMistTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.004f,
    val ribbons: Float = 7f,
    val distortion: Float = 34f,
    val glow: Float = 0.72f,
    val stars: Float = 0.2f,
    val contrast: Float = 1.32f,
    val skyColor: Int = 0xFF061227.toInt(),
    val greenColor: Int = 0xFF42D9A0.toInt(),
    val cyanColor: Int = 0xFF65E4E8.toInt(),
    val violetColor: Int = 0xFFA56DE2.toInt()
) : ProceduralTextureParameters

class PolarMistTextureGenerator :
    NativeProceduralTextureGenerator<PolarMistTextureParameters>(TextureType.POLAR_MIST) {
    override fun colors(parameters: PolarMistTextureParameters) = intArrayOf(
        parameters.skyColor,
        parameters.greenColor,
        parameters.cyanColor,
        parameters.violetColor
    )

    override fun values(parameters: PolarMistTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.ribbons,
        parameters.distortion,
        parameters.glow,
        parameters.stars,
        parameters.contrast
    )
}