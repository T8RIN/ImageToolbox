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

data class StoneTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.011f,
    val grain: Float = 0.3f,
    val veins: Float = 0.58f,
    val veinScale: Float = 0.024f,
    val distortion: Float = 18f,
    val contrast: Float = 1.12f,
    val darkColor: Int = 0xFF343536.toInt(),
    val lightColor: Int = 0xFFAAA79F.toInt(),
    val veinColor: Int = 0xFFE2DED3.toInt()
) : ProceduralTextureParameters

class StoneTextureGenerator :
    NativeProceduralTextureGenerator<StoneTextureParameters>(TextureType.STONE) {
    override fun colors(parameters: StoneTextureParameters) = intArrayOf(
        parameters.darkColor,
        parameters.lightColor,
        parameters.veinColor
    )

    override fun values(parameters: StoneTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.grain,
        parameters.veins,
        parameters.veinScale,
        parameters.distortion,
        parameters.contrast
    )
}