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

package com.t8rin.imagetoolbox.feature.ai_tools.data.model

import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.Tensor
import java.io.File

internal data class ImageTensor(
    val name: String,
    val channels: Int,
    val height: Int?,
    val width: Int?,
    val interleaved: Boolean
) {
    companion object {
        fun read(file: File): Pair<ImageTensor, ImageTensor> {
            val options = Interpreter.Options().setUseXNNPACK(false)
            return Interpreter(file, options).use { model ->
                require(model.inputTensorCount == 1 && model.outputTensorCount == 1)
                model.getInputTensor(0).imageTensor() to model.getOutputTensor(0).imageTensor()
            }
        }

        private fun Tensor.imageTensor(): ImageTensor {
            val shape = shapeSignature()
            require(dataType() == DataType.FLOAT32 && shape.size == 4 && (shape[0] == 1 || shape[0] == -1))
            val interleaved = shape[3] == 1 || shape[3] == 3
            val channels = if (interleaved) shape[3] else shape[1]
            require(channels == 1 || channels == 3)
            return ImageTensor(
                name = name(),
                channels = channels,
                height = shape[if (interleaved) 1 else 2].takeIf { it > 0 },
                width = shape[if (interleaved) 2 else 3].takeIf { it > 0 },
                interleaved = interleaved
            )
        }
    }
}