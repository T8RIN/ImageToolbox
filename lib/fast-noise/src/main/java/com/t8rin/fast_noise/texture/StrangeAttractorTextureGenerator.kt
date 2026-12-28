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

data class StrangeAttractorTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.01f,
    val lobes: Float = 3f,
    val orbitDensity: Float = 18f,
    val curvature: Float = 6f,
    val thickness: Float = 0.035f,
    val glow: Float = 0.8f,
    val backgroundColor: Int = 0xFF030511.toInt(),
    val coldColor: Int = 0xFF14D9C5.toInt(),
    val warmColor: Int = 0xFFFF3A79.toInt(),
    val coreColor: Int = 0xFFFFF1B5.toInt()
) : ProceduralTextureParameters

class StrangeAttractorTextureGenerator :
    NativeProceduralTextureGenerator<StrangeAttractorTextureParameters>(TextureType.STRANGE_ATTRACTOR) {
    override fun colors(parameters: StrangeAttractorTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.coldColor,
        parameters.warmColor,
        parameters.coreColor
    )

    override fun values(parameters: StrangeAttractorTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.lobes,
        parameters.orbitDensity,
        parameters.curvature,
        parameters.thickness,
        parameters.glow
    )
}