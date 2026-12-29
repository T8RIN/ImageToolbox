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

data class SeigaihaTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.014f,
    val rotation: Float = 0.5f,
    val lineWidth: Float = 0.3f,
    val ringCount: Float = 0.5f,
    val variation: Float = 0.55f,
    val roughness: Float = 0.3f,
    val backgroundColor: Int = 0xFF092340.toInt(),
    val primaryColor: Int = 0xFF1A658B.toInt(),
    val secondaryColor: Int = 0xFF42A6BA.toInt(),
    val highlightColor: Int = 0xFFE6F3DA.toInt()
) : ProceduralTextureParameters

class SeigaihaTextureGenerator :
    NativeProceduralTextureGenerator<SeigaihaTextureParameters>(TextureType.SEIGAIHA) {
    override fun colors(parameters: SeigaihaTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: SeigaihaTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.rotation,
        parameters.lineWidth,
        parameters.ringCount,
        parameters.variation,
        parameters.roughness
    )
}