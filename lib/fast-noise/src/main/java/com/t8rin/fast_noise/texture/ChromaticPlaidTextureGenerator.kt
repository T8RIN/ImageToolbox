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

data class ChromaticPlaidTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val stripeWidth: Float = 0.45f,
    val threadDensity: Float = 0.5f,
    val weaveDepth: Float = 0.6f,
    val rotation: Float = 0.5f,
    val contrast: Float = 1.0f,
    val backgroundColor: Int = 0xFFFFFF00.toInt(),
    val primaryColor: Int = 0xFFFF0000.toInt(),
    val secondaryColor: Int = 0xFFFF00FF.toInt(),
    val highlightColor: Int = 0xFF00FFFF.toInt()
) : ProceduralTextureParameters

class ChromaticPlaidTextureGenerator :
    NativeProceduralTextureGenerator<ChromaticPlaidTextureParameters>(TextureType.CHROMATIC_PLAID) {
    override fun colors(parameters: ChromaticPlaidTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: ChromaticPlaidTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.stripeWidth,
        parameters.threadDensity,
        parameters.weaveDepth,
        parameters.rotation,
        parameters.contrast
    )
}