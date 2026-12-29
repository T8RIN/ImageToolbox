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

data class AsanohaTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.012f,
    val rotation: Float = 0f,
    val lineWidth: Float = 0.3f,
    val backgroundBlend: Float = 0.4f,
    val roughness: Float = 0.25f,
    val brightness: Float = 0.2f,
    val backgroundColor: Int = 0xFF23182D.toInt(),
    val primaryColor: Int = 0xFF5F3969.toInt(),
    val secondaryColor: Int = 0xFFCB8F55.toInt(),
    val highlightColor: Int = 0xFFFFE7BD.toInt()
) : ProceduralTextureParameters

class AsanohaTextureGenerator :
    NativeProceduralTextureGenerator<AsanohaTextureParameters>(TextureType.ASANOHA) {
    override fun colors(parameters: AsanohaTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: AsanohaTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.rotation,
        parameters.lineWidth,
        parameters.backgroundBlend,
        parameters.roughness,
        parameters.brightness
    )
}