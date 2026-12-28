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

data class TreeBarkTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.016f,
    val distortion: Float = 0.7f,
    val furrowDepth: Float = 0.4f,
    val detail: Float = 0.65f,
    val cracks: Float = 0.5f,
    val lichen: Float = 0.35f,
    val backgroundColor: Int = 0xFF221B16.toInt(),
    val primaryColor: Int = 0xFF796043.toInt(),
    val secondaryColor: Int = 0xFF647647.toInt(),
    val highlightColor: Int = 0xFFC9B98B.toInt()
) : ProceduralTextureParameters

class TreeBarkTextureGenerator :
    NativeProceduralTextureGenerator<TreeBarkTextureParameters>(TextureType.TREE_BARK) {
    override fun colors(parameters: TreeBarkTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: TreeBarkTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.distortion,
        parameters.furrowDepth,
        parameters.detail,
        parameters.cracks,
        parameters.lichen
    )
}