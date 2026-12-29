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

data class WovenHexagonsTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val weaveDensity: Float = 0.55f,
    val ribbonWidth: Float = 0.48f,
    val twist: Float = 0.55f,
    val relief: Float = 0.65f,
    val contrast: Float = 1.05f,
    val backgroundColor: Int = 0xFF132E35.toInt(),
    val primaryColor: Int = 0xFF2D7580.toInt(),
    val secondaryColor: Int = 0xFFD19B61.toInt(),
    val highlightColor: Int = 0xFFF3DBA7.toInt()
) : ProceduralTextureParameters

class WovenHexagonsTextureGenerator :
    NativeProceduralTextureGenerator<WovenHexagonsTextureParameters>(TextureType.WOVEN_HEXAGONS) {
    override fun colors(parameters: WovenHexagonsTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: WovenHexagonsTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.weaveDensity,
        parameters.ribbonWidth,
        parameters.twist,
        parameters.relief,
        parameters.contrast
    )
}