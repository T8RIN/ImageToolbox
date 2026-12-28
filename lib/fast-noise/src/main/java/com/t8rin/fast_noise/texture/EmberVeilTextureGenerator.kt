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

data class EmberVeilTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val flameFrequency: Float = 8f,
    val turbulence: Float = 36f,
    val intensity: Float = 0.78f,
    val smoke: Float = 0.18f,
    val detail: Float = 0.62f,
    val backgroundColor: Int = 0xFF100807.toInt(),
    val redColor: Int = 0xFFB51B08.toInt(),
    val orangeColor: Int = 0xFFFF7A0A.toInt(),
    val coreColor: Int = 0xFFFFE98A.toInt()
) : ProceduralTextureParameters

class EmberVeilTextureGenerator :
    NativeProceduralTextureGenerator<EmberVeilTextureParameters>(TextureType.EMBER_VEIL) {
    override fun colors(parameters: EmberVeilTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.redColor,
        parameters.orangeColor,
        parameters.coreColor
    )

    override fun values(parameters: EmberVeilTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.flameFrequency,
        parameters.turbulence,
        parameters.intensity,
        parameters.smoke,
        parameters.detail
    )
}