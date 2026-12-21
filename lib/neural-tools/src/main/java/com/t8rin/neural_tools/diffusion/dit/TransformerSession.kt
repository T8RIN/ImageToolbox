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

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.platform.Fp16Conversions
import android.os.Build
import android.os.SharedMemory
import com.t8rin.neural_tools.imageTensor
import com.t8rin.neural_tools.runCancellable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.nio.ShortBuffer

internal inline fun <T> tensors(block: TransformerSession.() -> T): T =
    TransformerSession().use(block)

internal class TransformerSession : AutoCloseable {

    private val resources = mutableListOf<AutoCloseable>()

    fun <T : AutoCloseable> keep(resource: T): T = resource.also { resources.add(it) }

    fun floats(values: FloatArray, vararg shape: Int) = keep(imageTensor(values, *shape))

    // The joint inputs for a 1024 px photo can exceed the Java heap if copied every step.
    fun jointInput(length: Int, channels: Int): Pair<FloatBuffer, OnnxTensor> {
        val bytes = length * channels * Float.SIZE_BYTES
        val buffer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val mapped = SharedMemory.create(null, bytes).use { it.mapReadWrite() }
            keep(AutoCloseable { SharedMemory.unmap(mapped) })
            mapped
        } else ByteBuffer.allocateDirect(bytes)

        val values = buffer.order(ByteOrder.nativeOrder()).asFloatBuffer()
        val tensor = OnnxTensor.createTensor(
            OrtEnvironment.getEnvironment(),
            values,
            longArrayOf(1, length.toLong(), channels.toLong())
        )
        return values to keep(tensor)
    }

    fun half(values: FloatArray, vararg shape: Int): OnnxTensor {
        val buffer = Fp16Conversions.convertFloatBufferToFp16Buffer(FloatBuffer.wrap(values))
        return half(buffer, *shape)
    }

    fun half(values: ShortBuffer, vararg shape: Int) = keep(
        OnnxTensor.createTensor(
            OrtEnvironment.getEnvironment(),
            values,
            shape.map(Int::toLong).toLongArray(),
            OnnxJavaType.FLOAT16
        )
    )

    fun ids(values: LongArray, vararg shape: Int) = keep(
        OnnxTensor.createTensor(
            OrtEnvironment.getEnvironment(),
            LongBuffer.wrap(values),
            shape.map(Int::toLong).toLongArray()
        )
    )

    suspend fun OrtSession.evaluate(vararg inputs: Pair<String, OnnxTensor>) =
        keep(runCancellable(mapOf(*inputs)))

    override fun close() {
        resources.asReversed().forEach { it.close() }
    }
}

internal fun OrtSession.Result.tensor(name: String) = get(name).get() as OnnxTensor

internal fun OrtSession.Result.values(name: String): FloatArray = tensor(name).floatBuffer.let {
    if (it.hasArray()) it.array() else FloatArray(it.remaining()).also(it::get)
}