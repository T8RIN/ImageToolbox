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

data class ZebraStripesTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.01f,
    val angle: Float = 0.5f,
    val distortion: Float = 0.55f,
    val frequency: Float = 0.4f,
    val branching: Float = 0.45f,
    val balance: Float = 0.5f,
    val backgroundColor: Int = 0xFF111721.toInt(),
    val primaryColor: Int = 0xFF3F4851.toInt(),
    val secondaryColor: Int = 0xFFDBDCCB.toInt(),
    val highlightColor: Int = 0xFFFFF9E7.toInt()
) : ProceduralTextureParameters

class ZebraStripesTextureGenerator :
    NativeProceduralTextureGenerator<ZebraStripesTextureParameters>(TextureType.ZEBRA_STRIPES) {
    override fun colors(parameters: ZebraStripesTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: ZebraStripesTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.angle,
        parameters.distortion,
        parameters.frequency,
        parameters.branching,
        parameters.balance
    )
}