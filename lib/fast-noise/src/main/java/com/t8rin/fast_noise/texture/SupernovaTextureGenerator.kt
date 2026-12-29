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

data class SupernovaTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.01f,
    val shockRadius: Float = 0.27f,
    val shellWidth: Float = 0.075f,
    val ejecta: Float = 0.72f,
    val turbulence: Float = 0.68f,
    val stars: Float = 0.24f,
    val spaceColor: Int = 0xFF02030B.toInt(),
    val cloudColor: Int = 0xFF6923B7.toInt(),
    val flameColor: Int = 0xFFFF4D22.toInt(),
    val coreColor: Int = 0xFFFFF2C5.toInt()
) : ProceduralTextureParameters

class SupernovaTextureGenerator :
    NativeProceduralTextureGenerator<SupernovaTextureParameters>(TextureType.SUPERNOVA) {
    override fun colors(parameters: SupernovaTextureParameters) = intArrayOf(
        parameters.spaceColor,
        parameters.cloudColor,
        parameters.flameColor,
        parameters.coreColor
    )

    override fun values(parameters: SupernovaTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.shockRadius,
        parameters.shellWidth,
        parameters.ejecta,
        parameters.turbulence,
        parameters.stars
    )
}