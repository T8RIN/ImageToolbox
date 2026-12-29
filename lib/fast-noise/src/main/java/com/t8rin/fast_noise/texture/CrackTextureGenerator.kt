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

data class CrackTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.019f,
    val width: Float = 0.065f,
    val density: Float = 0.72f,
    val distortion: Float = 9f,
    val depth: Float = 0.72f,
    val branching: Float = 0.45f,
    val surfaceColor: Int = 0xFF8D8374.toInt(),
    val variationColor: Int = 0xFFC0B6A5.toInt(),
    val crackColor: Int = 0xFF161412.toInt(),
    val edgeColor: Int = 0xFF554E45.toInt()
) : ProceduralTextureParameters

class CrackTextureGenerator :
    NativeProceduralTextureGenerator<CrackTextureParameters>(TextureType.CRACKS) {
    override fun colors(parameters: CrackTextureParameters) = intArrayOf(
        parameters.surfaceColor,
        parameters.variationColor,
        parameters.crackColor,
        parameters.edgeColor
    )

    override fun values(parameters: CrackTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.width,
        parameters.density,
        parameters.distortion,
        parameters.depth,
        parameters.branching
    )
}