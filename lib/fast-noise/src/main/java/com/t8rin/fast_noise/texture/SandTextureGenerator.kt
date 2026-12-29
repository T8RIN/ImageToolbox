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

data class SandTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.005f,
    val duneFrequency: Float = 12f,
    val windAngle: Float = 0.32f,
    val ripples: Float = 0.62f,
    val grain: Float = 0.22f,
    val contrast: Float = 1.18f,
    val shadowColor: Int = 0xFF9A632E.toInt(),
    val sandColor: Int = 0xFFD6A85A.toInt(),
    val lightColor: Int = 0xFFF2D58D.toInt()
) : ProceduralTextureParameters

class SandTextureGenerator :
    NativeProceduralTextureGenerator<SandTextureParameters>(TextureType.SAND) {
    override fun colors(parameters: SandTextureParameters) = intArrayOf(
        parameters.shadowColor,
        parameters.sandColor,
        parameters.lightColor
    )

    override fun values(parameters: SandTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.duneFrequency,
        parameters.windAngle,
        parameters.ripples,
        parameters.grain,
        parameters.contrast
    )
}