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

data class MoltenWaxTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val blobs: Float = 6f,
    val softness: Float = 0.24f,
    val distortion: Float = 32f,
    val glow: Float = 0.58f,
    val contrast: Float = 1.3f,
    val backgroundColor: Int = 0xFF1C0929.toInt(),
    val firstColor: Int = 0xFFFF3D81.toInt(),
    val secondColor: Int = 0xFFFF8A24.toInt(),
    val glowColor: Int = 0xFFFFD45C.toInt()
) : ProceduralTextureParameters

class MoltenWaxTextureGenerator :
    NativeProceduralTextureGenerator<MoltenWaxTextureParameters>(TextureType.MOLTEN_WAX) {
    override fun colors(parameters: MoltenWaxTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.firstColor,
        parameters.secondColor,
        parameters.glowColor
    )

    override fun values(parameters: MoltenWaxTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.blobs,
        parameters.softness,
        parameters.distortion,
        parameters.glow,
        parameters.contrast
    )
}