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

data class PixelFountainTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val buildingDensity: Float = 0.68f,
    val perspective: Float = 0.52f,
    val edgeSharpness: Float = 0.8f,
    val neonGlow: Float = 0.86f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF02040C.toInt(),
    val primaryColor: Int = 0xFF142D59.toInt(),
    val secondaryColor: Int = 0xFFE638A1.toInt(),
    val highlightColor: Int = 0xFF57F5E9.toInt()
) : ProceduralTextureParameters

class PixelFountainTextureGenerator :
    NativeProceduralTextureGenerator<PixelFountainTextureParameters>(TextureType.PIXEL_FOUNTAIN) {
    override fun colors(parameters: PixelFountainTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: PixelFountainTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.buildingDensity,
        parameters.perspective,
        parameters.edgeSharpness,
        parameters.neonGlow,
        parameters.contrast
    )
}