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

data class SlimeMoldTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val trailDensity: Float = 0.8f,
    val chemotaxis: Float = 0.82f,
    val trailSharpness: Float = 0.84f,
    val glow: Float = 0.66f,
    val contrast: Float = 1.65f,
    val backgroundColor: Int = 0xFF08110A.toInt(),
    val primaryColor: Int = 0xFF596F17.toInt(),
    val secondaryColor: Int = 0xFFD5D928.toInt(),
    val highlightColor: Int = 0xFFFFF5A0.toInt()
) : ProceduralTextureParameters

class SlimeMoldTextureGenerator :
    NativeProceduralTextureGenerator<SlimeMoldTextureParameters>(TextureType.SLIME_MOLD) {
    override fun colors(parameters: SlimeMoldTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: SlimeMoldTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.trailDensity,
        parameters.chemotaxis,
        parameters.trailSharpness,
        parameters.glow,
        parameters.contrast
    )
}