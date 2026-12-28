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

data class LavaTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val distortion: Float = 32f,
    val flow: Float = 1.35f,
    val detail: Float = 0.55f,
    val crust: Float = 0.52f,
    val glow: Float = 0.72f,
    val crustColor: Int = 0xFF120B0A.toInt(),
    val lavaColor: Int = 0xFFD52B0A.toInt(),
    val glowColor: Int = 0xFFFFD45A.toInt()
) : ProceduralTextureParameters

class LavaTextureGenerator :
    NativeProceduralTextureGenerator<LavaTextureParameters>(TextureType.LAVA) {
    override fun colors(parameters: LavaTextureParameters) = intArrayOf(
        parameters.crustColor,
        parameters.lavaColor,
        parameters.glowColor
    )

    override fun values(parameters: LavaTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.distortion,
        parameters.flow,
        parameters.detail,
        parameters.crust,
        parameters.glow
    )
}