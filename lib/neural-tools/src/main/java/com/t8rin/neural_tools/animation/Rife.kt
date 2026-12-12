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

package com.t8rin.neural_tools.animation

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.imageTensor
import com.t8rin.neural_tools.openImageSession
import com.t8rin.neural_tools.rgbPlanes
import com.t8rin.neural_tools.runCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt

object Rife {
    private const val MODEL = "rife49.onnx"
    val model: DownloadableModel
        field = ModelFiles(
            "rife",
            ModelFiles.Model(
                MODEL, 21_458_882,
                inputs = setOf("img0", "img1", "timestep"),
                outputs = listOf("output")
            ),
            name = "RIFE v4.9"
        )

    fun isDownloaded() = model.isDownloaded()

    fun open(): Session = Session(openImageSession(model.file(MODEL)))

    class Session internal constructor(private val session: OrtSession) : AutoCloseable {

        suspend fun interpolate(from: Bitmap, to: Bitmap, reversed: Boolean = false): Bitmap {
            val before = if (reversed) to else from
            val after = if (reversed) from else to
            require(before.width == after.width && before.height == after.height)
            val ratio = minOf(1f, 1024f / maxOf(before.width, before.height))
            val width = (before.width * ratio).roundToInt().coerceAtLeast(1)
            val height = (before.height * ratio).roundToInt().coerceAtLeast(1)
            val first = before.scale(width, height)
            var second = after
            try {
                second = after.scale(width, height)
                val rgb = predict(first.rgbPlanes(), second.rgbPlanes(), width, height)
                val firstAlpha = first.alphaPlanes()
                val secondAlpha = second.alphaPlanes()
                val size = width * height
                val alpha = if (firstAlpha != null || secondAlpha != null) {
                    predict(
                        firstAlpha ?: FloatArray(3 * size) { 1f },
                        secondAlpha ?: FloatArray(3 * size) { 1f },
                        width,
                        height
                    )
                } else null
                val pixels = IntArray(size)
                val job = currentCoroutineContext()
                for (y in 0 until height) {
                    job.ensureActive()
                    for (x in 0 until width) {
                        val index = y * width + x
                        val opacity = alpha?.get(index)?.coerceIn(0f, 1f) ?: 1f
                        val divisor = opacity.coerceAtLeast(1f / 255)
                        pixels[index] = Color.argb(
                            opacity.channel(),
                            (rgb[index] / divisor).channel(),
                            (rgb[index + size] / divisor).channel(),
                            (rgb[index + 2 * size] / divisor).channel()
                        )
                    }
                }
                val output = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
                return try {
                    output.scale(before.width, before.height).also {
                        if (it !== output) output.recycle()
                    }
                } catch (error: Throwable) {
                    output.recycle()
                    throw error
                }
            } finally {
                if (first !== before) first.recycle()
                if (second !== after) second.recycle()
            }
        }

        private suspend fun predict(
            before: FloatArray,
            after: FloatArray,
            width: Int,
            height: Int
        ): FloatArray = imageTensor(before, 1, 3, height, width).use { first ->
            imageTensor(after, 1, 3, height, width).use { second ->
                imageTensor(floatArrayOf(0.5f), 1).use { time ->
                    session.runCancellable(
                        mapOf(
                            "img0" to first,
                            "img1" to second,
                            "timestep" to time
                        )
                    ).use { result ->
                        // ONNX Runtime returns an independent copy of the tensor data.
                        val output = (result[0] as OnnxTensor).floatBuffer
                        if (output.hasArray() && output.arrayOffset() == 0) output.array()
                        else FloatArray(output.remaining()).also { output.get(it) }
                    }
                }
            }
        }

        private suspend fun Bitmap.alphaPlanes(): FloatArray? {
            if (!hasAlpha()) return null
            val size = width * height
            var data: FloatArray? = null
            val row = IntArray(width)
            val job = currentCoroutineContext()
            for (y in 0 until height) {
                job.ensureActive()
                getPixels(row, 0, width, 0, y, width, 1)
                for (x in row.indices) {
                    val alpha = Color.alpha(row[x])
                    if (alpha == 255) continue
                    val planes = data ?: FloatArray(size * 3) { 1f }.also { data = it }
                    val index = y * width + x
                    val opacity = alpha / 255f
                    planes[index] = opacity
                    planes[index + size] = opacity
                    planes[index + 2 * size] = opacity
                }
            }
            return data
        }

        private fun Float.channel(): Int = (coerceIn(0f, 1f) * 255).roundToInt()

        override fun close() = session.close()
    }
}
