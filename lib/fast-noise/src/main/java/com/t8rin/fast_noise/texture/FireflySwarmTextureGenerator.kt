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

data class FireflySwarmTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val density: Float = 0.52f,
    val drift: Float = 0.82f,
    val trailSharpness: Float = 0.88f,
    val glow: Float = 0.95f,
    val contrast: Float = 1.6f,
    val backgroundColor: Int = 0xFF020B12.toInt(),
    val primaryColor: Int = 0xFF0B4D49.toInt(),
    val secondaryColor: Int = 0xFF80D85A.toInt(),
    val highlightColor: Int = 0xFFFFFFB0.toInt()
) : ProceduralTextureParameters

class FireflySwarmTextureGenerator :
    NativeProceduralTextureGenerator<FireflySwarmTextureParameters>(TextureType.FIREFLY_SWARM) {
    override fun colors(parameters: FireflySwarmTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: FireflySwarmTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.density,
        parameters.drift,
        parameters.trailSharpness,
        parameters.glow,
        parameters.contrast
    )
}