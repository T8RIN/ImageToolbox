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

data class RoofTilesTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.02f,
    val curvature: Float = 0.6f,
    val roughness: Float = 0.25f,
    val relief: Float = 0.8f,
    val shadows: Float = 0.5f,
    val variation: Float = 0.6f,
    val backgroundColor: Int = 0xFF32150F.toInt(),
    val primaryColor: Int = 0xFFA34125.toInt(),
    val secondaryColor: Int = 0xFFD57A43.toInt(),
    val highlightColor: Int = 0xFFF5BD87.toInt()
) : ProceduralTextureParameters

class RoofTilesTextureGenerator :
    NativeProceduralTextureGenerator<RoofTilesTextureParameters>(TextureType.ROOF_TILES) {
    override fun colors(parameters: RoofTilesTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: RoofTilesTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.curvature,
        parameters.roughness,
        parameters.relief,
        parameters.shadows,
        parameters.variation
    )
}