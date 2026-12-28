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

data class FossilCrossSectionTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.011f,
    val turns: Float = 3.4f,
    val chambers: Float = 19f,
    val opening: Float = 0.13f,
    val ridges: Float = 0.68f,
    val pearlescence: Float = 0.46f,
    val backgroundColor: Int = 0xFF152228.toInt(),
    val shadowColor: Int = 0xFF4A2D22.toInt(),
    val shellColor: Int = 0xFFD9AD79.toInt(),
    val pearlColor: Int = 0xFFFFF0D1.toInt()
) : ProceduralTextureParameters

class FossilCrossSectionTextureGenerator :
    NativeProceduralTextureGenerator<FossilCrossSectionTextureParameters>(TextureType.FOSSIL_CROSS_SECTION) {
    override fun colors(parameters: FossilCrossSectionTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.shadowColor,
        parameters.shellColor,
        parameters.pearlColor
    )

    override fun values(parameters: FossilCrossSectionTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.turns,
        parameters.chambers,
        parameters.opening,
        parameters.ridges,
        parameters.pearlescence
    )
}