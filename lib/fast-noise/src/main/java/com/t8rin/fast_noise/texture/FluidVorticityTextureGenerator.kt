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

data class FluidVorticityTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val vortexDensity: Float = 0.72f,
    val turbulence: Float = 0.78f,
    val ridgeSharpness: Float = 0.70f,
    val glow: Float = 0.72f,
    val contrast: Float = 1.40f,
    val backgroundColor: Int = 0xFF071326.toInt(),
    val primaryColor: Int = 0xFF1655A2.toInt(),
    val secondaryColor: Int = 0xFFE44574.toInt(),
    val highlightColor: Int = 0xFFFFD36E.toInt()
) : ProceduralTextureParameters

class FluidVorticityTextureGenerator :
    NativeProceduralTextureGenerator<FluidVorticityTextureParameters>(TextureType.FLUID_VORTICITY) {
    override fun colors(parameters: FluidVorticityTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: FluidVorticityTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.vortexDensity,
        parameters.turbulence,
        parameters.ridgeSharpness,
        parameters.glow,
        parameters.contrast
    )
}