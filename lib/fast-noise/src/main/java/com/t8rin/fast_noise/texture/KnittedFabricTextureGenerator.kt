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

data class KnittedFabricTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.014f,
    val loopWidth: Float = 0.65f,
    val twist: Float = 0.65f,
    val fuzz: Float = 0.4f,
    val angle: Float = 0.5f,
    val variation: Float = 0.4f,
    val backgroundColor: Int = 0xFF21151D.toInt(),
    val primaryColor: Int = 0xFFA04E67.toInt(),
    val secondaryColor: Int = 0xFFDC8B8A.toInt(),
    val highlightColor: Int = 0xFFFFE8D2.toInt()
) : ProceduralTextureParameters

class KnittedFabricTextureGenerator :
    NativeProceduralTextureGenerator<KnittedFabricTextureParameters>(TextureType.KNITTED_FABRIC) {
    override fun colors(parameters: KnittedFabricTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: KnittedFabricTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.loopWidth,
        parameters.twist,
        parameters.fuzz,
        parameters.angle,
        parameters.variation
    )
}