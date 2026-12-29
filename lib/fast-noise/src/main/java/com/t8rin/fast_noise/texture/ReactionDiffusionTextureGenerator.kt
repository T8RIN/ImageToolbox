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

data class ReactionDiffusionTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.009f,
    val patternScale: Float = 0.82f,
    val feedback: Float = 0.74f,
    val edgeSharpness: Float = 0.8f,
    val glow: Float = 0.5f,
    val contrast: Float = 1.6f,
    val backgroundColor: Int = 0xFF090B17.toInt(),
    val primaryColor: Int = 0xFF303785.toInt(),
    val secondaryColor: Int = 0xFFE64C93.toInt(),
    val highlightColor: Int = 0xFF59EBB0.toInt()
) : ProceduralTextureParameters

class ReactionDiffusionTextureGenerator :
    NativeProceduralTextureGenerator<ReactionDiffusionTextureParameters>(TextureType.REACTION_DIFFUSION) {
    override fun colors(parameters: ReactionDiffusionTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: ReactionDiffusionTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.patternScale,
        parameters.feedback,
        parameters.edgeSharpness,
        parameters.glow,
        parameters.contrast
    )
}