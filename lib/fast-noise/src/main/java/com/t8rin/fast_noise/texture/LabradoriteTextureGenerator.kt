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

data class LabradoriteTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val facetDensity: Float = 0.55f,
    val cleavage: Float = 0.48f,
    val relief: Float = 0.55f,
    val flash: Float = 0.65f,
    val contrast: Float = 1.05f,
    val backgroundColor: Int = 0xFF101B27.toInt(),
    val primaryColor: Int = 0xFF273E54.toInt(),
    val secondaryColor: Int = 0xFF338BBA.toInt(),
    val highlightColor: Int = 0xFFEDD188.toInt()
) : ProceduralTextureParameters

class LabradoriteTextureGenerator :
    NativeProceduralTextureGenerator<LabradoriteTextureParameters>(TextureType.LABRADORITE) {
    override fun colors(parameters: LabradoriteTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: LabradoriteTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.facetDensity,
        parameters.cleavage,
        parameters.relief,
        parameters.flash,
        parameters.contrast
    )
}