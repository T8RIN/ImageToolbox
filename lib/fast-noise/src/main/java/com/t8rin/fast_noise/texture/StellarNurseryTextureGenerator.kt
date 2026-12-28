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

data class StellarNurseryTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val pillarDensity: Float = 0.55f,
    val turbulence: Float = 0.48f,
    val dust: Float = 0.55f,
    val stars: Float = 0.65f,
    val contrast: Float = 1.05f,
    val backgroundColor: Int = 0xFF081627.toInt(),
    val primaryColor: Int = 0xFF34536A.toInt(),
    val secondaryColor: Int = 0xFFC0836B.toInt(),
    val highlightColor: Int = 0xFFF6DBA9.toInt()
) : ProceduralTextureParameters

class StellarNurseryTextureGenerator :
    NativeProceduralTextureGenerator<StellarNurseryTextureParameters>(TextureType.STELLAR_NURSERY) {
    override fun colors(parameters: StellarNurseryTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: StellarNurseryTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.pillarDensity,
        parameters.turbulence,
        parameters.dust,
        parameters.stars,
        parameters.contrast
    )
}