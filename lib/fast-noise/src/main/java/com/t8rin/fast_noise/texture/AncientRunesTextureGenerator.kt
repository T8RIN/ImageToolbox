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

data class AncientRunesTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val glyphDensity: Float = 0.62f,
    val erosion: Float = 0.54f,
    val strokeSharpness: Float = 0.78f,
    val glow: Float = 0.72f,
    val contrast: Float = 1.50f,
    val backgroundColor: Int = 0xFF0B0C12.toInt(),
    val primaryColor: Int = 0xFF34364A.toInt(),
    val secondaryColor: Int = 0xFFA85F35.toInt(),
    val highlightColor: Int = 0xFFFFD27A.toInt()
) : ProceduralTextureParameters

class AncientRunesTextureGenerator :
    NativeProceduralTextureGenerator<AncientRunesTextureParameters>(TextureType.ANCIENT_RUNES) {
    override fun colors(parameters: AncientRunesTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: AncientRunesTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.glyphDensity,
        parameters.erosion,
        parameters.strokeSharpness,
        parameters.glow,
        parameters.contrast
    )
}