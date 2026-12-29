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

data class CosmicVortexTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val arms: Float = 5f,
    val twist: Float = 12f,
    val turbulence: Float = 0.52f,
    val stars: Float = 0.28f,
    val coreGlow: Float = 0.82f,
    val spaceColor: Int = 0xFF02030B.toInt(),
    val blueColor: Int = 0xFF274AA8.toInt(),
    val violetColor: Int = 0xFF8D3EC2.toInt(),
    val coreColor: Int = 0xFFFFDDA0.toInt()
) : ProceduralTextureParameters

class CosmicVortexTextureGenerator :
    NativeProceduralTextureGenerator<CosmicVortexTextureParameters>(TextureType.COSMIC_VORTEX) {
    override fun colors(parameters: CosmicVortexTextureParameters) = intArrayOf(
        parameters.spaceColor,
        parameters.blueColor,
        parameters.violetColor,
        parameters.coreColor
    )

    override fun values(parameters: CosmicVortexTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.arms,
        parameters.twist,
        parameters.turbulence,
        parameters.stars,
        parameters.coreGlow
    )
}