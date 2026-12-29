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

data class MotherboardHeatmapTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val traceDensity: Float = 0.62f,
    val heatSpread: Float = 0.38f,
    val traceSharpness: Float = 0.76f,
    val heatGlow: Float = 0.68f,
    val contrast: Float = 1.45f,
    val backgroundColor: Int = 0xFF07120E.toInt(),
    val primaryColor: Int = 0xFF08705B.toInt(),
    val secondaryColor: Int = 0xFFFF7B22.toInt(),
    val highlightColor: Int = 0xFFFFF1A8.toInt()
) : ProceduralTextureParameters

class MotherboardHeatmapTextureGenerator :
    NativeProceduralTextureGenerator<MotherboardHeatmapTextureParameters>(TextureType.MOTHERBOARD_HEATMAP) {
    override fun colors(parameters: MotherboardHeatmapTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: MotherboardHeatmapTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.traceDensity,
        parameters.heatSpread,
        parameters.traceSharpness,
        parameters.heatGlow,
        parameters.contrast
    )
}