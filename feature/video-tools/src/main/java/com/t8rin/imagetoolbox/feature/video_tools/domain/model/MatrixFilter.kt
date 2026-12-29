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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

internal abstract class MatrixFilter(
    val strength: Float = 1f
) {

    abstract fun colorMatrix(): FloatArray

    fun matrix(): FloatArray {
        val target = colorMatrix()
        if (strength == 1f) return target
        return FloatArray(16) { i ->
            val identity = if (i % 5 == 0) 1f else 0f
            identity + (target[i] - identity) * strength
        }
    }

    protected fun rgbMatrix(rgb: FloatArray) = floatArrayOf(
        rgb[0], rgb[3], rgb[6], 0f,
        rgb[1], rgb[4], rgb[7], 0f,
        rgb[2], rgb[5], rgb[8], 0f,
        0f, 0f, 0f, 1f
    )
}