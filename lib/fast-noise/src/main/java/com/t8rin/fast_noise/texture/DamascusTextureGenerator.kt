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

data class DamascusTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val layers: Float = 22f,
    val folding: Float = 0.72f,
    val distortion: Float = 34f,
    val polish: Float = 0.58f,
    val contrast: Float = 1.4f,
    val darkSteelColor: Int = 0xFF171C20.toInt(),
    val steelColor: Int = 0xFF66727A.toInt(),
    val lightSteelColor: Int = 0xFFC8D0D2.toInt(),
    val oxideColor: Int = 0xFF304C57.toInt()
) : ProceduralTextureParameters

class DamascusTextureGenerator :
    NativeProceduralTextureGenerator<DamascusTextureParameters>(TextureType.DAMASCUS) {
    override fun colors(parameters: DamascusTextureParameters) = intArrayOf(
        parameters.darkSteelColor,
        parameters.steelColor,
        parameters.lightSteelColor,
        parameters.oxideColor
    )

    override fun values(parameters: DamascusTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.layers,
        parameters.folding,
        parameters.distortion,
        parameters.polish,
        parameters.contrast
    )
}