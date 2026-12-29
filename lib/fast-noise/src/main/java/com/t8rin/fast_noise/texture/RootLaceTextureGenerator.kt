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

data class RootLaceTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val networkDensity: Float = 0.78f,
    val branching: Float = 0.72f,
    val fiberSharpness: Float = 0.8f,
    val glow: Float = 0.66f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF07100B.toInt(),
    val primaryColor: Int = 0xFF24452E.toInt(),
    val secondaryColor: Int = 0xFFB7C985.toInt(),
    val highlightColor: Int = 0xFFF4E8C1.toInt()
) : ProceduralTextureParameters

class RootLaceTextureGenerator :
    NativeProceduralTextureGenerator<RootLaceTextureParameters>(TextureType.ROOT_LACE) {
    override fun colors(parameters: RootLaceTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: RootLaceTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.networkDensity,
        parameters.branching,
        parameters.fiberSharpness,
        parameters.glow,
        parameters.contrast
    )
}