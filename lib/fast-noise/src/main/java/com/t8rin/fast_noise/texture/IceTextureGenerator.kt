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

data class IceTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.014f,
    val crackWidth: Float = 0.075f,
    val frost: Float = 0.48f,
    val depth: Float = 0.64f,
    val distortion: Float = 8f,
    val sparkle: Float = 0.32f,
    val deepColor: Int = 0xFF155A79.toInt(),
    val iceColor: Int = 0xFF79C8DC.toInt(),
    val frostColor: Int = 0xFFD8F4F5.toInt(),
    val crackColor: Int = 0xFFF5FFFF.toInt()
) : ProceduralTextureParameters

class IceTextureGenerator :
    NativeProceduralTextureGenerator<IceTextureParameters>(TextureType.ICE) {
    override fun colors(parameters: IceTextureParameters) = intArrayOf(
        parameters.deepColor,
        parameters.iceColor,
        parameters.frostColor,
        parameters.crackColor
    )

    override fun values(parameters: IceTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.crackWidth,
        parameters.frost,
        parameters.depth,
        parameters.distortion,
        parameters.sparkle
    )
}