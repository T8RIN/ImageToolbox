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

data class PaperTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.012f,
    val fiberDensity: Float = 72f,
    val fiberStrength: Float = 0.24f,
    val grain: Float = 0.16f,
    val stains: Float = 0.14f,
    val roughness: Float = 0.35f,
    val baseColor: Int = 0xFFE4D4AE.toInt(),
    val lightColor: Int = 0xFFF5E9C9.toInt(),
    val fiberColor: Int = 0xFFB59C70.toInt(),
    val stainColor: Int = 0xFF8A6841.toInt()
) : ProceduralTextureParameters

class PaperTextureGenerator :
    NativeProceduralTextureGenerator<PaperTextureParameters>(TextureType.PAPER) {
    override fun colors(parameters: PaperTextureParameters) = intArrayOf(
        parameters.baseColor,
        parameters.lightColor,
        parameters.fiberColor,
        parameters.stainColor
    )

    override fun values(parameters: PaperTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.fiberDensity,
        parameters.fiberStrength,
        parameters.grain,
        parameters.stains,
        parameters.roughness
    )
}