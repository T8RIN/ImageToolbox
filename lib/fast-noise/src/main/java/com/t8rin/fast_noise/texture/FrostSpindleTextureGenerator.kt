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

data class FrostSpindleTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val branches: Float = 0.78f,
    val branching: Float = 0.62f,
    val crystalSharpness: Float = 0.82f,
    val frostGlow: Float = 0.68f,
    val contrast: Float = 1.45f,
    val backgroundColor: Int = 0xFF10273A.toInt(),
    val primaryColor: Int = 0xFF559AB4.toInt(),
    val secondaryColor: Int = 0xFFB8E8ED.toInt(),
    val highlightColor: Int = 0xFFE8FBFF.toInt()
) : ProceduralTextureParameters

class FrostSpindleTextureGenerator :
    NativeProceduralTextureGenerator<FrostSpindleTextureParameters>(TextureType.FROST_SPINDLE) {
    override fun colors(parameters: FrostSpindleTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: FrostSpindleTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.branches,
        parameters.branching,
        parameters.crystalSharpness,
        parameters.frostGlow,
        parameters.contrast
    )
}