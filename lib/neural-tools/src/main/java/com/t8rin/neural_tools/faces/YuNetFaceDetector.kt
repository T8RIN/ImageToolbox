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

package com.t8rin.neural_tools.faces

import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.scale
import com.t8rin.litert.FloatModel
import com.t8rin.neural_tools.NeuralTool
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.withCancellableInference
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.lang.ref.SoftReference
import java.nio.IntBuffer
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

object YuNetFaceDetector : NeuralTool() {

    private const val MAX_SIZE = 960
    private const val SCORE_THRESHOLD = 0.7f
    private val mutex = Mutex()
    private val session by lazy { openModel() }
    private var input = SoftReference<Input>(null)

    private fun openModel(): FloatModel {
        val file = File(context.cacheDir, "face_detection_yunet_2026may.tflite")
        context.assets.open(file.name).use { source ->
            if (file.length() != source.available().toLong()) {
                file.outputStream().use { source.copyTo(it) }
            }
        }
        return FloatModel(
            file = file,
            threads = 4
        )
    }

    suspend fun detect(image: Bitmap): List<RectF> = detectWithLandmarks(image).map { it.bounds }

    suspend fun detectWithLandmarks(image: Bitmap): List<Face> {
        val scale = minOf(1f, MAX_SIZE.toFloat() / maxOf(image.width, image.height))
        val width = (image.width * scale).roundToInt().coerceAtLeast(1)
        val height = (image.height * scale).roundToInt().coerceAtLeast(1)
        val resized = image.scale(
            width = width,
            height = height
        )
        val faces = try {
            detectFaces(resized)
        } finally {
            if (resized !== image) resized.recycle()
        }
        return faces.mapNotNull { face ->
            val bounds = RectF(
                (face.x / width).coerceIn(0f, 1f),
                (face.y / height).coerceIn(0f, 1f),
                ((face.x + face.width) / width).coerceIn(0f, 1f),
                ((face.y + face.height) / height).coerceIn(0f, 1f)
            )
            if (bounds.isEmpty) return@mapNotNull null
            Face(
                bounds = bounds,
                landmarks = face.landmarks.map { PointF(it.x / width, it.y / height) }
            )
        }
    }

    suspend fun detectEyes(
        image: Bitmap,
        minEyeSize: Double
    ): List<Rect> = buildList {
        for (face in detectFaces(image)) {
            val radius = maxOf(minEyeSize, minOf(face.width, face.height) * 0.16) / 2
            for (i in 0..1) {
                val eye = face.landmarks[i]
                val rect = Rect(
                    (eye.x - radius).roundToInt().coerceIn(0, image.width - 1),
                    (eye.y - radius).roundToInt().coerceIn(0, image.height - 1),
                    (eye.x + radius).roundToInt().coerceIn(0, image.width),
                    (eye.y + radius).roundToInt().coerceIn(0, image.height)
                )
                if (!rect.isEmpty) add(rect)
            }
        }
    }

    private suspend fun detectFaces(image: Bitmap): List<Detection> = mutex.withLock {
        val bitmap = if (image.config == Bitmap.Config.ARGB_8888) {
            image
        } else requireNotNull(image.copy(Bitmap.Config.ARGB_8888, false))

        val reusable = bitmap.width * bitmap.height <= 1920 * 1080
        val buffers: Input
        try {
            buffers = input.get()?.takeIf { it.matches(bitmap) } ?: Input(bitmap).also {
                if (reusable) input = SoftReference(it)
            }
            buffers.write(bitmap)
        } finally {
            if (bitmap !== image) bitmap.recycle()
        }
        if (reusable) buffers.detect(session) else openModel().use { buffers.detect(it) }
    }

    private class Input(bitmap: Bitmap) {
        private val width = bitmap.width
        private val height = bitmap.height
        private val stride = bitmap.rowBytes / Int.SIZE_BYTES
        private val paddedWidth = (width + 31) / 32 * 32 + 1
        private val paddedHeight = (height + 31) / 32 * 32 + 1
        private val pixels = IntArray(stride * height)
        private val values = FloatArray(paddedWidth * paddedHeight * 3)

        fun matches(bitmap: Bitmap): Boolean =
            bitmap.width == width && bitmap.height == height && bitmap.rowBytes == stride * Int.SIZE_BYTES

        suspend fun write(bitmap: Bitmap) {
            bitmap.copyPixelsToBuffer(IntBuffer.wrap(pixels))
            val context = currentCoroutineContext()
            for (y in 0 until height) {
                context.ensureActive()
                var offset = ((y + 1) * paddedWidth + 1) * 3
                for (x in 0 until width) {
                    val pixel = pixels[y * stride + x]
                    values[offset++] = (pixel ushr 16 and 255).toFloat()
                    values[offset++] = (pixel ushr 8 and 255).toFloat()
                    values[offset++] = (pixel and 255).toFloat()
                }
            }
        }

        suspend fun detect(model: FloatModel): List<Detection> {
            val cells = (paddedWidth / 32) * (paddedHeight / 32) * 21
            val output = withCancellableInference { signal ->
                model.runCancellable(
                    signal = signal,
                    input = values,
                    shape = intArrayOf(1, paddedHeight, paddedWidth, 3),
                    outputShape = intArrayOf(1, 1, cells, 16)
                )
            }
            return decode(
                output = output,
                width = paddedWidth - 1,
                height = paddedHeight - 1
            )
        }
    }

    private fun decode(
        output: FloatArray,
        width: Int,
        height: Int
    ): List<Detection> {
        val candidates = mutableListOf<Detection>()
        var offset = 0
        for (stride in intArrayOf(8, 16, 32)) {
            val columns = width / stride
            val rows = height / stride
            for (i in 0 until columns * rows) {
                val start = offset
                offset += 16
                val score = sqrt(output[start] * output[start + 1])
                if (score < SCORE_THRESHOLD) continue
                val col = i % columns
                val row = i / columns
                val w = exp(output[start + 4]) * stride
                val h = exp(output[start + 5]) * stride
                candidates.add(
                    Detection(
                        x = (col + output[start + 2]) * stride - w / 2,
                        y = (row + output[start + 3]) * stride - h / 2,
                        width = w,
                        height = h,
                        score = score,
                        landmarks = List(5) { index ->
                            val point = start + 6 + index * 2
                            PointF(
                                (col + output[point]) * stride,
                                (row + output[point + 1]) * stride
                            )
                        }
                    )
                )
            }
        }
        if (candidates.size < 2) return candidates
        candidates.sortByDescending { it.score }
        return buildList {
            for (candidate in candidates.take(5000)) {
                if (candidate.score <= SCORE_THRESHOLD) break
                if (none { it.overlaps(candidate) }) add(candidate)
            }
        }
    }

    private class Detection(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val score: Float,
        val landmarks: List<PointF>
    ) {
        private val box = Rect(
            x.toInt(),
            y.toInt(),
            x.toInt() + width.toInt(),
            y.toInt() + height.toInt()
        )

        fun overlaps(other: Detection): Boolean {
            val a = box
            val b = other.box
            if (!Rect.intersects(a, b)) return false
            val w = minOf(a.right, b.right) - maxOf(a.left, b.left)
            val h = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
            val area = w * h
            return area.toFloat() / (a.width() * a.height() + b.width() * b.height() - area) > 0.3f
        }
    }

    data class Face(
        val bounds: RectF,
        val landmarks: List<PointF>
    )
}