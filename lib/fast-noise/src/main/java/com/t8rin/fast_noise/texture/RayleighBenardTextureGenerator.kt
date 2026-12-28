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

data class RayleighBenardTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val cellDensity: Float = 0.70f,
    val convection: Float = 0.62f,
    val edgeSharpness: Float = 0.72f,
    val heatGlow: Float = 0.82f,
    val contrast: Float = 1.50f,
    val backgroundColor: Int = 0xFF180603.toInt(),
    val primaryColor: Int = 0xFF862208.toInt(),
    val secondaryColor: Int = 0xFFE76A16.toInt(),
    val highlightColor: Int = 0xFFFFEDA0.toInt()
) : ProceduralTextureParameters

class RayleighBenardTextureGenerator :
    NativeProceduralTextureGenerator<RayleighBenardTextureParameters>(TextureType.RAYLEIGH_BENARD) {
    override fun colors(parameters: RayleighBenardTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: RayleighBenardTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.cellDensity,
        parameters.convection,
        parameters.edgeSharpness,
        parameters.heatGlow,
        parameters.contrast
    )
}