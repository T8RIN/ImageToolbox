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

import android.os.Build
import android.os.SharedMemory
import com.t8rin.neural_tools.runCancellable
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer

internal class TransformerTensor(
    val values: Buffer,
    val shape: IntArray
)

internal fun floats(values: FloatArray, vararg shape: Int) =
    TransformerTensor(FloatBuffer.wrap(values), shape)

internal fun ids(values: LongArray, vararg shape: Int) =
    TransformerTensor(IntBuffer.wrap(IntArray(values.size) { values[it].toInt() }), shape)

internal inline fun <T> tensors(block: TransformerSession.() -> T): T =
    TransformerSession().use(block)

internal class TransformerSession : AutoCloseable {

    private val resources = mutableListOf<AutoCloseable>()

    fun <T : AutoCloseable> keep(resource: T): T = resource.also { resources.add(it) }

    // Joint states and the image conditioning cache can exceed the Java heap at 1024 px.
    fun buffer(size: Int): FloatBuffer {
        val bytes = size * Float.SIZE_BYTES
        val buffer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val mapped = SharedMemory.create(null, bytes).use { it.mapReadWrite() }
            keep(AutoCloseable { SharedMemory.unmap(mapped) })
            mapped
        } else ByteBuffer.allocateDirect(bytes)

        return buffer.order(ByteOrder.nativeOrder()).asFloatBuffer()
    }

    fun jointInput(length: Int, channels: Int): Pair<FloatBuffer, TransformerTensor> {
        val values = buffer(length * channels)
        return values to TransformerTensor(values.duplicate(), intArrayOf(1, length, channels))
    }

    override fun close() {
        resources.asReversed().forEach { it.close() }
    }
}

internal suspend fun Interpreter.evaluate(
    vararg inputs: Pair<String, TransformerTensor>,
    output: String? = null,
    destination: ((name: String, size: Int) -> FloatBuffer?)? = null
) = evaluate(mapOf(*inputs), output, destination)

internal suspend fun Interpreter.evaluate(
    inputs: Map<String, TransformerTensor>,
    output: String? = null,
    destination: ((name: String, size: Int) -> FloatBuffer?)? = null
): Map<String, TransformerTensor> = runCancellable {
    val buffers = Array<Any>(inputTensorCount) { index ->
        val tensor = getInputTensor(index)
        val input = inputs.getValue(tensor.name())
        if (!tensor.shape().contentEquals(input.shape)) resizeInput(index, input.shape)
        input.values.rewind()
    }
    runForMultipleInputsOutputs(buffers, emptyMap())
    buildMap {
        repeat(outputTensorCount) { index ->
            val tensor = getOutputTensor(index)
            if (output != null && tensor.name() != output) return@repeat
            val bytes = tensor.asReadOnlyBuffer().order(ByteOrder.nativeOrder())
            val values = when (tensor.dataType()) {
                DataType.INT32 -> {
                    val ints = bytes.asIntBuffer()
                    IntBuffer.wrap(IntArray(ints.remaining()).also(ints::get))
                }

                DataType.FLOAT32 -> {
                    val floats = bytes.asFloatBuffer()
                    val target = destination?.invoke(tensor.name(), floats.remaining())
                        ?: FloatBuffer.allocate(floats.remaining())
                    target.clear()
                    target.put(floats)
                    target.flip()
                    target
                }

                else -> error("Unsupported tensor type ${tensor.dataType()}")
            }
            put(tensor.name(), TransformerTensor(values, tensor.shape()))
        }
    }
}

internal fun Map<String, TransformerTensor>.values(name: String): FloatArray =
    (getValue(name).values as FloatBuffer).array()