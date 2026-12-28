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

data class OliveMosaicTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val scaleDensity: Float = 0.62f,
    val irregularity: Float = 0.4f,
    val rimSharpness: Float = 0.72f,
    val sheen: Float = 0.4f,
    val contrast: Float = 1.35f,
    val backgroundColor: Int = 0xFF17170E.toInt(),
    val primaryColor: Int = 0xFF4E5A2D.toInt(),
    val secondaryColor: Int = 0xFF9DA75A.toInt(),
    val highlightColor: Int = 0xFFB8D7A4.toInt()
) : ProceduralTextureParameters

class OliveMosaicTextureGenerator :
    NativeProceduralTextureGenerator<OliveMosaicTextureParameters>(TextureType.OLIVE_MOSAIC) {
    override fun colors(parameters: OliveMosaicTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: OliveMosaicTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.scaleDensity,
        parameters.irregularity,
        parameters.rimSharpness,
        parameters.sheen,
        parameters.contrast
    )
}