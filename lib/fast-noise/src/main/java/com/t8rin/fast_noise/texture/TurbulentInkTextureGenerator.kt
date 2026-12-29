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

data class TurbulentInkTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val ribbonDensity: Float = 0.70f,
    val turbulence: Float = 0.78f,
    val edgeSharpness: Float = 0.68f,
    val bleed: Float = 0.62f,
    val contrast: Float = 1.40f,
    val backgroundColor: Int = 0xFFF0E8D8.toInt(),
    val primaryColor: Int = 0xFF174A72.toInt(),
    val secondaryColor: Int = 0xFF9E284F.toInt(),
    val highlightColor: Int = 0xFF171629.toInt()
) : ProceduralTextureParameters

class TurbulentInkTextureGenerator :
    NativeProceduralTextureGenerator<TurbulentInkTextureParameters>(TextureType.TURBULENT_INK) {
    override fun colors(parameters: TurbulentInkTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: TurbulentInkTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.ribbonDensity,
        parameters.turbulence,
        parameters.edgeSharpness,
        parameters.bleed,
        parameters.contrast
    )
}