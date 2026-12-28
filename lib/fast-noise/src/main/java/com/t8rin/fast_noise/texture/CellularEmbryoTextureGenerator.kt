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

data class CellularEmbryoTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val embryoDensity: Float = 0.62f,
    val morphology: Float = 0.48f,
    val membraneSharpness: Float = 0.72f,
    val glow: Float = 0.58f,
    val contrast: Float = 1.35f,
    val backgroundColor: Int = 0xFF220E26.toInt(),
    val primaryColor: Int = 0xFF723259.toInt(),
    val secondaryColor: Int = 0xFFE07B93.toInt(),
    val highlightColor: Int = 0xFFFFD0B3.toInt()
) : ProceduralTextureParameters

class CellularEmbryoTextureGenerator :
    NativeProceduralTextureGenerator<CellularEmbryoTextureParameters>(TextureType.CELLULAR_EMBRYO) {
    override fun colors(parameters: CellularEmbryoTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: CellularEmbryoTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.embryoDensity,
        parameters.morphology,
        parameters.membraneSharpness,
        parameters.glow,
        parameters.contrast
    )
}