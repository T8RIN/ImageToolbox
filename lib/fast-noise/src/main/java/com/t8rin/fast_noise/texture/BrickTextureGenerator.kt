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

data class BrickTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.02f,
    val aspectRatio: Float = 2.15f,
    val mortarWidth: Float = 0.09f,
    val irregularity: Float = 0.18f,
    val roughness: Float = 0.42f,
    val bevel: Float = 0.55f,
    val mortarColor: Int = 0xFFB8AD99.toInt(),
    val darkBrickColor: Int = 0xFF6F2418.toInt(),
    val brickColor: Int = 0xFFB64C32.toInt(),
    val highlightColor: Int = 0xFFD77A55.toInt()
) : ProceduralTextureParameters

class BrickTextureGenerator :
    NativeProceduralTextureGenerator<BrickTextureParameters>(TextureType.BRICKS) {
    override fun colors(parameters: BrickTextureParameters) = intArrayOf(
        parameters.mortarColor,
        parameters.darkBrickColor,
        parameters.brickColor,
        parameters.highlightColor
    )

    override fun values(parameters: BrickTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.aspectRatio,
        parameters.mortarWidth,
        parameters.irregularity,
        parameters.roughness,
        parameters.bevel
    )
}