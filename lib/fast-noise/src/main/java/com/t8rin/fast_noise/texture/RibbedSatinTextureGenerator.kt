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

data class RibbedSatinTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.014f,
    val fibers: Float = 0.78f,
    val direction: Float = 0.18f,
    val softness: Float = 0.7f,
    val sheen: Float = 0.62f,
    val folds: Float = 0.34f,
    val shadowColor: Int = 0xFF17051E.toInt(),
    val velvetColor: Int = 0xFF5E176A.toInt(),
    val sheenColor: Int = 0xFFC148B8.toInt(),
    val highlightColor: Int = 0xFFF0A6D8.toInt()
) : ProceduralTextureParameters

class RibbedSatinTextureGenerator :
    NativeProceduralTextureGenerator<RibbedSatinTextureParameters>(TextureType.RIBBED_SATIN) {
    override fun colors(parameters: RibbedSatinTextureParameters) = intArrayOf(
        parameters.shadowColor,
        parameters.velvetColor,
        parameters.sheenColor,
        parameters.highlightColor
    )

    override fun values(parameters: RibbedSatinTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.fibers,
        parameters.direction,
        parameters.softness,
        parameters.sheen,
        parameters.folds
    )
}