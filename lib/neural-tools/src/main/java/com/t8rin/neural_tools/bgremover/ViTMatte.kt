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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.litert.FloatModel
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.withCancellableInference
import com.t8rin.neural_tools.writeRgbPlanes
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import kotlin.math.roundToInt

object ViTMatte {
    private const val MODEL = "vitmatte_small_int8.tflite"
    private const val LONGEST_SIDE = 768
    private val openCvReady by lazy(OpenCVLoader::initLocal)
    private val sessionLock = Mutex()
    private var session: FloatModel? = null

    val model: DownloadableModel
        field = ModelFiles(
            "vitmatte",
            ModelFiles.Model(
                name = MODEL,
                size = 28_195_288L,
                sha256 = "06d6094f01d0e8e3037094725240c08155a4c522a4c32a661f026c8ace0cc7dd"
            ),
            name = "ViTMatte Small"
        )

    suspend fun refine(source: Bitmap, cutout: Bitmap): Bitmap? {
        require(source.width == cutout.width && source.height == cutout.height)
        val ratio = minOf(1f, LONGEST_SIDE.toFloat() / maxOf(source.width, source.height))
        val width = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val height = (source.height * ratio).roundToInt().coerceAtLeast(1)
        val scaledCutout = cutout.scale(width, height)
        val matte = try {
            trimap(scaledCutout)
        } finally {
            if (scaledCutout !== cutout) scaledCutout.recycle()
        }
        if (matte.none { it == 0.5f }) return null

        val inputWidth = (width + 31) / 32 * 32
        val inputHeight = (height + 31) / 32 * 32
        val size = inputWidth * inputHeight
        val input = FloatArray(size * 4)
        val scaledSource = source.scale(width, height)
        try {
            scaledSource.writeRgbPlanes(
                input, rowStride = inputWidth, planeSize = size, signed = true
            )
        } finally {
            if (scaledSource !== source) scaledSource.recycle()
        }
        val job = currentCoroutineContext()
        for (y in 0 until height) {
            job.ensureActive()
            matte.copyInto(input, 3 * size + y * inputWidth, y * width, (y + 1) * width)
        }
        val output = predict(input, inputWidth, inputHeight)
        val alphaPixels = IntArray(width * height) { index ->
            val value = if (matte[index] == 0.5f) {
                output[(index / width) * inputWidth + index % width]
            } else matte[index]
            val gray = (value.coerceIn(0f, 1f) * 255).roundToInt()
            Color.rgb(gray, gray, gray)
        }
        val result = createBitmap(source.width, source.height)
        try {
            val mask = Bitmap.createBitmap(alphaPixels, width, height, Bitmap.Config.ARGB_8888)
            try {
                Canvas(result).drawBitmap(
                    mask, null, Rect(0, 0, source.width, source.height),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
            } finally {
                mask.recycle()
            }
            val colorsRow = IntArray(source.width)
            val alphaRow = IntArray(source.width)
            for (y in 0 until source.height) {
                job.ensureActive()
                source.getPixels(colorsRow, 0, source.width, 0, y, source.width, 1)
                result.getPixels(alphaRow, 0, source.width, 0, y, source.width, 1)
                for (x in colorsRow.indices) {
                    val alpha = minOf(Color.alpha(colorsRow[x]), Color.red(alphaRow[x]))
                    colorsRow[x] = (alpha shl 24) or (colorsRow[x] and 0x00ffffff)
                }
                result.setPixels(colorsRow, 0, source.width, 0, y, source.width, 1)
            }
            return result
        } catch (error: Throwable) {
            result.recycle()
            throw error
        }
    }

    private suspend fun predict(
        input: FloatArray,
        width: Int,
        height: Int
    ): FloatArray = sessionLock.withLock {
        val current = session ?: FloatModel(
            model.file(MODEL),
            Runtime.getRuntime().availableProcessors().coerceIn(1, 6)
        ).also { session = it }

        try {
            withCancellableInference { signal ->
                current.runCancellable(
                    signal = signal,
                    input = input,
                    shape = intArrayOf(1, 4, height, width),
                    outputShape = intArrayOf(1, 1, height, width)
                )
            }
        } catch (error: Throwable) {
            closeSession()
            throw error
        }
    }

    suspend fun close() = sessionLock.withLock { closeSession() }

    private fun closeSession() {
        session?.close()
        session = null
    }

    private fun trimap(cutout: Bitmap): FloatArray {
        check(openCvReady)
        val rgba = Mat()
        val alpha = Mat()
        val eroded = Mat()
        val dilated = Mat()
        val radius = (maxOf(cutout.width, cutout.height) / 128).coerceAtLeast(2)
        val kernel = Mat.ones(radius * 2 + 1, radius * 2 + 1, CvType.CV_8UC1)
        try {
            Utils.bitmapToMat(cutout, rgba)
            Core.extractChannel(rgba, alpha, 3)
            Imgproc.erode(alpha, eroded, kernel)
            Imgproc.dilate(alpha, dilated, kernel)
            val size = cutout.width * cutout.height
            val minAlpha = ByteArray(size).also { eroded.get(0, 0, it) }
            val maxAlpha = ByteArray(size).also { dilated.get(0, 0, it) }
            return FloatArray(size) { index ->
                when {
                    (minAlpha[index].toInt() and 255) >= 232 -> 1f
                    (maxAlpha[index].toInt() and 255) <= 24 -> 0f
                    else -> 0.5f
                }
            }
        } finally {
            kernel.release()
            dilated.release()
            eroded.release()
            alpha.release()
            rgba.release()
        }
    }
}