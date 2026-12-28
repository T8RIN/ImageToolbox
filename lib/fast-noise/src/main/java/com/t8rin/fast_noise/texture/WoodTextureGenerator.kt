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

data class WoodTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.0039f,
    val rings: Float = 11.4f,
    val grain: Float = 0.3f,
    val distortion: Float = 15f,
    val stretch: Float = 7.42f,
    val contrast: Float = 0.17f,
    val darkColor: Int = 0xFF3A190B.toInt(),
    val lightColor: Int = 0xFFB96E32.toInt(),
    val poreColor: Int = 0xFF1D0D07.toInt()
) : ProceduralTextureParameters

class WoodTextureGenerator :
    NativeProceduralTextureGenerator<WoodTextureParameters>(TextureType.WOOD) {
    override fun colors(parameters: WoodTextureParameters) = intArrayOf(
        parameters.darkColor,
        parameters.lightColor,
        parameters.poreColor
    )

    override fun values(parameters: WoodTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.rings,
        parameters.grain,
        parameters.distortion,
        parameters.stretch,
        parameters.contrast
    )
}