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

data class KintsugiTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val crackDensity: Float = 0.60f,
    val irregularity: Float = 0.48f,
    val goldSharpness: Float = 0.82f,
    val metallic: Float = 0.70f,
    val contrast: Float = 1.35f,
    val backgroundColor: Int = 0xFF10131A.toInt(),
    val primaryColor: Int = 0xFF344158.toInt(),
    val secondaryColor: Int = 0xFFD99B32.toInt(),
    val highlightColor: Int = 0xFFFFE7A3.toInt()
) : ProceduralTextureParameters

class KintsugiTextureGenerator :
    NativeProceduralTextureGenerator<KintsugiTextureParameters>(TextureType.KINTSUGI) {
    override fun colors(parameters: KintsugiTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: KintsugiTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.crackDensity,
        parameters.irregularity,
        parameters.goldSharpness,
        parameters.metallic,
        parameters.contrast
    )
}