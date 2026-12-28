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

data class ElectricArcFieldTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val arcCount: Float = 0.72f,
    val turbulence: Float = 0.72f,
    val arcSharpness: Float = 0.82f,
    val glow: Float = 0.90f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF030511.toInt(),
    val primaryColor: Int = 0xFF173A91.toInt(),
    val secondaryColor: Int = 0xFF32C8FF.toInt(),
    val highlightColor: Int = 0xFFFFFFFF.toInt()
) : ProceduralTextureParameters

class ElectricArcFieldTextureGenerator :
    NativeProceduralTextureGenerator<ElectricArcFieldTextureParameters>(TextureType.ELECTRIC_ARC_FIELD) {
    override fun colors(parameters: ElectricArcFieldTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: ElectricArcFieldTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.arcCount,
        parameters.turbulence,
        parameters.arcSharpness,
        parameters.glow,
        parameters.contrast
    )
}