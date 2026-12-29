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

data class OceanCurrentsTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val currentDensity: Float = 0.70f,
    val curl: Float = 0.72f,
    val streamSharpness: Float = 0.76f,
    val glow: Float = 0.68f,
    val contrast: Float = 1.45f,
    val backgroundColor: Int = 0xFF031629.toInt(),
    val primaryColor: Int = 0xFF075B8B.toInt(),
    val secondaryColor: Int = 0xFF21B9C2.toInt(),
    val highlightColor: Int = 0xFFD9FFF5.toInt()
) : ProceduralTextureParameters

class OceanCurrentsTextureGenerator :
    NativeProceduralTextureGenerator<OceanCurrentsTextureParameters>(TextureType.OCEAN_CURRENTS) {
    override fun colors(parameters: OceanCurrentsTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: OceanCurrentsTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.currentDensity,
        parameters.curl,
        parameters.streamSharpness,
        parameters.glow,
        parameters.contrast
    )
}