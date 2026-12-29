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

data class DiffractionGratingTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val spectrum: Float = 12f,
    val crinkles: Float = 0.7f,
    val diffraction: Float = 0.82f,
    val angle: Float = 0.3f,
    val shine: Float = 0.72f,
    val silverColor: Int = 0xFFCDD4DE.toInt(),
    val cyanColor: Int = 0xFF4DE5E2.toInt(),
    val magentaColor: Int = 0xFFE95AC8.toInt(),
    val yellowColor: Int = 0xFFF7EA72.toInt()
) : ProceduralTextureParameters

class DiffractionGratingTextureGenerator :
    NativeProceduralTextureGenerator<DiffractionGratingTextureParameters>(TextureType.DIFFRACTION_GRATING) {
    override fun colors(parameters: DiffractionGratingTextureParameters) = intArrayOf(
        parameters.silverColor,
        parameters.cyanColor,
        parameters.magentaColor,
        parameters.yellowColor
    )

    override fun values(parameters: DiffractionGratingTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.spectrum,
        parameters.crinkles,
        parameters.diffraction,
        parameters.angle,
        parameters.shine
    )
}