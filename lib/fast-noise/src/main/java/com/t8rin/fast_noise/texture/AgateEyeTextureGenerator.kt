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

data class AgateEyeTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val bands: Float = 0.78f,
    val distortion: Float = 0.42f,
    val crystalSharpness: Float = 0.82f,
    val sparkle: Float = 0.58f,
    val contrast: Float = 1.45f,
    val backgroundColor: Int = 0xFF120E20.toInt(),
    val primaryColor: Int = 0xFF7046A8.toInt(),
    val secondaryColor: Int = 0xFF3ED7D1.toInt(),
    val highlightColor: Int = 0xFFF4DDA6.toInt()
) : ProceduralTextureParameters

class AgateEyeTextureGenerator :
    NativeProceduralTextureGenerator<AgateEyeTextureParameters>(TextureType.AGATE_EYE) {
    override fun colors(parameters: AgateEyeTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: AgateEyeTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.bands,
        parameters.distortion,
        parameters.crystalSharpness,
        parameters.sparkle,
        parameters.contrast
    )
}