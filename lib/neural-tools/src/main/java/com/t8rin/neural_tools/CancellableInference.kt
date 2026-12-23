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

package com.t8rin.neural_tools

import android.os.CancellationSignal
import com.t8rin.litert.FloatModel
import kotlinx.coroutines.suspendCancellableCoroutine
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.FloatBuffer
import kotlin.coroutines.resumeWithException

internal fun openLiteRtInterpreter(file: File, threads: Int = 4) = Interpreter(
    file,
    Interpreter.Options().apply {
        setNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, threads))
        isCancellable = true
    }
)

suspend fun <T> withCancellableInference(
    onCancellation: (T) -> Unit = {},
    action: (CancellationSignal) -> T
): T = suspendCancellableCoroutine { continuation ->
    val signal = CancellationSignal()
    continuation.invokeOnCancellation { signal.cancel() }
    runCatching { action(signal) }.onSuccess { result ->
        continuation.resume(result) { _, cancelled, _ -> onCancellation(cancelled) }
    }.onFailure(continuation::resumeWithException)
}

internal fun FloatModel.runCancellable(
    signal: CancellationSignal?,
    input: FloatArray,
    shape: IntArray,
    outputShape: IntArray,
    vararg conditions: FloatArray
): FloatArray = try {
    signal?.setOnCancelListener(::cancel)
    signal?.throwIfCanceled()
    run(input, shape, outputShape, *conditions)
} finally {
    signal?.setOnCancelListener(null)
}

internal suspend fun Interpreter.runCancellable(
    input: FloatArray,
    shape: IntArray,
    outputSize: Int
): FloatArray = runCancellable {
    val output = FloatArray(outputSize)
    resizeInput(0, shape)
    run(FloatBuffer.wrap(input), FloatBuffer.wrap(output))
    output
}

internal suspend fun <T> Interpreter.runCancellable(
    block: Interpreter.() -> T
): T = withCancellableInference { signal ->
    try {
        signal.setOnCancelListener { setCancelled(true) }
        signal.throwIfCanceled()
        block()
    } finally {
        signal.setOnCancelListener(null)
        if (signal.isCanceled) setCancelled(false)
    }
}