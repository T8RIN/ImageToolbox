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

data class SmokeTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val turbulence: Float = 34f,
    val density: Float = 0.56f,
    val wisps: Float = 2.2f,
    val contrast: Float = 1.35f,
    val detail: Float = 0.5f,
    val backgroundColor: Int = 0xFF111318.toInt(),
    val shadowColor: Int = 0xFF444A52.toInt(),
    val smokeColor: Int = 0xFFD5D9DD.toInt()
) : ProceduralTextureParameters

class SmokeTextureGenerator :
    NativeProceduralTextureGenerator<SmokeTextureParameters>(TextureType.SMOKE) {
    override fun colors(parameters: SmokeTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.shadowColor,
        parameters.smokeColor
    )

    override fun values(parameters: SmokeTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.turbulence,
        parameters.density,
        parameters.wisps,
        parameters.contrast,
        parameters.detail
    )
}