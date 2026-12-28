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

data class SlotCanyonTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val strata: Float = 0.55f,
    val meander: Float = 0.48f,
    val relief: Float = 0.55f,
    val light: Float = 0.65f,
    val contrast: Float = 1.05f,
    val backgroundColor: Int = 0xFF261B2A.toInt(),
    val primaryColor: Int = 0xFF864332.toInt(),
    val secondaryColor: Int = 0xFFCE8B5A.toInt(),
    val highlightColor: Int = 0xFFF0D5A1.toInt()
) : ProceduralTextureParameters

class SlotCanyonTextureGenerator :
    NativeProceduralTextureGenerator<SlotCanyonTextureParameters>(TextureType.SLOT_CANYON) {
    override fun colors(parameters: SlotCanyonTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: SlotCanyonTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.strata,
        parameters.meander,
        parameters.relief,
        parameters.light,
        parameters.contrast
    )
}