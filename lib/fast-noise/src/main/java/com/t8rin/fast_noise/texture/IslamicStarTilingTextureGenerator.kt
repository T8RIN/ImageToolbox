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

data class IslamicStarTilingTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.012f,
    val tileRadius: Float = 0.6f,
    val lineWidth: Float = 0.5f,
    val starRadius: Float = 0.45f,
    val roughness: Float = 0.3f,
    val brightness: Float = 0.35f,
    val backgroundColor: Int = 0xFF0C2336.toInt(),
    val primaryColor: Int = 0xFF146F88.toInt(),
    val secondaryColor: Int = 0xFFC0964A.toInt(),
    val highlightColor: Int = 0xFFFFF0C8.toInt()
) : ProceduralTextureParameters

class IslamicStarTilingTextureGenerator :
    NativeProceduralTextureGenerator<IslamicStarTilingTextureParameters>(TextureType.ISLAMIC_STAR_TILING) {
    override fun colors(parameters: IslamicStarTilingTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: IslamicStarTilingTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.tileRadius,
        parameters.lineWidth,
        parameters.starRadius,
        parameters.roughness,
        parameters.brightness
    )
}