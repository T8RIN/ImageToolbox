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

data class NebulaTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.004f,
    val turbulence: Float = 44f,
    val cloudDensity: Float = 0.64f,
    val stars: Float = 0.38f,
    val glow: Float = 0.72f,
    val contrast: Float = 1.45f,
    val spaceColor: Int = 0xFF050713.toInt(),
    val violetColor: Int = 0xFF542577.toInt(),
    val blueColor: Int = 0xFF2367A2.toInt(),
    val glowColor: Int = 0xFFF2A4DF.toInt()
) : ProceduralTextureParameters

class NebulaTextureGenerator :
    NativeProceduralTextureGenerator<NebulaTextureParameters>(TextureType.NEBULA) {
    override fun colors(parameters: NebulaTextureParameters) = intArrayOf(
        parameters.spaceColor,
        parameters.violetColor,
        parameters.blueColor,
        parameters.glowColor
    )

    override fun values(parameters: NebulaTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.turbulence,
        parameters.cloudDensity,
        parameters.stars,
        parameters.glow,
        parameters.contrast
    )
}