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

data class ConcreteTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.014f,
    val aggregate: Float = 0.45f,
    val stains: Float = 0.28f,
    val roughness: Float = 0.65f,
    val cracks: Float = 0.14f,
    val contrast: Float = 1.08f,
    val darkColor: Int = 0xFF5A5955.toInt(),
    val concreteColor: Int = 0xFF99968E.toInt(),
    val lightColor: Int = 0xFFC7C3B9.toInt(),
    val crackColor: Int = 0xFF353532.toInt()
) : ProceduralTextureParameters

class ConcreteTextureGenerator :
    NativeProceduralTextureGenerator<ConcreteTextureParameters>(TextureType.CONCRETE) {
    override fun colors(parameters: ConcreteTextureParameters) = intArrayOf(
        parameters.darkColor,
        parameters.concreteColor,
        parameters.lightColor,
        parameters.crackColor
    )

    override fun values(parameters: ConcreteTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.aggregate,
        parameters.stains,
        parameters.roughness,
        parameters.cracks,
        parameters.contrast
    )
}