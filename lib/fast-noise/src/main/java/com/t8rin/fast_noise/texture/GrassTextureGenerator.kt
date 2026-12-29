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

data class GrassTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.012f,
    val bladeDensity: Float = 1f,
    val bladeLength: Float = 50f,
    val wind: Float = 1f,
    val patchiness: Float = 0.35f,
    val highlights: Float = 0.45f,
    val dirtColor: Int = 0xFF3A2B18.toInt(),
    val darkGrassColor: Int = 0xFF1D491F.toInt(),
    val grassColor: Int = 0xFF4D8A32.toInt(),
    val tipColor: Int = 0xFF9BC45A.toInt()
) : ProceduralTextureParameters

class GrassTextureGenerator :
    NativeProceduralTextureGenerator<GrassTextureParameters>(TextureType.GRASS) {
    override fun colors(parameters: GrassTextureParameters) = intArrayOf(
        parameters.dirtColor,
        parameters.darkGrassColor,
        parameters.grassColor,
        parameters.tipColor
    )

    override fun values(parameters: GrassTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.bladeDensity,
        parameters.bladeLength,
        parameters.wind,
        parameters.patchiness,
        parameters.highlights
    )
}