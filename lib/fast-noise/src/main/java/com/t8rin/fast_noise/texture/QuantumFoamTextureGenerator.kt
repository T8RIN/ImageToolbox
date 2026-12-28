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

data class QuantumFoamTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val bubbleDensity: Float = 0.72f,
    val uncertainty: Float = 0.78f,
    val boundarySharpness: Float = 0.72f,
    val glow: Float = 0.78f,
    val contrast: Float = 1.50f,
    val backgroundColor: Int = 0xFF060616.toInt(),
    val primaryColor: Int = 0xFF353499.toInt(),
    val secondaryColor: Int = 0xFF23C9CB.toInt(),
    val highlightColor: Int = 0xFFF66AC2.toInt()
) : ProceduralTextureParameters

class QuantumFoamTextureGenerator :
    NativeProceduralTextureGenerator<QuantumFoamTextureParameters>(TextureType.QUANTUM_FOAM) {
    override fun colors(parameters: QuantumFoamTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: QuantumFoamTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.bubbleDensity,
        parameters.uncertainty,
        parameters.boundarySharpness,
        parameters.glow,
        parameters.contrast
    )
}