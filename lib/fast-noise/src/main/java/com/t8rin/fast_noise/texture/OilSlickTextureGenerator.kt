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

data class OilSlickTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val bands: Float = 13f,
    val distortion: Float = 32f,
    val iridescence: Float = 0.82f,
    val darkness: Float = 0.3f,
    val contrast: Float = 1.2f,
    val darkColor: Int = 0xFF10101A.toInt(),
    val magentaColor: Int = 0xFFD5329B.toInt(),
    val cyanColor: Int = 0xFF25D4D0.toInt(),
    val goldColor: Int = 0xFFF0C33C.toInt()
) : ProceduralTextureParameters

class OilSlickTextureGenerator :
    NativeProceduralTextureGenerator<OilSlickTextureParameters>(TextureType.OIL_SLICK) {
    override fun colors(parameters: OilSlickTextureParameters) = intArrayOf(
        parameters.darkColor,
        parameters.magentaColor,
        parameters.cyanColor,
        parameters.goldColor
    )

    override fun values(parameters: OilSlickTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.bands,
        parameters.distortion,
        parameters.iridescence,
        parameters.darkness,
        parameters.contrast
    )
}