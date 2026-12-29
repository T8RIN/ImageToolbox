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

data class GalacticWebTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val nodeDensity: Float = 0.72f,
    val gravityWarp: Float = 0.68f,
    val filamentSharpness: Float = 0.80f,
    val glow: Float = 0.86f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF010208.toInt(),
    val primaryColor: Int = 0xFF182B69.toInt(),
    val secondaryColor: Int = 0xFF6B3EA0.toInt(),
    val highlightColor: Int = 0xFFFFE9CA.toInt()
) : ProceduralTextureParameters

class GalacticWebTextureGenerator :
    NativeProceduralTextureGenerator<GalacticWebTextureParameters>(TextureType.GALACTIC_WEB) {
    override fun colors(parameters: GalacticWebTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: GalacticWebTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.nodeDensity,
        parameters.gravityWarp,
        parameters.filamentSharpness,
        parameters.glow,
        parameters.contrast
    )
}