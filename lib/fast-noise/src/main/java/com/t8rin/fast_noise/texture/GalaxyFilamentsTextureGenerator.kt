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

data class GalaxyFilamentsTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val filamentDensity: Float = 0.78f,
    val turbulence: Float = 0.7f,
    val filamentSharpness: Float = 0.84f,
    val starGlow: Float = 0.72f,
    val contrast: Float = 1.65f,
    val backgroundColor: Int = 0xFF02030A.toInt(),
    val primaryColor: Int = 0xFF173B78.toInt(),
    val secondaryColor: Int = 0xFF8137A6.toInt(),
    val highlightColor: Int = 0xFFD9EEFF.toInt()
) : ProceduralTextureParameters

class GalaxyFilamentsTextureGenerator :
    NativeProceduralTextureGenerator<GalaxyFilamentsTextureParameters>(TextureType.GALAXY_FILAMENTS) {
    override fun colors(parameters: GalaxyFilamentsTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: GalaxyFilamentsTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.filamentDensity,
        parameters.turbulence,
        parameters.filamentSharpness,
        parameters.starGlow,
        parameters.contrast
    )
}