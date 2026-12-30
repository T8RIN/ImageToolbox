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
import android.os.CancellationSignal
import com.t8rin.neural_tools.CpuModel
import com.t8rin.neural_tools.DownloadProgress
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import org.opencv.android.OpenCVLoader
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.floor

internal object SelfieBackgroundRemover : GenericBackgroundRemover(
    path = "selfie_segmenter.tflite",
    liteRtChecksum = "191ac9529ae506ee0beefa6b2c945a172dab9d07d1e802a290a4e4038226658b",
    trainedSize = 256
) {
    private val openCvReady by lazy(OpenCVLoader::initLocal)

    init {
        downloadState.update { true }
    }

    override fun checkModel() = true

    override fun startDownload(forced: Boolean) = emptyFlow<DownloadProgress>()

    override fun removeBackground(
        image: Bitmap,
        trainedSize: Int?,
        cancellation: CancellationSignal?
    ): Bitmap {
        cancellation?.throwIfCanceled()
        check(openCvReady)
        val result = image.copy(Bitmap.Config.ARGB_8888, true)
        try {
            val input = result.selfieInput()
            cancellation?.throwIfCanceled()
            val output = CpuModel(
                asset = modelFile.name,
                threads = 4,
                context = context
            ).use { model ->
                model.run(input) { it.single().readFloat() }
            }
            cancellation?.throwIfCanceled()
            result.applyMask(output, cancellation)
            return result
        } catch (error: Throwable) {
            result.recycle()
            throw error
        }
    }

    // Match the 11-bit bilinear weights and rounding of the original CPU segmenter.
    private fun Bitmap.selfieInput(): FloatArray {
        val size = trainedSize!!
        val input = FloatArray(size * size * 3)
        val top = IntArray(width)
        val bottom = IntArray(width)
        var index = 0
        for (y in 0 until size) {
            val fy = (y + 0.5f) * height / size - 0.5f
            val row = floor(fy).toInt()
            val wy = ((fy - row) * 2048).toInt()
            getPixels(top, 0, width, 0, row.coerceIn(0, height - 1), width, 1)
            getPixels(bottom, 0, width, 0, (row + 1).coerceAtMost(height - 1), width, 1)
            for (x in 0 until size) {
                val fx = ((x + 0.5f) * width / size - 0.5f).coerceIn(0f, width - 1f)
                val left = fx.toInt()
                val right = (left + 1).coerceAtMost(width - 1)
                val wx = ((fx - left) * 2048).toInt()
                for (shift in 16 downTo 0 step 8) {
                    fun sample(pixels: IntArray): Int {
                        val a = pixels[left].premultipliedChannel(shift)
                        val b = pixels[right].premultipliedChannel(shift)
                        return (a * (2048 - wx) + b * wx) shr 4
                    }

                    val upper = (sample(top) * (2048 - wy)) shr 16
                    val lower = (sample(bottom) * wy) shr 16
                    input[index++] = ((upper + lower + 2) shr 2) * (1f / 255f)
                }
            }
        }
        return input
    }

    private fun Int.premultipliedChannel(shift: Int): Int {
        val channel = this ushr shift and 255
        return (channel * (this ushr 24) + 127) / 255
    }

    private fun Bitmap.applyMask(output: FloatArray, cancellation: CancellationSignal?) {
        val size = trainedSize!!
        val mask = Mat(size, size, CvType.CV_32FC1)
        val scaled = Mat()
        try {
            mask.put(0, 0, output)
            Imgproc.resize(mask, scaled, Size(width.toDouble(), height.toDouble()))
            val confidence = FloatArray(width)
            val pixels = IntArray(width)
            setHasAlpha(true)
            for (y in 0 until height) {
                cancellation?.throwIfCanceled()
                scaled.get(y, 0, confidence)
                getPixels(pixels, 0, width, 0, y, width, 1)
                for (x in pixels.indices) {
                    if (((1.0 - confidence[x]) * 255).toInt() >= 100) pixels[x] = 0
                }
                setPixels(pixels, 0, width, 0, y, width, 1)
            }
        } finally {
            scaled.release()
            mask.release()
        }
    }
}