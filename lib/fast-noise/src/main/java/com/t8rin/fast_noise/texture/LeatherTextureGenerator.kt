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

data class LeatherTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.011f,
    val wrinkles: Float = 0.58f,
    val pores: Float = 0.42f,
    val grain: Float = 0.5f,
    val softness: Float = 0.38f,
    val shine: Float = 0.035f,
    val shadowColor: Int = 0xFF30160F.toInt(),
    val leatherColor: Int = 0xFF7B3D25.toInt(),
    val lightColor: Int = 0xFFB36B43.toInt(),
    val poreColor: Int = 0xFF1C0C08.toInt()
) : ProceduralTextureParameters

class LeatherTextureGenerator :
    NativeProceduralTextureGenerator<LeatherTextureParameters>(TextureType.LEATHER) {
    override fun colors(parameters: LeatherTextureParameters) = intArrayOf(
        parameters.shadowColor,
        parameters.leatherColor,
        parameters.lightColor,
        parameters.poreColor
    )

    override fun values(parameters: LeatherTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.wrinkles,
        parameters.pores,
        parameters.grain,
        parameters.softness,
        parameters.shine
    )
}