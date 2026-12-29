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

data class OpalTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val colorPlay: Float = 0.82f,
    val milkiness: Float = 0.48f,
    val bands: Float = 8f,
    val distortion: Float = 28f,
    val glow: Float = 0.62f,
    val baseColor: Int = 0xFFDDE8DF.toInt(),
    val cyanColor: Int = 0xFF4FD5D1.toInt(),
    val pinkColor: Int = 0xFFF072B6.toInt(),
    val goldColor: Int = 0xFFFFC857.toInt()
) : ProceduralTextureParameters

class OpalTextureGenerator :
    NativeProceduralTextureGenerator<OpalTextureParameters>(TextureType.OPAL) {
    override fun colors(parameters: OpalTextureParameters) = intArrayOf(
        parameters.baseColor,
        parameters.cyanColor,
        parameters.pinkColor,
        parameters.goldColor
    )

    override fun values(parameters: OpalTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.colorPlay,
        parameters.milkiness,
        parameters.bands,
        parameters.distortion,
        parameters.glow
    )
}