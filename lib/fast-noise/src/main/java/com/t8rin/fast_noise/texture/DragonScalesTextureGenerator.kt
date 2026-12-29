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

data class DragonScalesTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val scaleDensity: Float = 0.66f,
    val curvature: Float = 0.28f,
    val rimSharpness: Float = 0.82f,
    val iridescence: Float = 0.52f,
    val contrast: Float = 1.45f,
    val backgroundColor: Int = 0xFF071913.toInt(),
    val primaryColor: Int = 0xFF17664B.toInt(),
    val secondaryColor: Int = 0xFF39B778.toInt(),
    val highlightColor: Int = 0xFFE0C96B.toInt()
) : ProceduralTextureParameters

class DragonScalesTextureGenerator :
    NativeProceduralTextureGenerator<DragonScalesTextureParameters>(TextureType.DRAGON_SCALES) {
    override fun colors(parameters: DragonScalesTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: DragonScalesTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.scaleDensity,
        parameters.curvature,
        parameters.rimSharpness,
        parameters.iridescence,
        parameters.contrast
    )
}