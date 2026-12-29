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

data class LeafSkeletonTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.004f,
    val veinDensity: Float = 0.68f,
    val curvature: Float = 0.52f,
    val veinSharpness: Float = 0.78f,
    val translucency: Float = 0.62f,
    val contrast: Float = 1.4f,
    val backgroundColor: Int = 0xFF07180C.toInt(),
    val primaryColor: Int = 0xFF1E6732.toInt(),
    val secondaryColor: Int = 0xFF75BC50.toInt(),
    val highlightColor: Int = 0xFFD6E782.toInt()
) : ProceduralTextureParameters

class LeafSkeletonTextureGenerator :
    NativeProceduralTextureGenerator<LeafSkeletonTextureParameters>(TextureType.LEAF_SKELETON) {
    override fun colors(parameters: LeafSkeletonTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: LeafSkeletonTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.veinDensity,
        parameters.curvature,
        parameters.veinSharpness,
        parameters.translucency,
        parameters.contrast
    )
}