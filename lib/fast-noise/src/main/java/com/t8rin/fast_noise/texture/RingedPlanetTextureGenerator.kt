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

data class RingedPlanetTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val planetSize: Float = 0.24f,
    val ringTilt: Float = 0.72f,
    val ringWidth: Float = 0.16f,
    val atmosphere: Float = 0.62f,
    val stars: Float = 0.25f,
    val spaceColor: Int = 0xFF02040D.toInt(),
    val shadowColor: Int = 0xFF15234D.toInt(),
    val planetColor: Int = 0xFFE58C62.toInt(),
    val ringColor: Int = 0xFFFFE1A6.toInt()
) : ProceduralTextureParameters

class RingedPlanetTextureGenerator :
    NativeProceduralTextureGenerator<RingedPlanetTextureParameters>(TextureType.RINGED_PLANET) {
    override fun colors(parameters: RingedPlanetTextureParameters) = intArrayOf(
        parameters.spaceColor,
        parameters.shadowColor,
        parameters.planetColor,
        parameters.ringColor
    )

    override fun values(parameters: RingedPlanetTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.planetSize,
        parameters.ringTilt,
        parameters.ringWidth,
        parameters.atmosphere,
        parameters.stars
    )
}