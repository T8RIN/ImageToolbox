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

data class BismuthCrystalTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.011f,
    val angle: Float = 0.5f,
    val irregularity: Float = 0.55f,
    val steps: Float = 0.6f,
    val iridescence: Float = 0.75f,
    val relief: Float = 0.65f,
    val backgroundColor: Int = 0xFF211329.toInt(),
    val primaryColor: Int = 0xFF5B54B7.toInt(),
    val secondaryColor: Int = 0xFF23B8B8.toInt(),
    val highlightColor: Int = 0xFFFFCD70.toInt()
) : ProceduralTextureParameters

class BismuthCrystalTextureGenerator :
    NativeProceduralTextureGenerator<BismuthCrystalTextureParameters>(TextureType.BISMUTH_CRYSTAL) {
    override fun colors(parameters: BismuthCrystalTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: BismuthCrystalTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.angle,
        parameters.irregularity,
        parameters.steps,
        parameters.iridescence,
        parameters.relief
    )
}