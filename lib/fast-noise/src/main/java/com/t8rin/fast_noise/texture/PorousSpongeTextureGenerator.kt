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

data class PorousSpongeTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val poreDensity: Float = 0.64f,
    val irregularity: Float = 0.42f,
    val poreSharpness: Float = 0.72f,
    val moisture: Float = 0.42f,
    val contrast: Float = 1.35f,
    val backgroundColor: Int = 0xFF5B3718.toInt(),
    val primaryColor: Int = 0xFFB16C27.toInt(),
    val secondaryColor: Int = 0xFFE5B24E.toInt(),
    val highlightColor: Int = 0xFFFFE2A0.toInt()
) : ProceduralTextureParameters

class PorousSpongeTextureGenerator :
    NativeProceduralTextureGenerator<PorousSpongeTextureParameters>(TextureType.POROUS_SPONGE) {
    override fun colors(parameters: PorousSpongeTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: PorousSpongeTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.poreDensity,
        parameters.irregularity,
        parameters.poreSharpness,
        parameters.moisture,
        parameters.contrast
    )
}