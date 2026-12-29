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

data class ChladniPlateTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val modeCount: Float = 0.76f,
    val asymmetry: Float = 0.28f,
    val lineSharpness: Float = 0.88f,
    val metallic: Float = 0.36f,
    val contrast: Float = 1.7f,
    val backgroundColor: Int = 0xFF06080B.toInt(),
    val primaryColor: Int = 0xFF2E343A.toInt(),
    val secondaryColor: Int = 0xFF8E9AA3.toInt(),
    val highlightColor: Int = 0xFFF1D78A.toInt()
) : ProceduralTextureParameters

class ChladniPlateTextureGenerator :
    NativeProceduralTextureGenerator<ChladniPlateTextureParameters>(TextureType.CHLADNI_PLATE) {
    override fun colors(parameters: ChladniPlateTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: ChladniPlateTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.modeCount,
        parameters.asymmetry,
        parameters.lineSharpness,
        parameters.metallic,
        parameters.contrast
    )
}