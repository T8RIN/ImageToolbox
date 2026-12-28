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

data class FiberOpticBundleTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.008f,
    val fiberDensity: Float = 0.72f,
    val bend: Float = 0.62f,
    val coreSharpness: Float = 0.82f,
    val glow: Float = 0.88f,
    val contrast: Float = 1.55f,
    val backgroundColor: Int = 0xFF02040D.toInt(),
    val primaryColor: Int = 0xFF183C88.toInt(),
    val secondaryColor: Int = 0xFF36D7E1.toInt(),
    val highlightColor: Int = 0xFFE8FFFF.toInt()
) : ProceduralTextureParameters

class FiberOpticBundleTextureGenerator :
    NativeProceduralTextureGenerator<FiberOpticBundleTextureParameters>(TextureType.FIBER_OPTIC_BUNDLE) {
    override fun colors(parameters: FiberOpticBundleTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: FiberOpticBundleTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.fiberDensity,
        parameters.bend,
        parameters.coreSharpness,
        parameters.glow,
        parameters.contrast
    )
}