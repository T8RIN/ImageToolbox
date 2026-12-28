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

data class BioluminescenceTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val veins: Float = 0.72f,
    val branching: Float = 0.58f,
    val turbulence: Float = 30f,
    val glow: Float = 0.86f,
    val depth: Float = 0.62f,
    val backgroundColor: Int = 0xFF031A1A.toInt(),
    val tissueColor: Int = 0xFF0B514D.toInt(),
    val glowColor: Int = 0xFF20E6C2.toInt(),
    val coreColor: Int = 0xFFC4FFF1.toInt()
) : ProceduralTextureParameters

class BioluminescenceTextureGenerator :
    NativeProceduralTextureGenerator<BioluminescenceTextureParameters>(TextureType.BIOLUMINESCENCE) {
    override fun colors(parameters: BioluminescenceTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.tissueColor,
        parameters.glowColor,
        parameters.coreColor
    )

    override fun values(parameters: BioluminescenceTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.veins,
        parameters.branching,
        parameters.turbulence,
        parameters.glow,
        parameters.depth
    )
}