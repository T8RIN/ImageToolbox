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

data class EmberFieldTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val emberDensity: Float = 0.72f,
    val updraft: Float = 0.62f,
    val emberSharpness: Float = 0.76f,
    val glow: Float = 0.88f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF100504.toInt(),
    val primaryColor: Int = 0xFF76200B.toInt(),
    val secondaryColor: Int = 0xFFF05A14.toInt(),
    val highlightColor: Int = 0xFFFFE06B.toInt()
) : ProceduralTextureParameters

class EmberFieldTextureGenerator :
    NativeProceduralTextureGenerator<EmberFieldTextureParameters>(TextureType.EMBER_FIELD) {
    override fun colors(parameters: EmberFieldTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: EmberFieldTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.emberDensity,
        parameters.updraft,
        parameters.emberSharpness,
        parameters.glow,
        parameters.contrast
    )
}