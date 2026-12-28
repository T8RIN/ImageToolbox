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

data class VolcanicObsidianTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val facets: Float = 0.72f,
    val fracturing: Float = 0.58f,
    val edgeSharpness: Float = 0.84f,
    val lavaGlow: Float = 0.52f,
    val contrast: Float = 1.7f,
    val backgroundColor: Int = 0xFF020304.toInt(),
    val primaryColor: Int = 0xFF17141D.toInt(),
    val secondaryColor: Int = 0xFF3B2744.toInt(),
    val highlightColor: Int = 0xFFEF6C3D.toInt()
) : ProceduralTextureParameters

class VolcanicObsidianTextureGenerator :
    NativeProceduralTextureGenerator<VolcanicObsidianTextureParameters>(TextureType.VOLCANIC_OBSIDIAN) {
    override fun colors(parameters: VolcanicObsidianTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: VolcanicObsidianTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.facets,
        parameters.fracturing,
        parameters.edgeSharpness,
        parameters.lavaGlow,
        parameters.contrast
    )
}