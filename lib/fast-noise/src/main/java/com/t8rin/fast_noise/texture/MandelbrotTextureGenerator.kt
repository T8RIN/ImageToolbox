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

data class MandelbrotTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.004f,
    val iterationDetail: Float = 0.82f,
    val centerOffset: Float = 0.36f,
    val boundarySharpness: Float = 0.86f,
    val glow: Float = 0.58f,
    val contrast: Float = 1.7f,
    val backgroundColor: Int = 0xFF02030B.toInt(),
    val primaryColor: Int = 0xFF173B72.toInt(),
    val secondaryColor: Int = 0xFF7B2EA3.toInt(),
    val highlightColor: Int = 0xFFFFC85C.toInt()
) : ProceduralTextureParameters

class MandelbrotTextureGenerator :
    NativeProceduralTextureGenerator<MandelbrotTextureParameters>(TextureType.MANDELBROT) {
    override fun colors(parameters: MandelbrotTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: MandelbrotTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.iterationDetail,
        parameters.centerOffset,
        parameters.boundarySharpness,
        parameters.glow,
        parameters.contrast
    )
}