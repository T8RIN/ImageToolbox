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

data class ChromaticTunnelTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val depth: Float = 18f,
    val twist: Float = 5.5f,
    val facets: Float = 7f,
    val curvature: Float = 0.48f,
    val glow: Float = 0.78f,
    val deepColor: Int = 0xFF030516.toInt(),
    val cyanColor: Int = 0xFF00D5FF.toInt(),
    val magentaColor: Int = 0xFFFF2C9C.toInt(),
    val lightColor: Int = 0xFFFFF1B8.toInt()
) : ProceduralTextureParameters

class ChromaticTunnelTextureGenerator :
    NativeProceduralTextureGenerator<ChromaticTunnelTextureParameters>(TextureType.CHROMATIC_TUNNEL) {
    override fun colors(parameters: ChromaticTunnelTextureParameters) = intArrayOf(
        parameters.deepColor,
        parameters.cyanColor,
        parameters.magentaColor,
        parameters.lightColor
    )

    override fun values(parameters: ChromaticTunnelTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.depth,
        parameters.twist,
        parameters.facets,
        parameters.curvature,
        parameters.glow
    )
}