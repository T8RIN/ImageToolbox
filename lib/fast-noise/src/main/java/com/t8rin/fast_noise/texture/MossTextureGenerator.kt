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

data class MossTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.018f,
    val density: Float = 0.74f,
    val fibers: Float = 0.58f,
    val moisture: Float = 0.38f,
    val variation: Float = 0.62f,
    val clumps: Float = 0.46f,
    val soilColor: Int = 0xFF292516.toInt(),
    val darkMossColor: Int = 0xFF29451C.toInt(),
    val mossColor: Int = 0xFF648044.toInt(),
    val tipColor: Int = 0xFFB1BD69.toInt()
) : ProceduralTextureParameters

class MossTextureGenerator :
    NativeProceduralTextureGenerator<MossTextureParameters>(TextureType.MOSS) {
    override fun colors(parameters: MossTextureParameters) = intArrayOf(
        parameters.soilColor,
        parameters.darkMossColor,
        parameters.mossColor,
        parameters.tipColor
    )

    override fun values(parameters: MossTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.density,
        parameters.fibers,
        parameters.moisture,
        parameters.variation,
        parameters.clumps
    )
}