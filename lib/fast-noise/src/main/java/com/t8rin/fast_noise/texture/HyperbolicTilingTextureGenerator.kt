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

data class HyperbolicTilingTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val polygonSides: Float = 0.62f,
    val curvature: Float = 0.72f,
    val edgeSharpness: Float = 0.80f,
    val glow: Float = 0.74f,
    val contrast: Float = 1.50f,
    val backgroundColor: Int = 0xFF050A14.toInt(),
    val primaryColor: Int = 0xFF2454A0.toInt(),
    val secondaryColor: Int = 0xFF30B9B0.toInt(),
    val highlightColor: Int = 0xFFFF7A8A.toInt()
) : ProceduralTextureParameters

class HyperbolicTilingTextureGenerator :
    NativeProceduralTextureGenerator<HyperbolicTilingTextureParameters>(TextureType.HYPERBOLIC_TILING) {
    override fun colors(parameters: HyperbolicTilingTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: HyperbolicTilingTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.polygonSides,
        parameters.curvature,
        parameters.edgeSharpness,
        parameters.glow,
        parameters.contrast
    )
}