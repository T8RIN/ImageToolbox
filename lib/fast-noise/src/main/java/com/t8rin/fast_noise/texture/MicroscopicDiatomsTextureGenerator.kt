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

data class MicroscopicDiatomsTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val colonyDensity: Float = 0.62f,
    val shellVariation: Float = 0.30f,
    val poreSharpness: Float = 0.74f,
    val luminescence: Float = 0.58f,
    val contrast: Float = 1.35f,
    val backgroundColor: Int = 0xFF082431.toInt(),
    val primaryColor: Int = 0xFF1E7181.toInt(),
    val secondaryColor: Int = 0xFF74D8C9.toInt(),
    val highlightColor: Int = 0xFFD9C8FF.toInt()
) : ProceduralTextureParameters

class MicroscopicDiatomsTextureGenerator :
    NativeProceduralTextureGenerator<MicroscopicDiatomsTextureParameters>(TextureType.MICROSCOPIC_DIATOMS) {
    override fun colors(parameters: MicroscopicDiatomsTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: MicroscopicDiatomsTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.colonyDensity,
        parameters.shellVariation,
        parameters.poreSharpness,
        parameters.luminescence,
        parameters.contrast
    )
}