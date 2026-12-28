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

data class FerrofluidCrownTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.012f,
    val spikes: Float = 19f,
    val spikeLength: Float = 0.14f,
    val bodySize: Float = 0.22f,
    val metallic: Float = 0.86f,
    val distortion: Float = 0.42f,
    val backgroundColor: Int = 0xFFE8E1D4.toInt(),
    val shadowColor: Int = 0xFF07090C.toInt(),
    val metalColor: Int = 0xFF353D43.toInt(),
    val highlightColor: Int = 0xFFD9F7FF.toInt()
) : ProceduralTextureParameters

class FerrofluidCrownTextureGenerator :
    NativeProceduralTextureGenerator<FerrofluidCrownTextureParameters>(TextureType.FERROFLUID_CROWN) {
    override fun colors(parameters: FerrofluidCrownTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.shadowColor,
        parameters.metalColor,
        parameters.highlightColor
    )

    override fun values(parameters: FerrofluidCrownTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.spikes,
        parameters.spikeLength,
        parameters.bodySize,
        parameters.metallic,
        parameters.distortion
    )
}