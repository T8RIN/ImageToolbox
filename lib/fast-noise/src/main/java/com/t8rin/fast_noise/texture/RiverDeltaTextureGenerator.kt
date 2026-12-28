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

data class RiverDeltaTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val channelDensity: Float = 0.76f,
    val erosion: Float = 0.86f,
    val channelSharpness: Float = 0.84f,
    val waterGlow: Float = 0.48f,
    val contrast: Float = 1.65f,
    val backgroundColor: Int = 0xFF25190E.toInt(),
    val primaryColor: Int = 0xFF8B693B.toInt(),
    val secondaryColor: Int = 0xFF1688A5.toInt(),
    val highlightColor: Int = 0xFF8EDDE0.toInt()
) : ProceduralTextureParameters

class RiverDeltaTextureGenerator :
    NativeProceduralTextureGenerator<RiverDeltaTextureParameters>(TextureType.RIVER_DELTA) {
    override fun colors(parameters: RiverDeltaTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: RiverDeltaTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.channelDensity,
        parameters.erosion,
        parameters.channelSharpness,
        parameters.waterGlow,
        parameters.contrast
    )
}