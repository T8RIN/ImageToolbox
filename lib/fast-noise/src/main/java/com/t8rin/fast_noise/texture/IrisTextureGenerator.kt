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

data class IrisTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.014f,
    val pupilSize: Float = 0.12f,
    val irisSize: Float = 0.38f,
    val fibers: Float = 46f,
    val colorVariation: Float = 0.72f,
    val catchlight: Float = 0.82f,
    val backgroundColor: Int = 0xFF080A0D.toInt(),
    val outerColor: Int = 0xFF123646.toInt(),
    val innerColor: Int = 0xFF37B6A5.toInt(),
    val goldColor: Int = 0xFFE6B650.toInt()
) : ProceduralTextureParameters

class IrisTextureGenerator :
    NativeProceduralTextureGenerator<IrisTextureParameters>(TextureType.IRIS) {
    override fun colors(parameters: IrisTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.outerColor,
        parameters.innerColor,
        parameters.goldColor
    )

    override fun values(parameters: IrisTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.pupilSize,
        parameters.irisSize,
        parameters.fibers,
        parameters.colorVariation,
        parameters.catchlight
    )
}