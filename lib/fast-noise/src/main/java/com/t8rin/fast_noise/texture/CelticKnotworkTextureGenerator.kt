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

data class CelticKnotworkTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.012f,
    val rotation: Float = 0.5f,
    val ribbonWidth: Float = 0.5f,
    val inlayWidth: Float = 0.4f,
    val weaveDepth: Float = 0.55f,
    val highlightWidth: Float = 0.4f,
    val backgroundColor: Int = 0xFF0B2526.toInt(),
    val primaryColor: Int = 0xFF287666.toInt(),
    val secondaryColor: Int = 0xFFC39140.toInt(),
    val highlightColor: Int = 0xFFFFE4A1.toInt()
) : ProceduralTextureParameters

class CelticKnotworkTextureGenerator :
    NativeProceduralTextureGenerator<CelticKnotworkTextureParameters>(TextureType.CELTIC_KNOTWORK) {
    override fun colors(parameters: CelticKnotworkTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: CelticKnotworkTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.rotation,
        parameters.ribbonWidth,
        parameters.inlayWidth,
        parameters.weaveDepth,
        parameters.highlightWidth
    )
}