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

data class BiomechanicalTissueTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val ribDensity: Float = 0.66f,
    val tension: Float = 0.58f,
    val ridgeSharpness: Float = 0.78f,
    val wetSheen: Float = 0.62f,
    val contrast: Float = 1.50f,
    val backgroundColor: Int = 0xFF100C12.toInt(),
    val primaryColor: Int = 0xFF553444.toInt(),
    val secondaryColor: Int = 0xFFB97472.toInt(),
    val highlightColor: Int = 0xFFF0CAB0.toInt()
) : ProceduralTextureParameters

class BiomechanicalTissueTextureGenerator :
    NativeProceduralTextureGenerator<BiomechanicalTissueTextureParameters>(TextureType.BIOMECHANICAL_TISSUE) {
    override fun colors(parameters: BiomechanicalTissueTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: BiomechanicalTissueTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.ribDensity,
        parameters.tension,
        parameters.ridgeSharpness,
        parameters.wetSheen,
        parameters.contrast
    )
}