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

data class HoneycombTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.018f,
    val borderWidth: Float = 0.095f,
    val bevel: Float = 0.5f,
    val irregularity: Float = 0.12f,
    val fill: Float = 0.72f,
    val glow: Float = 0.35f,
    val backgroundColor: Int = 0xFF241305.toInt(),
    val borderColor: Int = 0xFF6F3A08.toInt(),
    val honeyColor: Int = 0xFFE59B12.toInt(),
    val highlightColor: Int = 0xFFFFD45C.toInt()
) : ProceduralTextureParameters

class HoneycombTextureGenerator :
    NativeProceduralTextureGenerator<HoneycombTextureParameters>(TextureType.HONEYCOMB) {
    override fun colors(parameters: HoneycombTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.borderColor,
        parameters.honeyColor,
        parameters.highlightColor
    )

    override fun values(parameters: HoneycombTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.borderWidth,
        parameters.bevel,
        parameters.irregularity,
        parameters.fill,
        parameters.glow
    )
}