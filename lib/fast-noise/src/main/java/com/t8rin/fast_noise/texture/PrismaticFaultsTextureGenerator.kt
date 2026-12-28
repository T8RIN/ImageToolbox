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

data class PrismaticFaultsTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val domains: Float = 0.66f,
    val dispersion: Float = 0.62f,
    val boundarySharpness: Float = 0.58f,
    val shine: Float = 0.72f,
    val contrast: Float = 1.3f,
    val backgroundColor: Int = 0xFF090A18.toInt(),
    val primaryColor: Int = 0xFF18BFD2.toInt(),
    val secondaryColor: Int = 0xFFE142A9.toInt(),
    val highlightColor: Int = 0xFFFFE96A.toInt()
) : ProceduralTextureParameters

class PrismaticFaultsTextureGenerator :
    NativeProceduralTextureGenerator<PrismaticFaultsTextureParameters>(TextureType.PRISMATIC_FAULTS) {
    override fun colors(parameters: PrismaticFaultsTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: PrismaticFaultsTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.domains,
        parameters.dispersion,
        parameters.boundarySharpness,
        parameters.shine,
        parameters.contrast
    )
}