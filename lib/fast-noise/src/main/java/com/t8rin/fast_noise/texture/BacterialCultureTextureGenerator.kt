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

data class BacterialCultureTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val colonyDensity: Float = 0.68f,
    val growthVariation: Float = 0.62f,
    val membraneSharpness: Float = 0.68f,
    val glow: Float = 0.58f,
    val contrast: Float = 1.35f,
    val backgroundColor: Int = 0xFF160C20.toInt(),
    val primaryColor: Int = 0xFF663078.toInt(),
    val secondaryColor: Int = 0xFFE05C9E.toInt(),
    val highlightColor: Int = 0xFFFFD37C.toInt()
) : ProceduralTextureParameters

class BacterialCultureTextureGenerator :
    NativeProceduralTextureGenerator<BacterialCultureTextureParameters>(TextureType.BACTERIAL_CULTURE) {
    override fun colors(parameters: BacterialCultureTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: BacterialCultureTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.colonyDensity,
        parameters.growthVariation,
        parameters.membraneSharpness,
        parameters.glow,
        parameters.contrast
    )
}