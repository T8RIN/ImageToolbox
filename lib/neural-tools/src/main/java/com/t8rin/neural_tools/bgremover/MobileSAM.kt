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

package com.t8rin.neural_tools.bgremover

import android.graphics.Bitmap
import android.graphics.RectF
import android.os.CancellationSignal
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.NeuralTool
import com.t8rin.neural_tools.openLiteRtInterpreter
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.FloatBuffer
import kotlin.math.exp
import kotlin.math.roundToInt

object MobileSAM : NeuralTool() {
    private const val ENCODER = "mobile_sam_image_encoder.tflite"
    private const val DECODER = "sam_mask_decoder_single.tflite"
    private const val ENCODER_CHECKSUM =
        "6f57039ed7705712546ab664468a668bb69da58a2cedbe76d6183d3e8b2beaab"

    private val models = ModelFiles(
        "mobile_sam",
        ModelFiles.Model(
            name = ENCODER,
            size = 27_897_172L,
            sha256 = ENCODER_CHECKSUM
        ),
        ModelFiles.Model(
            name = DECODER,
            size = 24_700_556L,
            sha256 = "e8c031c745b843b5d9bf7488b2e2e62d143c36ce27587b9a39c2fced4f08ef07"
        )
    )

    data class Point(
        val x: Float,
        val y: Float,
        val positive: Boolean
    )

    fun isDownloaded() = models.isDownloaded()
    suspend fun download(onProgress: suspend (Float) -> Unit) = models.download(onProgress)
    fun deleteModels() = models.delete()

    fun openSession(image: Bitmap, cancellation: CancellationSignal? = null): Session {
        check(isDownloaded()) { "Download MobileSAM models first" }
        return Session(image, cancellation)
    }

    internal fun autoRemove(image: Bitmap, cancellation: CancellationSignal?): Bitmap {
        val proxy = image.scale(320, 320)
        val pixels = IntArray(320 * 320)
        try {
            val foreground = U2NetPortableBackgroundRemover.removeBackground(
                image = proxy,
                cancellation = cancellation
            )
            try {
                foreground.getPixels(pixels, 0, 320, 0, 0, 320, 320)
            } finally {
                foreground.recycle()
            }
        } finally {
            if (proxy !== image) proxy.recycle()
        }
        var left = 320
        var top = 320
        var right = -1
        var bottom = -1
        for (i in pixels.indices) {
            if ((pixels[i] ushr 24) > 128) {
                left = minOf(left, i % 320)
                top = minOf(top, i / 320)
                right = maxOf(right, i % 320)
                bottom = maxOf(bottom, i / 320)
            }
        }
        check(right >= left && bottom >= top) { "No foreground object found" }
        val box = RectF(left / 320f, top / 320f, (right + 1) / 320f, (bottom + 1) / 320f)
        return openSession(image, cancellation).use { it.segment(emptyList(), cancellation, box) }
    }

    class Session internal constructor(
        private val image: Bitmap,
        cancellation: CancellationSignal?
    ) : Closeable {
        private val width: Int
        private val height: Int
        private val embeddings: FloatArray
        private val decoder: Interpreter

        init {
            val scale = 1024f / maxOf(image.width, image.height)
            width = (image.width * scale).roundToInt().coerceIn(1, 1024)
            height = (image.height * scale).roundToInt().coerceIn(1, 1024)
            val resized = image.scale(width, height)
            val pixels = IntArray(width * height)
            resized.getPixels(pixels, 0, width, 0, 0, width, height)
            if (resized !== image) resized.recycle()
            val buffer = FloatArray(1024 * 1024 * 3)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val pixel = pixels[y * width + x]
                    val offset = (y * 1024 + x) * 3
                    buffer[offset] = (pixel shr 16 and 255).toFloat()
                    buffer[offset + 1] = (pixel shr 8 and 255).toFloat()
                    buffer[offset + 2] = (pixel and 255).toFloat()
                }
            }
            cancellation?.throwIfCanceled()
            embeddings = LiteRtSession(models.file(ENCODER), ENCODER_CHECKSUM).use {
                it.run(buffer)
            }
            cancellation?.throwIfCanceled()
            decoder = openLiteRtInterpreter(models.file(DECODER))
        }

        fun segment(
            points: List<Point>,
            cancellation: CancellationSignal? = null,
            box: RectF? = null,
            outputImage: Bitmap = image
        ): Bitmap {
            require(points.any { it.positive } || box != null) { "Select a foreground point first" }
            val outputWidth = outputImage.width
            val outputHeight = outputImage.height
            val count = points.size + if (box != null) 2 else 1
            val prompts = FloatArray(count * 3)
            points.forEachIndexed { index, point ->
                prompts[index * 3] = point.x.coerceIn(0f, 1f) * width
                prompts[index * 3 + 1] = point.y.coerceIn(0f, 1f) * height
                prompts[index * 3 + 2] = if (point.positive) 1f else 0f
            }
            if (box == null) {
                prompts[prompts.lastIndex] = -1f
            } else {
                val offset = points.size * 3
                prompts[offset] = box.left * width
                prompts[offset + 1] = box.top * height
                prompts[offset + 2] = 2f
                prompts[offset + 3] = box.right * width
                prompts[offset + 4] = box.bottom * height
                prompts[offset + 5] = 3f
            }

            val mask = FloatArray(1024 * 1024)
            try {
                cancellation?.setOnCancelListener { decoder.setCancelled(true) }
                cancellation?.throwIfCanceled()
                decoder.resizeInput(0, intArrayOf(1, count, 1, 3))
                decoder.runForMultipleInputsOutputs(
                    arrayOf(FloatBuffer.wrap(prompts), FloatBuffer.wrap(embeddings)),
                    mapOf(0 to FloatBuffer.wrap(mask))
                )
            } finally {
                cancellation?.setOnCancelListener(null)
                if (cancellation?.isCanceled == true) decoder.setCancelled(false)
            }

            val scale = 1024f / maxOf(outputWidth, outputHeight)
            val cropWidth = (outputWidth * scale).roundToInt().coerceIn(1, 1024)
            val cropHeight = (outputHeight * scale).roundToInt().coerceIn(1, 1024)
            val pixels = IntArray(outputWidth * outputHeight)
            outputImage.getPixels(pixels, 0, outputWidth, 0, 0, outputWidth, outputHeight)
            // Crop the padded logits and interpolate before sigmoid.
            val columns = FloatArray(outputWidth) {
                ((it + 0.5f) * cropWidth / outputWidth - 0.5f).coerceIn(0f, cropWidth - 1f)
            }
            for (y in 0 until outputHeight) {
                cancellation?.throwIfCanceled()
                val row =
                    ((y + 0.5f) * cropHeight / outputHeight - 0.5f).coerceIn(0f, cropHeight - 1f)
                val top = row.toInt() * 1024
                val bottom = minOf(row.toInt() + 1, cropHeight - 1) * 1024
                val dy = row - row.toInt()
                for (x in columns.indices) {
                    val left = columns[x].toInt()
                    val right = minOf(left + 1, cropWidth - 1)
                    val dx = columns[x] - left
                    val a = mask[top + left] * (1f - dx) + mask[top + right] * dx
                    val b = mask[bottom + left] * (1f - dx) + mask[bottom + right] * dx
                    val value = a * (1f - dy) + b * dy
                    val opacity = 1f / (1f + exp(-value.coerceIn(-20f, 20f)))
                    val i = y * outputWidth + x
                    val alpha = ((pixels[i] ushr 24) * opacity).roundToInt().coerceIn(0, 255)
                    pixels[i] = (alpha shl 24) or (pixels[i] and 0xFFFFFF)
                }
            }
            return createBitmap(outputWidth, outputHeight).apply {
                setPixels(pixels, 0, outputWidth, 0, 0, outputWidth, outputHeight)
                setHasAlpha(true)
            }
        }

        override fun close() = decoder.close()
    }
}