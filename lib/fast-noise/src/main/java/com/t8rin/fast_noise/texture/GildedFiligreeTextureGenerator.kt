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

data class GildedFiligreeTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val curlDensity: Float = 0.68f,
    val ornament: Float = 0.46f,
    val lineSharpness: Float = 0.82f,
    val metallic: Float = 0.74f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF0A1019.toInt(),
    val primaryColor: Int = 0xFF163B58.toInt(),
    val secondaryColor: Int = 0xFFC38A2A.toInt(),
    val highlightColor: Int = 0xFFFFE49A.toInt()
) : ProceduralTextureParameters

class GildedFiligreeTextureGenerator :
    NativeProceduralTextureGenerator<GildedFiligreeTextureParameters>(TextureType.GILDED_FILIGREE) {
    override fun colors(parameters: GildedFiligreeTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: GildedFiligreeTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.curlDensity,
        parameters.ornament,
        parameters.lineSharpness,
        parameters.metallic,
        parameters.contrast
    )
}