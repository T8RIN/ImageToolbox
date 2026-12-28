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

data class CarbonFiberTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.010f,
    val weaveDensity: Float = 0.72f,
    val twill: Float = 0.3f,
    val fiberSharpness: Float = 0.82f,
    val sheen: Float = 0.34f,
    val contrast: Float = 1.65f,
    val backgroundColor: Int = 0xFF030405.toInt(),
    val primaryColor: Int = 0xFF15191C.toInt(),
    val secondaryColor: Int = 0xFF343B40.toInt(),
    val highlightColor: Int = 0xFF88949B.toInt()
) : ProceduralTextureParameters

class CarbonFiberTextureGenerator :
    NativeProceduralTextureGenerator<CarbonFiberTextureParameters>(TextureType.CARBON_FIBER) {
    override fun colors(parameters: CarbonFiberTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: CarbonFiberTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.weaveDensity,
        parameters.twill,
        parameters.fiberSharpness,
        parameters.sheen,
        parameters.contrast
    )
}