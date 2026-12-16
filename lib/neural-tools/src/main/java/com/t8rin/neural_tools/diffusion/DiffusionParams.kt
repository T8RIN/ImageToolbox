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

package com.t8rin.neural_tools.diffusion

import com.t8rin.imagetoolbox.core.domain.model.IntegerSize

data class DiffusionParams(
    val prompt: String = "",
    val negativePrompt: String = "",
    val steps: Int = 20,
    val guidance: Float = 7.5f,
    val seed: Int? = null,
    val limitResolution: Boolean = true
) {
    companion object {
        const val MAX_SIZE = 2048
        const val DEFAULT_STRENGTH = 60
        val DefaultSize = IntegerSize(512, 512)
    }
}

data class OutpaintMargins(
    val left: Int = 128,
    val top: Int = 0,
    val right: Int = 128,
    val bottom: Int = 0
) {
    val isValid: Boolean
        get() = left in 0..DiffusionParams.MAX_SIZE && right in 0..DiffusionParams.MAX_SIZE &&
                top in 0..DiffusionParams.MAX_SIZE && bottom in 0..DiffusionParams.MAX_SIZE &&
                left + top + right + bottom > 0
}