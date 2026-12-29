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

data class XRayBotanicalTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val leafDensity: Float = 0.66f,
    val curvature: Float = 0.48f,
    val veinSharpness: Float = 0.76f,
    val luminescence: Float = 0.74f,
    val contrast: Float = 1.45f,
    val backgroundColor: Int = 0xFF020A0B.toInt(),
    val primaryColor: Int = 0xFF0C4F50.toInt(),
    val secondaryColor: Int = 0xFF5CC7A7.toInt(),
    val highlightColor: Int = 0xFFE8FFE0.toInt()
) : ProceduralTextureParameters

class XRayBotanicalTextureGenerator :
    NativeProceduralTextureGenerator<XRayBotanicalTextureParameters>(TextureType.X_RAY_BOTANICAL) {
    override fun colors(parameters: XRayBotanicalTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: XRayBotanicalTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.leafDensity,
        parameters.curvature,
        parameters.veinSharpness,
        parameters.luminescence,
        parameters.contrast
    )
}