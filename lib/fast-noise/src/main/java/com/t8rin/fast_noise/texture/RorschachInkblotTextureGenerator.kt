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

data class RorschachInkblotTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val lobeCount: Float = 0.64f,
    val symmetry: Float = 0.92f,
    val edgeSharpness: Float = 0.74f,
    val bleed: Float = 0.68f,
    val contrast: Float = 1.65f,
    val backgroundColor: Int = 0xFFF1EBDD.toInt(),
    val primaryColor: Int = 0xFF8B8590.toInt(),
    val secondaryColor: Int = 0xFF3D283E.toInt(),
    val highlightColor: Int = 0xFF100C14.toInt()
) : ProceduralTextureParameters

class RorschachInkblotTextureGenerator :
    NativeProceduralTextureGenerator<RorschachInkblotTextureParameters>(TextureType.RORSCHACH_INKBLOT) {
    override fun colors(parameters: RorschachInkblotTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: RorschachInkblotTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.lobeCount,
        parameters.symmetry,
        parameters.edgeSharpness,
        parameters.bleed,
        parameters.contrast
    )
}