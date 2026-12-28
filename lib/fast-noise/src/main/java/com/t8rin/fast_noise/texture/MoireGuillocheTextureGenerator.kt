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

data class MoireGuillocheTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val frequency: Float = 0.64f,
    val offset: Float = 0.4f,
    val lineSharpness: Float = 0.82f,
    val glow: Float = 0.38f,
    val contrast: Float = 1.65f,
    val backgroundColor: Int = 0xFF070914.toInt(),
    val primaryColor: Int = 0xFF2747A5.toInt(),
    val secondaryColor: Int = 0xFFBD4BC8.toInt(),
    val highlightColor: Int = 0xFFF2EAFB.toInt()
) : ProceduralTextureParameters

class MoireGuillocheTextureGenerator :
    NativeProceduralTextureGenerator<MoireGuillocheTextureParameters>(TextureType.MOIRE_GUILLOCHE) {
    override fun colors(parameters: MoireGuillocheTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: MoireGuillocheTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.frequency,
        parameters.offset,
        parameters.lineSharpness,
        parameters.glow,
        parameters.contrast
    )
}