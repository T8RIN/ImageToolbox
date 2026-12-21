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

package com.t8rin.neural_tools.diffusion.dit

import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal class RotaryEmbedding(length: Int, dimensions: Int = 64) {
    val cosine = FloatArray(length * dimensions)
    val sine = FloatArray(length * dimensions)
    private var offset = 0

    fun add(position: Float, index: Int, size: Int, theta: Float = 10000f) {
        val angle = position * theta.pow(-index.toFloat() / size)
        cosine[offset] = cos(angle)
        sine[offset] = sin(angle)
        offset++
    }

    fun axis(position: Float, size: Int, theta: Float = 10000f) {
        repeat(size) { add(position, it, size, theta) }
    }

    fun append(other: RotaryEmbedding) {
        other.cosine.copyInto(cosine, offset)
        other.sine.copyInto(sine, offset)
        offset += other.cosine.size
    }
}