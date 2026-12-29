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

data class BeadedCurtainTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val dropDensity: Float = 0.68f,
    val streaking: Float = 0.58f,
    val dropSharpness: Float = 0.74f,
    val refraction: Float = 0.78f,
    val contrast: Float = 1.4f,
    val backgroundColor: Int = 0xFF071728.toInt(),
    val primaryColor: Int = 0xFF194C70.toInt(),
    val secondaryColor: Int = 0xFF69BDD2.toInt(),
    val highlightColor: Int = 0xFFDFFBFF.toInt()
) : ProceduralTextureParameters

class BeadedCurtainTextureGenerator :
    NativeProceduralTextureGenerator<BeadedCurtainTextureParameters>(TextureType.BEADED_CURTAIN) {
    override fun colors(parameters: BeadedCurtainTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: BeadedCurtainTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.dropDensity,
        parameters.streaking,
        parameters.dropSharpness,
        parameters.refraction,
        parameters.contrast
    )
}