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

data class MagneticFieldTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val lineDensity: Float = 0.68f,
    val poleDistortion: Float = 0.42f,
    val lineSharpness: Float = 0.74f,
    val glow: Float = 0.72f,
    val contrast: Float = 1.40f,
    val backgroundColor: Int = 0xFF070A17.toInt(),
    val primaryColor: Int = 0xFF2452A0.toInt(),
    val secondaryColor: Int = 0xFFE23D70.toInt(),
    val highlightColor: Int = 0xFFFFE5A6.toInt()
) : ProceduralTextureParameters

class MagneticFieldTextureGenerator :
    NativeProceduralTextureGenerator<MagneticFieldTextureParameters>(TextureType.MAGNETIC_FIELD) {
    override fun colors(parameters: MagneticFieldTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: MagneticFieldTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.lineDensity,
        parameters.poleDistortion,
        parameters.lineSharpness,
        parameters.glow,
        parameters.contrast
    )
}