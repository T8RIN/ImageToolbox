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

data class HammeredMetalTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.028f,
    val irregularity: Float = 0.7f,
    val depth: Float = 0.8f,
    val polish: Float = 0.8f,
    val roughness: Float = 0.25f,
    val patina: Float = 0.3f,
    val backgroundColor: Int = 0xFF28140E.toInt(),
    val primaryColor: Int = 0xFFB66634.toInt(),
    val secondaryColor: Int = 0xFF367E78.toInt(),
    val highlightColor: Int = 0xFFFFE2A6.toInt()
) : ProceduralTextureParameters

class HammeredMetalTextureGenerator :
    NativeProceduralTextureGenerator<HammeredMetalTextureParameters>(TextureType.HAMMERED_METAL) {
    override fun colors(parameters: HammeredMetalTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: HammeredMetalTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.irregularity,
        parameters.depth,
        parameters.polish,
        parameters.roughness,
        parameters.patina
    )
}