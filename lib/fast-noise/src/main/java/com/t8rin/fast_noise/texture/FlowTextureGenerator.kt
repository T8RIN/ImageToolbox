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

data class FlowTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val frequency: Float = 12f,
    val distortion: Float = 46f,
    val symmetry: Float = 0.3f,
    val sharpness: Float = 1.25f,
    val glow: Float = 0.62f,
    val backgroundColor: Int = 0xFF111128.toInt(),
    val firstColor: Int = 0xFF5155D9.toInt(),
    val secondColor: Int = 0xFFDE4BB3.toInt(),
    val glowColor: Int = 0xFF7EF2E7.toInt()
) : ProceduralTextureParameters

class FlowTextureGenerator :
    NativeProceduralTextureGenerator<FlowTextureParameters>(TextureType.FLOW) {
    override fun colors(parameters: FlowTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.firstColor,
        parameters.secondColor,
        parameters.glowColor
    )

    override fun values(parameters: FlowTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.frequency,
        parameters.distortion,
        parameters.symmetry,
        parameters.sharpness,
        parameters.glow
    )
}