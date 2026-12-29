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

data class TopographyTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.0035f,
    val lineCount: Float = 10f,
    val lineThickness: Float = 0.065f,
    val shading: Float = 0.32f,
    val distortion: Float = 4f,
    val contrast: Float = 1.1f,
    val lowColor: Int = 0xFF173C3B.toInt(),
    val highColor: Int = 0xFFB5C98A.toInt(),
    val lineColor: Int = 0xFFF2E6B6.toInt()
) : ProceduralTextureParameters

class TopographyTextureGenerator :
    NativeProceduralTextureGenerator<TopographyTextureParameters>(TextureType.TOPOGRAPHY) {
    override fun colors(parameters: TopographyTextureParameters) = intArrayOf(
        parameters.lowColor,
        parameters.highColor,
        parameters.lineColor
    )

    override fun values(parameters: TopographyTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.lineCount,
        parameters.lineThickness,
        parameters.shading,
        parameters.distortion,
        parameters.contrast
    )
}