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

data class SashikoTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val stitchDensity: Float = 0.55f,
    val stitchLength: Float = 0.48f,
    val threadWidth: Float = 0.55f,
    val relief: Float = 0.65f,
    val contrast: Float = 1.05f,
    val backgroundColor: Int = 0xFF0B1C37.toInt(),
    val primaryColor: Int = 0xFF244768.toInt(),
    val secondaryColor: Int = 0xFFC6D5D7.toInt(),
    val highlightColor: Int = 0xFFF2DBB0.toInt()
) : ProceduralTextureParameters

class SashikoTextureGenerator :
    NativeProceduralTextureGenerator<SashikoTextureParameters>(TextureType.SASHIKO) {
    override fun colors(parameters: SashikoTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: SashikoTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.stitchDensity,
        parameters.stitchLength,
        parameters.threadWidth,
        parameters.relief,
        parameters.contrast
    )
}