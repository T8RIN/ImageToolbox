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

data class DirtTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val clumps: Float = 0.62f,
    val moisture: Float = 0.35f,
    val pebbles: Float = 0.22f,
    val roughness: Float = 0.68f,
    val variation: Float = 0.52f,
    val darkEarthColor: Int = 0xFF2A190E.toInt(),
    val earthColor: Int = 0xFF694226.toInt(),
    val dryColor: Int = 0xFFA1764D.toInt(),
    val pebbleColor: Int = 0xFFB1A28C.toInt()
) : ProceduralTextureParameters

class DirtTextureGenerator :
    NativeProceduralTextureGenerator<DirtTextureParameters>(TextureType.DIRT) {
    override fun colors(parameters: DirtTextureParameters) = intArrayOf(
        parameters.darkEarthColor,
        parameters.earthColor,
        parameters.dryColor,
        parameters.pebbleColor
    )

    override fun values(parameters: DirtTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.clumps,
        parameters.moisture,
        parameters.pebbles,
        parameters.roughness,
        parameters.variation
    )
}