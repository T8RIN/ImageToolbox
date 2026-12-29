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

data class StainedGlassTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val cells: Float = 0.54f,
    val irregularity: Float = 0.48f,
    val leadSharpness: Float = 0.84f,
    val glow: Float = 0.38f,
    val contrast: Float = 1.35f,
    val backgroundColor: Int = 0xFF120F18.toInt(),
    val primaryColor: Int = 0xFF2E8BD2.toInt(),
    val secondaryColor: Int = 0xFFE54472.toInt(),
    val highlightColor: Int = 0xFFFFD34E.toInt()
) : ProceduralTextureParameters

class StainedGlassTextureGenerator :
    NativeProceduralTextureGenerator<StainedGlassTextureParameters>(TextureType.STAINED_GLASS) {
    override fun colors(parameters: StainedGlassTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: StainedGlassTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.cells,
        parameters.irregularity,
        parameters.leadSharpness,
        parameters.glow,
        parameters.contrast
    )
}