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

data class SolarGranulationTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val granuleDensity: Float = 0.72f,
    val convection: Float = 0.58f,
    val edgeSharpness: Float = 0.74f,
    val heatGlow: Float = 0.86f,
    val contrast: Float = 1.50f,
    val backgroundColor: Int = 0xFF1C0502.toInt(),
    val primaryColor: Int = 0xFF8B2108.toInt(),
    val secondaryColor: Int = 0xFFF06A12.toInt(),
    val highlightColor: Int = 0xFFFFF0A0.toInt()
) : ProceduralTextureParameters

class SolarGranulationTextureGenerator :
    NativeProceduralTextureGenerator<SolarGranulationTextureParameters>(TextureType.SOLAR_GRANULATION) {
    override fun colors(parameters: SolarGranulationTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: SolarGranulationTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.granuleDensity,
        parameters.convection,
        parameters.edgeSharpness,
        parameters.heatGlow,
        parameters.contrast
    )
}