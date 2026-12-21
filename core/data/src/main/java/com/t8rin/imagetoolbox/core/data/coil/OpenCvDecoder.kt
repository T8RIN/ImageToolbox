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

package com.t8rin.imagetoolbox.core.data.coil

import androidx.core.graphics.createBitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.DecodeUtils
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.request.maxBitmapSize
import coil3.size.pxOrElse
import kotlinx.coroutines.runInterruptible
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.encodeUtf8
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc
import kotlin.math.roundToInt

internal class OpenCvDecoder private constructor(
    private val source: ImageSource,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult? = runInterruptible {
        if (!isAvailable) return@runInterruptible null

        val input = source.source()
        val isRgbRaster = input.rangeEquals(0, raster) && input.rangeEquals(20, rgbEncoding)
        val isRgb = isRgbRaster || input.rangeEquals(0, pam)
        val mat = if (isRgbRaster) {
            // OpenCV accepts standard BGR Sun Raster but rejects the same layout tagged RGB.
            val bytes = input.readByteArray()
            bytes[23] = 1
            val encoded = Mat(1, bytes.size, CvType.CV_8U)
            try {
                encoded.put(0, 0, bytes)
                Imgcodecs.imdecode(encoded, Imgcodecs.IMREAD_UNCHANGED)
            } finally {
                encoded.release()
            }
        } else Imgcodecs.imread(source.file().toString(), Imgcodecs.IMREAD_UNCHANGED)
        try {
            if (mat.empty()) return@runInterruptible null

            val scale = DecodeUtils.computeSizeMultiplier(
                srcWidth = mat.cols(),
                srcHeight = mat.rows(),
                dstWidth = options.size.width.pxOrElse { mat.cols() },
                dstHeight = options.size.height.pxOrElse { mat.rows() },
                scale = options.scale,
                maxSize = options.maxBitmapSize
            )
            if (scale < 1.0) {
                val size = Size(
                    (mat.cols() * scale).roundToInt().coerceAtLeast(1).toDouble(),
                    (mat.rows() * scale).roundToInt().coerceAtLeast(1).toDouble()
                )
                Imgproc.resize(mat, mat, size, 0.0, 0.0, Imgproc.INTER_AREA)
            }

            when (mat.depth()) {
                CvType.CV_16U -> mat.convertTo(mat, CvType.CV_8U, 1.0 / 257)
                CvType.CV_32F -> {
                    // Map linear HDR and PFM values to the display range.
                    Core.max(mat, Scalar.all(0.0), mat)
                    Core.pow(mat, 1.0 / 2.2, mat)
                    val peak = Core.norm(mat, Core.NORM_INF).coerceAtLeast(1.0)
                    mat.convertTo(mat, CvType.CV_8U, 255.0 / peak)
                }
            }
            if (mat.channels() == 2) {
                val channels = mutableListOf<Mat>()
                try {
                    Core.split(mat, channels)
                    val [gray, alpha] = channels
                    Core.merge(listOf(gray, gray, gray, alpha), mat)
                } finally {
                    channels.forEach(Mat::release)
                }
            } else if (mat.channels() == 3 && !isRgb) {
                Imgproc.cvtColor(mat, mat, Imgproc.COLOR_BGR2RGB)
            }

            val bitmap = createBitmap(mat.cols(), mat.rows())
            Utils.matToBitmap(mat, bitmap, true)
            DecodeResult(
                image = bitmap.asImage(),
                isSampled = scale < 1.0
            )
        } finally {
            mat.release()
        }
    }

    class Factory : Decoder.Factory {
        private val signatures = listOf(
            raster,
            "#?RADIANCE".encodeUtf8(),
            "#?RGBE".encodeUtf8()
        )

        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? {
            val source = result.source.source()
            val isNetpbm = source.request(3) && source.buffer[0] == 'P'.code.toByte() &&
                    source.buffer[1].toInt().toChar() in "1234567Ff" &&
                    source.buffer[2].toInt().toChar().isWhitespace()
            return if (isNetpbm || signatures.any { source.rangeEquals(0, it) }) {
                OpenCvDecoder(result.source, options)
            } else null
        }
    }

    private companion object {
        val raster = "59a66a95".decodeHex()
        val rgbEncoding = "00000003".decodeHex()
        val pam = "P7".encodeUtf8()
        val isAvailable by lazy { OpenCVLoader.initLocal() }
    }
}