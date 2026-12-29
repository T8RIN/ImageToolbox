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

data class ChromatophoreTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val cellDensity: Float = 0.68f,
    val pulsePhase: Float = 0.52f,
    val cellSharpness: Float = 0.72f,
    val iridescence: Float = 0.70f,
    val contrast: Float = 1.40f,
    val backgroundColor: Int = 0xFF160918.toInt(),
    val primaryColor: Int = 0xFF6A275F.toInt(),
    val secondaryColor: Int = 0xFFE2576F.toInt(),
    val highlightColor: Int = 0xFF5CF277.toInt()
) : ProceduralTextureParameters

class ChromatophoreTextureGenerator :
    NativeProceduralTextureGenerator<ChromatophoreTextureParameters>(TextureType.CHROMATOPHORE) {
    override fun colors(parameters: ChromatophoreTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: ChromatophoreTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.cellDensity,
        parameters.pulsePhase,
        parameters.cellSharpness,
        parameters.iridescence,
        parameters.contrast
    )
}