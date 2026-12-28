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

data class InkWashMountainsTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.006f,
    val ridgeCount: Float = 0.62f,
    val mist: Float = 0.58f,
    val ridgeSharpness: Float = 0.72f,
    val paperGlow: Float = 0.42f,
    val contrast: Float = 1.40f,
    val backgroundColor: Int = 0xFFF1EBDD.toInt(),
    val primaryColor: Int = 0xFF9A9A91.toInt(),
    val secondaryColor: Int = 0xFF444844.toInt(),
    val highlightColor: Int = 0xFF111716.toInt()
) : ProceduralTextureParameters

class InkWashMountainsTextureGenerator :
    NativeProceduralTextureGenerator<InkWashMountainsTextureParameters>(TextureType.INK_WASH_MOUNTAINS) {
    override fun colors(parameters: InkWashMountainsTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: InkWashMountainsTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.ridgeCount,
        parameters.mist,
        parameters.ridgeSharpness,
        parameters.paperGlow,
        parameters.contrast
    )
}