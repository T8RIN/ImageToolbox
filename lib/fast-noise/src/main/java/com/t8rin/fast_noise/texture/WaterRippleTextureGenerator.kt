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

data class WaterRippleTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.0075f,
    val frequency: Float = 22f,
    val distortion: Float = 22f,
    val caustics: Float = 0.58f,
    val depth: Float = 0.55f,
    val highlights: Float = 0.62f,
    val deepColor: Int = 0xFF073456.toInt(),
    val shallowColor: Int = 0xFF168EAE.toInt(),
    val highlightColor: Int = 0xFFB9F7F2.toInt()
) : ProceduralTextureParameters

class WaterRippleTextureGenerator :
    NativeProceduralTextureGenerator<WaterRippleTextureParameters>(TextureType.WATER_RIPPLES) {
    override fun colors(parameters: WaterRippleTextureParameters) = intArrayOf(
        parameters.deepColor,
        parameters.shallowColor,
        parameters.highlightColor
    )

    override fun values(parameters: WaterRippleTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.frequency,
        parameters.distortion,
        parameters.caustics,
        parameters.depth,
        parameters.highlights
    )
}