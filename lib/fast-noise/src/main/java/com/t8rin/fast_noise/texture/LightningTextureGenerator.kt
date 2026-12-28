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

data class LightningTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val branches: Float = 7f,
    val turbulence: Float = 42f,
    val width: Float = 0.055f,
    val glow: Float = 0.82f,
    val intensity: Float = 0.9f,
    val backgroundColor: Int = 0xFF030612.toInt(),
    val haloColor: Int = 0xFF2546A8.toInt(),
    val boltColor: Int = 0xFF68C9FF.toInt(),
    val coreColor: Int = 0xFFF2FCFF.toInt()
) : ProceduralTextureParameters

class LightningTextureGenerator :
    NativeProceduralTextureGenerator<LightningTextureParameters>(TextureType.LIGHTNING) {
    override fun colors(parameters: LightningTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.haloColor,
        parameters.boltColor,
        parameters.coreColor
    )

    override fun values(parameters: LightningTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.branches,
        parameters.turbulence,
        parameters.width,
        parameters.glow,
        parameters.intensity
    )
}