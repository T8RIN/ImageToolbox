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

data class FoliageTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.022f,
    val density: Float = 0.72f,
    val edgeSoftness: Float = 0.16f,
    val veins: Float = 0.38f,
    val lighting: Float = 0.62f,
    val variation: Float = 0.58f,
    val shadowColor: Int = 0xFF102A13.toInt(),
    val darkLeafColor: Int = 0xFF245C25.toInt(),
    val leafColor: Int = 0xFF4E9A3D.toInt(),
    val highlightColor: Int = 0xFFA4CE65.toInt()
) : ProceduralTextureParameters

class FoliageTextureGenerator :
    NativeProceduralTextureGenerator<FoliageTextureParameters>(TextureType.FOLIAGE) {
    override fun colors(parameters: FoliageTextureParameters) = intArrayOf(
        parameters.shadowColor,
        parameters.darkLeafColor,
        parameters.leafColor,
        parameters.highlightColor
    )

    override fun values(parameters: FoliageTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.density,
        parameters.edgeSoftness,
        parameters.veins,
        parameters.lighting,
        parameters.variation
    )
}