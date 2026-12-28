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

data class CloudChamberTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val trackDensity: Float = 0.55f,
    val deflection: Float = 0.7f,
    val trackSharpness: Float = 0.86f,
    val glow: Float = 0.7f,
    val contrast: Float = 1.6f,
    val backgroundColor: Int = 0xFF080913.toInt(),
    val primaryColor: Int = 0xFF2D416A.toInt(),
    val secondaryColor: Int = 0xFF9BC5E7.toInt(),
    val highlightColor: Int = 0xFFEAF2FF.toInt()
) : ProceduralTextureParameters

class CloudChamberTextureGenerator :
    NativeProceduralTextureGenerator<CloudChamberTextureParameters>(TextureType.CLOUD_CHAMBER) {
    override fun colors(parameters: CloudChamberTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: CloudChamberTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.trackDensity,
        parameters.deflection,
        parameters.trackSharpness,
        parameters.glow,
        parameters.contrast
    )
}