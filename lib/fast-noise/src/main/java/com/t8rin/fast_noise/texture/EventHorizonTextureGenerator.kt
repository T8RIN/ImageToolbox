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

data class EventHorizonTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val diskTilt: Float = 0.72f,
    val horizonSize: Float = 0.15f,
    val diskWidth: Float = 0.065f,
    val lensing: Float = 0.82f,
    val stars: Float = 0.22f,
    val spaceColor: Int = 0xFF010107.toInt(),
    val diskColor: Int = 0xFFFF5A18.toInt(),
    val hotColor: Int = 0xFFFFE0A3.toInt(),
    val lensColor: Int = 0xFF7C48FF.toInt()
) : ProceduralTextureParameters

class EventHorizonTextureGenerator :
    NativeProceduralTextureGenerator<EventHorizonTextureParameters>(TextureType.EVENT_HORIZON) {
    override fun colors(parameters: EventHorizonTextureParameters) = intArrayOf(
        parameters.spaceColor,
        parameters.diskColor,
        parameters.hotColor,
        parameters.lensColor
    )

    override fun values(parameters: EventHorizonTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.diskTilt,
        parameters.horizonSize,
        parameters.diskWidth,
        parameters.lensing,
        parameters.stars
    )
}