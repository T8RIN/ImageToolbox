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

data class LavaCrustTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val plateDensity: Float = 0.55f,
    val irregularity: Float = 0.48f,
    val crustDepth: Float = 0.55f,
    val heat: Float = 0.65f,
    val contrast: Float = 1.05f,
    val backgroundColor: Int = 0xFF141B24.toInt(),
    val primaryColor: Int = 0xFF493C42.toInt(),
    val secondaryColor: Int = 0xFFDB692D.toInt(),
    val highlightColor: Int = 0xFFFFE0A0.toInt()
) : ProceduralTextureParameters

class LavaCrustTextureGenerator :
    NativeProceduralTextureGenerator<LavaCrustTextureParameters>(TextureType.LAVA_CRUST) {
    override fun colors(parameters: LavaCrustTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: LavaCrustTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.plateDensity,
        parameters.irregularity,
        parameters.crustDepth,
        parameters.heat,
        parameters.contrast
    )
}