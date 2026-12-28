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

data class CairoTilingTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.026f,
    val rotation: Float = 0f,
    val jointWidth: Float = 0.25f,
    val variation: Float = 0.75f,
    val roughness: Float = 0.3f,
    val inlayWidth: Float = 0.25f,
    val backgroundColor: Int = 0xFF172637.toInt(),
    val primaryColor: Int = 0xFF45778A.toInt(),
    val secondaryColor: Int = 0xFFE3AE73.toInt(),
    val highlightColor: Int = 0xFFFFF1D6.toInt()
) : ProceduralTextureParameters

class CairoTilingTextureGenerator :
    NativeProceduralTextureGenerator<CairoTilingTextureParameters>(TextureType.CAIRO_TILING) {
    override fun colors(parameters: CairoTilingTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: CairoTilingTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.rotation,
        parameters.jointWidth,
        parameters.variation,
        parameters.roughness,
        parameters.inlayWidth
    )
}