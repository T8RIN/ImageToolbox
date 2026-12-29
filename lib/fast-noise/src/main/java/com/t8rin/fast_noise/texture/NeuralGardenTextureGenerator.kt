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

data class NeuralGardenTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val neuronDensity: Float = 0.76f,
    val branching: Float = 0.82f,
    val fiberSharpness: Float = 0.84f,
    val glow: Float = 0.64f,
    val contrast: Float = 1.65f,
    val backgroundColor: Int = 0xFF06120D.toInt(),
    val primaryColor: Int = 0xFF11684A.toInt(),
    val secondaryColor: Int = 0xFF6BD87A.toInt(),
    val highlightColor: Int = 0xFFB8FFBA.toInt()
) : ProceduralTextureParameters

class NeuralGardenTextureGenerator :
    NativeProceduralTextureGenerator<NeuralGardenTextureParameters>(TextureType.NEURAL_GARDEN) {
    override fun colors(parameters: NeuralGardenTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: NeuralGardenTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.neuronDensity,
        parameters.branching,
        parameters.fiberSharpness,
        parameters.glow,
        parameters.contrast
    )
}