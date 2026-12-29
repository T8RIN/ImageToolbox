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

data class SierpinskiTriangleTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val depth: Float = 0.68f,
    val rotation: Float = 0.50f,
    val edgeSharpness: Float = 0.82f,
    val glow: Float = 0.66f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF050713.toInt(),
    val primaryColor: Int = 0xFF244B9A.toInt(),
    val secondaryColor: Int = 0xFF46BFD0.toInt(),
    val highlightColor: Int = 0xFFFFE49A.toInt()
) : ProceduralTextureParameters

class SierpinskiTriangleTextureGenerator :
    NativeProceduralTextureGenerator<SierpinskiTriangleTextureParameters>(TextureType.SIERPINSKI_TRIANGLE) {
    override fun colors(parameters: SierpinskiTriangleTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: SierpinskiTriangleTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.depth,
        parameters.rotation,
        parameters.edgeSharpness,
        parameters.glow,
        parameters.contrast
    )
}