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

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.litert.FloatModel
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.withCancellableInference
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt

object Rife {
    private const val MODEL = "rife49.tflite"
    val model: DownloadableModel
        field = ModelFiles(
            "rife",
            ModelFiles.Model(
                name = MODEL,
                size = 21_425_176L,
                sha256 = "321a5c106df7872c3ce6012fa87373e503882881f680293eba5ac6b798a1d944"
            ),
            name = "RIFE v4.9"
        )

    fun isDownloaded() = model.isDownloaded()

    fun open(): Session {
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        return Session(FloatModel(model.file(MODEL), threads))
    }

    class Session internal constructor(private val session: FloatModel) : AutoCloseable {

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
                val size = width * height
                val input = FloatArray(size * 6)
                var opacityInput: FloatArray? = null
                val row = IntArray(width)
                val job = currentCoroutineContext()
                for (y in 0 until height) {
                    job.ensureActive()
                    for (frame in 0..1) {
                        val bitmap = if (frame == 0) first else second
                        bitmap.getPixels(row, 0, width, 0, y, width, 1)
                        for (x in row.indices) {
                            val color = row[x]
                            val opacity = Color.alpha(color) / 255f
                            val offset = (y * width + x) * 6 + frame * 3
                            input[offset] = Color.red(color) * opacity / 255f
                            input[offset + 1] = Color.green(color) * opacity / 255f
                            input[offset + 2] = Color.blue(color) * opacity / 255f
                            if (opacity < 1f) {
                                val values = opacityInput ?: FloatArray(input.size) { 1f }.also {
                                    opacityInput = it
                                }
                                values.fill(opacity, offset, offset + 3)
                            }
                        }
                    }
                }
                val shape = intArrayOf(1, height, width, 6)
                val outputShape = intArrayOf(1, height, width, 3)
                val rgb = withCancellableInference { signal ->
                    session.runCancellable(signal, input, shape, outputShape)
                }
                val alpha = opacityInput?.let {
                    withCancellableInference { signal ->
                        session.runCancellable(signal, it, shape, outputShape)
                    }
                }
                val pixels = IntArray(size)
                for (y in 0 until height) {
                    job.ensureActive()
                    for (x in 0 until width) {
                        val index = y * width + x
                        val opacity = alpha?.get(index * 3)?.coerceIn(0f, 1f) ?: 1f
                        val divisor = opacity.coerceAtLeast(1f / 255)
                        pixels[index] = Color.argb(
                            opacity.channel(),
                            (rgb[index * 3] / divisor).channel(),
                            (rgb[index * 3 + 1] / divisor).channel(),
                            (rgb[index * 3 + 2] / divisor).channel()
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

        private fun Float.channel(): Int = (coerceIn(0f, 1f) * 255).roundToInt()

        override fun close() = session.close()
    }
}
