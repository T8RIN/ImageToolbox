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

package com.t8rin.opencv_tools.forensics

import android.graphics.Bitmap
import android.graphics.Color
import com.t8rin.opencv_tools.utils.OpenCV
import com.t8rin.opencv_tools.utils.toBitmap
import com.t8rin.opencv_tools.utils.toMat
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.floor

/**
 * Pure-Kotlin MT19937 matching NumPy's `np.random.RandomState(seed)`.
 */
class NumpyRandomState(seed: Long) {
    private val mt = LongArray(N)
    private var mti = N + 1

    init {
        initGenrand(seed and 0xFFFFFFFFL)
    }

    private fun initGenrand(s: Long) {
        mt[0] = s and 0xFFFFFFFFL
        for (i in 1 until N) {
            mt[i] = (1812433253L * (mt[i - 1] xor (mt[i - 1] ushr 30)) + i) and 0xFFFFFFFFL
        }
        mti = N
    }

    fun nextUInt32(): Long {
        var y: Long
        val mag01 = longArrayOf(0x0L, MATRIX_A)
        if (mti >= N) {
            for (kk in 0 until N - M) {
                y = (mt[kk] and UPPER_MASK) or (mt[kk + 1] and LOWER_MASK)
                mt[kk] = mt[kk + M] xor (y ushr 1) xor mag01[(y and 0x1L).toInt()]
            }
            for (kk in N - M until N - 1) {
                y = (mt[kk] and UPPER_MASK) or (mt[kk + 1] and LOWER_MASK)
                mt[kk] = mt[kk + (M - N)] xor (y ushr 1) xor mag01[(y and 0x1L).toInt()]
            }
            y = (mt[N - 1] and UPPER_MASK) or (mt[0] and LOWER_MASK)
            mt[N - 1] = mt[M - 1] xor (y ushr 1) xor mag01[(y and 0x1L).toInt()]
            mti = 0
        }
        y = mt[mti++]
        y = y xor (y ushr 11)
        y = y xor ((y shl 7) and 0x9d2c5680L)
        y = y xor ((y shl 15) and 0xefc60000L)
        y = y xor (y ushr 18)
        return y and 0xFFFFFFFFL
    }

    fun nextDouble(): Double {
        val a = nextUInt32() ushr 5
        val b = nextUInt32() ushr 6
        return (a * 67108864.0 + b) / 9007199254740992.0
    }

    private fun rkInterval(max: Int): Int {
        if (max == 0) return 0
        var mask = max.toLong()
        mask = mask or (mask ushr 1)
        mask = mask or (mask ushr 2)
        mask = mask or (mask ushr 4)
        mask = mask or (mask ushr 8)
        mask = mask or (mask ushr 16)
        var value = nextUInt32() and mask
        while (value > max.toLong()) {
            value = nextUInt32() and mask
        }
        return value.toInt()
    }

    fun shuffle(arr: BooleanArray) {
        for (i in arr.size - 1 downTo 1) {
            val j = rkInterval(i)
            val tmp = arr[i]
            arr[i] = arr[j]
            arr[j] = tmp
        }
    }

    fun shuffle(arr: IntArray) {
        for (i in arr.size - 1 downTo 1) {
            val j = rkInterval(i)
            val tmp = arr[i]
            arr[i] = arr[j]
            arr[j] = tmp
        }
    }

    fun randomArgsortRows(rows: Int, cols: Int): Array<IntArray> {
        return Array(rows) {
            val vals = DoubleArray(cols) { nextDouble() }
            val indices = IntArray(cols) { it }
            // Stable argsort matching NumPy mergesort/quicksort for distinct doubles
            indices.sortedWith { a, b -> vals[a].compareTo(vals[b]) }.toIntArray()
        }
    }

    companion object {
        private const val N = 624
        private const val M = 397
        private const val MATRIX_A = 0x9908b0dfL
        private const val UPPER_MASK = 0x80000000L
        private const val LOWER_MASK = 0x7fffffffL
    }
}

/**
 * Pure-Kotlin bit/string codec for guofei9987/blind_watermark (no OpenCV dependency).
 */
object BlindWatermarkCodec {
    fun stringToBits(text: String): BooleanArray {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty()) return BooleanArray(0)
        val hex = bytes.joinToString("") { "%02x".format(it) }
        val bin = BigInteger(hex, 16).toString(2)
        return BooleanArray(bin.length) { bin[it] == '1' }
    }

    fun bitsToString(bits: DoubleArray): String {
        if (bits.isEmpty()) return ""
        val bin = buildString(bits.size) {
            for (v in bits) append(if (v >= 0.5) '1' else '0')
        }
        val hex = BigInteger(bin, 2).toString(16)
        val paddedHex = if (hex.length % 2 == 1) "0$hex" else hex
        val bytes = ByteArray(paddedHex.length / 2) { i ->
            paddedHex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return bytes.toString(Charsets.UTF_8)
    }
}

/**
 * Port of guofei9987/blind_watermark (DWT + 4x4 DCT + SVD + random block shuffling).
 */
object BlindWatermarkEngine : OpenCV() {

    private const val D1 = 36.0
    private const val D2 = 20.0
    private const val BLOCK_SIZE = 4

    fun stringToBits(text: String): BooleanArray = BlindWatermarkCodec.stringToBits(text)

    fun bitsToString(bits: DoubleArray): String = BlindWatermarkCodec.bitsToString(bits)

    fun bitmapToBits(wm: Bitmap): BooleanArray {
        val w = wm.width
        val h = wm.height
        val pixels = IntArray(w * h)
        wm.getPixels(pixels, 0, w, 0, 0, w, h)
        return BooleanArray(pixels.size) { i ->
            val p = pixels[i]
            val lum = (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p))
            lum > 128.0
        }
    }

    fun bitsToBitmap(bits: DoubleArray, width: Int, height: Int): Bitmap {
        val pixels = IntArray(width * height) { i ->
            val v = (bits.getOrElse(i) { 0.0 }.coerceIn(0.0, 1.0) * 255.0).toInt()
            Color.argb(255, v, v, v)
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    suspend fun embedText(
        input: Bitmap,
        text: String,
        passwordImg: Int = 1,
        passwordWm: Int = 1
    ): Bitmap = embedBits(
        input = input,
        wmBits = stringToBits(text),
        passwordImg = passwordImg,
        passwordWm = passwordWm
    )

    suspend fun embedImage(
        input: Bitmap,
        watermark: Bitmap,
        passwordImg: Int = 1,
        passwordWm: Int = 1
    ): Bitmap {
        val caH = (input.height + 1) / 2
        val caW = (input.width + 1) / 2
        val blockNum = (caH / BLOCK_SIZE) * (caW / BLOCK_SIZE)
        val maxPixels = (blockNum - 1).coerceAtLeast(1)
        val curPixels = watermark.width.toLong() * watermark.height.toLong()
        val needsScale = curPixels > maxPixels || watermark.width > 64 || watermark.height > 64
        val scaledWm = if (needsScale) {
            val capPixels = minOf(maxPixels.toDouble() * 0.75, 64.0 * 64.0).coerceAtLeast(1.0)
            val scale = kotlin.math.sqrt(capPixels / curPixels.coerceAtLeast(1L).toDouble()).coerceAtMost(1.0)
            val targetW = (watermark.width * scale).toInt().coerceAtLeast(1)
            val targetH = (watermark.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(watermark, targetW, targetH, true)
        } else {
            watermark
        }
        return try {
            embedBits(
                input = input,
                wmBits = bitmapToBits(scaledWm),
                passwordImg = passwordImg,
                passwordWm = passwordWm
            )
        } finally {
            if (scaledWm !== watermark) scaledWm.recycle()
        }
    }

    suspend fun extractText(
        input: Bitmap,
        bitLength: Int,
        passwordImg: Int = 1,
        passwordWm: Int = 1
    ): String {
        val bits = extractBits(
            input = input,
            wmSize = bitLength,
            passwordImg = passwordImg,
            passwordWm = passwordWm,
            useKmeans = true
        )
        return bitsToString(bits)
    }

    suspend fun extractImage(
        input: Bitmap,
        width: Int,
        height: Int,
        passwordImg: Int = 1,
        passwordWm: Int = 1
    ): Bitmap {
        val bits = extractBits(
            input = input,
            wmSize = width * height,
            passwordImg = passwordImg,
            passwordWm = passwordWm,
            useKmeans = false
        )
        return bitsToBitmap(bits, width, height)
    }

    suspend fun embedBits(
        input: Bitmap,
        wmBits: BooleanArray,
        passwordImg: Int = 1,
        passwordWm: Int = 1
    ): Bitmap = coroutineScope {
        ensureActive()
        if (wmBits.isEmpty()) return@coroutineScope input
        val encryptedWm = wmBits.copyOf()
        NumpyRandomState(passwordWm.toLong()).shuffle(encryptedWm)

        val src = input.toMat()
        val bgr = Mat()
        val yuv = Mat()
        val padded = Mat()
        val outBgr = Mat()
        val outRgba = Mat()
        val channels = ArrayList<Mat>(3)
        val rgbaChannels = ArrayList<Mat>(4)
        try {
            val origW = src.cols()
            val origH = src.rows()
            val preserveAlpha = src.channels() == 4
            if (preserveAlpha) Core.split(src, rgbaChannels)
            Imgproc.cvtColor(src, bgr, Imgproc.COLOR_RGBA2BGR)
            bgr.convertTo(bgr, CvType.CV_32F)
            Imgproc.cvtColor(bgr, yuv, Imgproc.COLOR_BGR2YUV)

            val padH = origH % 2
            val padW = origW % 2
            Core.copyMakeBorder(yuv, padded, 0, padH, 0, padW, Core.BORDER_CONSTANT, Scalar(0.0, 0.0, 0.0))

            Core.split(padded, channels)
            val caH = padded.rows() / 2
            val caW = padded.cols() / 2
            val blocksY = caH / BLOCK_SIZE
            val blocksX = caW / BLOCK_SIZE
            val blockNum = blocksY * blocksX
            require(encryptedWm.size < blockNum) {
                "Watermark too large (${encryptedWm.size} bits) for image capacity ($blockNum blocks)"
            }

            val shufflers = NumpyRandomState(passwordImg.toLong()).randomArgsortRows(blockNum, 16)
            val mergedChannels = ArrayList<Mat>(3)

            val blockMat = Mat(BLOCK_SIZE, BLOCK_SIZE, CvType.CV_32F)
            val dctMat = Mat(BLOCK_SIZE, BLOCK_SIZE, CvType.CV_32F)
            val shufMat = Mat(BLOCK_SIZE, BLOCK_SIZE, CvType.CV_32F)
            val wMat = Mat()
            val uMat = Mat()
            val vtMat = Mat()
            val diagMat = Mat.zeros(BLOCK_SIZE, BLOCK_SIZE, CvType.CV_32F)
            val tmpMul = Mat()
            val recMat = Mat()
            val idctMat = Mat()

            try {
                for (ch in 0 until 3) {
                    ensureActive()
                    val fullData = FloatArray(padded.rows() * padded.cols())
                    channels[ch].get(0, 0, fullData)
                    val (ca, chh, cvv, cdd) = dwt2Haar(fullData, padded.rows(), padded.cols())

                    val buf16 = FloatArray(16)
                    val shuf16 = FloatArray(16)
                    val sArr = FloatArray(4)

                    for (bIdx in 0 until blockNum) {
                        if ((bIdx and 0xFF) == 0) ensureActive()
                        val by = bIdx / blocksX
                        val bx = bIdx % blocksX
                        val wmBit = if (encryptedWm[bIdx % encryptedWm.size]) 1.0 else 0.0
                        val shuf = shufflers[bIdx]

                        for (r in 0 until BLOCK_SIZE) {
                            val rowOff = (by * BLOCK_SIZE + r) * caW + bx * BLOCK_SIZE
                            System.arraycopy(ca, rowOff, buf16, r * BLOCK_SIZE, BLOCK_SIZE)
                        }
                        blockMat.put(0, 0, buf16)
                        Core.dct(blockMat, dctMat)
                        dctMat.get(0, 0, buf16)
                        for (k in 0 until 16) shuf16[k] = buf16[shuf[k]]
                        shufMat.put(0, 0, shuf16)

                        Core.SVDecomp(shufMat, wMat, uMat, vtMat)
                        wMat.get(0, 0, sArr)
                        sArr[0] = ((floor(sArr[0] / D1) + 0.25 + 0.5 * wmBit) * D1).toFloat()
                        sArr[1] = ((floor(sArr[1] / D2) + 0.25 + 0.5 * wmBit) * D2).toFloat()

                        diagMat.setTo(Scalar(0.0))
                        for (k in 0 until 4) diagMat.put(k, k, sArr[k].toDouble())
                        Core.gemm(uMat, diagMat, 1.0, Mat(), 0.0, tmpMul)
                        Core.gemm(tmpMul, vtMat, 1.0, Mat(), 0.0, recMat)

                        recMat.get(0, 0, shuf16)
                        for (k in 0 until 16) buf16[shuf[k]] = shuf16[k]
                        shufMat.put(0, 0, buf16)
                        Core.idct(shufMat, idctMat)
                        idctMat.get(0, 0, buf16)

                        for (r in 0 until BLOCK_SIZE) {
                            val rowOff = (by * BLOCK_SIZE + r) * caW + bx * BLOCK_SIZE
                            System.arraycopy(buf16, r * BLOCK_SIZE, ca, rowOff, BLOCK_SIZE)
                        }
                    }

                    val recChannel = idwt2Haar(ca, chh, cvv, cdd, caH, caW)
                    val outCh = Mat(padded.rows(), padded.cols(), CvType.CV_32F)
                    outCh.put(0, 0, recChannel)
                    mergedChannels.add(outCh)
                }

                val mergedYuv = Mat()
                Core.merge(mergedChannels, mergedYuv)
                val croppedYuv = mergedYuv.submat(0, origH, 0, origW)
                Imgproc.cvtColor(croppedYuv, outBgr, Imgproc.COLOR_YUV2BGR)
                outBgr.convertTo(outBgr, CvType.CV_8UC3)
                Imgproc.cvtColor(outBgr, outRgba, Imgproc.COLOR_BGR2RGBA)
                if (preserveAlpha && rgbaChannels.size == 4) {
                    val outChs = ArrayList<Mat>(4)
                    Core.split(outRgba, outChs)
                    outChs[3].release()
                    outChs[3] = rgbaChannels[3]
                    Core.merge(outChs, outRgba)
                    outChs[0].release()
                    outChs[1].release()
                    outChs[2].release()
                }
                mergedYuv.release()
                croppedYuv.release()
                mergedChannels.forEach(Mat::release)
                outRgba.toBitmap()
            } finally {
                blockMat.release()
                dctMat.release()
                shufMat.release()
                wMat.release()
                uMat.release()
                vtMat.release()
                diagMat.release()
                tmpMul.release()
                recMat.release()
                idctMat.release()
            }
        } finally {
            src.release()
            bgr.release()
            yuv.release()
            padded.release()
            outBgr.release()
            outRgba.release()
            channels.forEach(Mat::release)
            rgbaChannels.forEach(Mat::release)
        }
    }

    suspend fun extractBits(
        input: Bitmap,
        wmSize: Int,
        passwordImg: Int = 1,
        passwordWm: Int = 1,
        useKmeans: Boolean = true
    ): DoubleArray = coroutineScope {
        ensureActive()
        val src = input.toMat()
        val bgr = Mat()
        val yuv = Mat()
        val padded = Mat()
        val channels = ArrayList<Mat>(3)
        try {
            Imgproc.cvtColor(src, bgr, Imgproc.COLOR_RGBA2BGR)
            bgr.convertTo(bgr, CvType.CV_32F)
            Imgproc.cvtColor(bgr, yuv, Imgproc.COLOR_BGR2YUV)
            val padH = src.rows() % 2
            val padW = src.cols() % 2
            Core.copyMakeBorder(yuv, padded, 0, padH, 0, padW, Core.BORDER_CONSTANT, Scalar(0.0, 0.0, 0.0))
            Core.split(padded, channels)

            val caH = padded.rows() / 2
            val caW = padded.cols() / 2
            val blocksY = caH / BLOCK_SIZE
            val blocksX = caW / BLOCK_SIZE
            val blockNum = blocksY * blocksX
            require(wmSize in 1 until blockNum) {
                "Requested watermark size ($wmSize bits) exceeds image capacity ($blockNum blocks)"
            }
            val shufflers = NumpyRandomState(passwordImg.toLong()).randomArgsortRows(blockNum, 16)

            val wmBlockBit = Array(3) { DoubleArray(blockNum) }
            val blockMat = Mat(BLOCK_SIZE, BLOCK_SIZE, CvType.CV_32F)
            val dctMat = Mat(BLOCK_SIZE, BLOCK_SIZE, CvType.CV_32F)
            val shufMat = Mat(BLOCK_SIZE, BLOCK_SIZE, CvType.CV_32F)
            val wMat = Mat()
            val uMat = Mat()
            val vtMat = Mat()

            try {
                for (ch in 0 until 3) {
                    ensureActive()
                    val fullData = FloatArray(padded.rows() * padded.cols())
                    channels[ch].get(0, 0, fullData)
                    val (ca, _, _, _) = dwt2Haar(fullData, padded.rows(), padded.cols())

                    val buf16 = FloatArray(16)
                    val shuf16 = FloatArray(16)
                    val sArr = FloatArray(4)

                    for (bIdx in 0 until blockNum) {
                        if ((bIdx and 0xFF) == 0) ensureActive()
                        val by = bIdx / blocksX
                        val bx = bIdx % blocksX
                        val shuf = shufflers[bIdx]

                        for (r in 0 until BLOCK_SIZE) {
                            val rowOff = (by * BLOCK_SIZE + r) * caW + bx * BLOCK_SIZE
                            System.arraycopy(ca, rowOff, buf16, r * BLOCK_SIZE, BLOCK_SIZE)
                        }
                        blockMat.put(0, 0, buf16)
                        Core.dct(blockMat, dctMat)
                        dctMat.get(0, 0, buf16)
                        for (k in 0 until 16) shuf16[k] = buf16[shuf[k]]
                        shufMat.put(0, 0, shuf16)

                        Core.SVDecomp(shufMat, wMat, uMat, vtMat)
                        wMat.get(0, 0, sArr)
                        val w1 = if ((sArr[0] % D1) > D1 / 2.0) 1.0 else 0.0
                        val w2 = if ((sArr[1] % D2) > D2 / 2.0) 1.0 else 0.0
                        wmBlockBit[ch][bIdx] = (w1 * 3.0 + w2) / 4.0
                    }
                }
            } finally {
                blockMat.release()
                dctMat.release()
                shufMat.release()
                wMat.release()
                uMat.release()
                vtMat.release()
            }

            val wmAvg = DoubleArray(wmSize)
            for (i in 0 until wmSize) {
                var sum = 0.0
                var count = 0
                for (ch in 0 until 3) {
                    var idx = i
                    while (idx < blockNum) {
                        sum += wmBlockBit[ch][idx]
                        count++
                        idx += wmSize
                    }
                }
                wmAvg[i] = if (count > 0) sum / count else 0.0
            }

            val processed = if (useKmeans) oneDimKmeans(wmAvg) else wmAvg
            val wmIndex = IntArray(wmSize) { it }
            NumpyRandomState(passwordWm.toLong()).shuffle(wmIndex)
            val decrypted = DoubleArray(wmSize)
            for (i in 0 until wmSize) {
                decrypted[wmIndex[i]] = processed[i]
            }
            decrypted
        } finally {
            src.release()
            bgr.release()
            yuv.release()
            padded.release()
            channels.forEach(Mat::release)
        }
    }

    private fun oneDimKmeans(inputs: DoubleArray): DoubleArray {
        if (inputs.isEmpty()) return inputs
        var c0 = inputs.min()
        var c1 = inputs.max()
        var threshold = 0.0
        val tol = 1e-6
        for (iter in 0 until 300) {
            threshold = (c0 + c1) / 2.0
            var s0 = 0.0
            var n0 = 0
            var s1 = 0.0
            var n1 = 0
            for (v in inputs) {
                if (v > threshold) {
                    s1 += v
                    n1++
                } else {
                    s0 += v
                    n0++
                }
            }
            c0 = if (n0 > 0) s0 / n0 else c0
            c1 = if (n1 > 0) s1 / n1 else c1
            val newT = (c0 + c1) / 2.0
            if (abs(newT - threshold) < tol) {
                threshold = newT
                break
            }
        }
        return DoubleArray(inputs.size) { if (inputs[it] > threshold) 1.0 else 0.0 }
    }

    private data class Dwt2Result(
        val ca: FloatArray,
        val ch: FloatArray,
        val cv: FloatArray,
        val cd: FloatArray
    )

    private fun dwt2Haar(data: FloatArray, rows: Int, cols: Int): Dwt2Result {
        val caH = rows / 2
        val caW = cols / 2
        val n = caH * caW
        val ca = FloatArray(n)
        val ch = FloatArray(n)
        val cv = FloatArray(n)
        val cd = FloatArray(n)
        for (y in 0 until caH) {
            val r0 = (2 * y) * cols
            val r1 = (2 * y + 1) * cols
            val outOff = y * caW
            for (x in 0 until caW) {
                val x2 = 2 * x
                val a = data[r0 + x2]
                val b = data[r0 + x2 + 1]
                val c = data[r1 + x2]
                val d = data[r1 + x2 + 1]
                ca[outOff + x] = (a + b + c + d) * 0.5f
                ch[outOff + x] = (a + b - c - d) * 0.5f
                cv[outOff + x] = (a - b + c - d) * 0.5f
                cd[outOff + x] = (a - b - c + d) * 0.5f
            }
        }
        return Dwt2Result(ca, ch, cv, cd)
    }

    private fun idwt2Haar(
        ca: FloatArray,
        ch: FloatArray,
        cv: FloatArray,
        cd: FloatArray,
        caH: Int,
        caW: Int
    ): FloatArray {
        val cols = caW * 2
        val out = FloatArray(caH * 2 * cols)
        for (y in 0 until caH) {
            val r0 = (2 * y) * cols
            val r1 = (2 * y + 1) * cols
            val inOff = y * caW
            for (x in 0 until caW) {
                val i = inOff + x
                val x2 = 2 * x
                val a = ca[i]
                val h = ch[i]
                val v = cv[i]
                val d = cd[i]
                out[r0 + x2] = (a + h + v + d) * 0.5f
                out[r0 + x2 + 1] = (a + h - v - d) * 0.5f
                out[r1 + x2] = (a - h + v - d) * 0.5f
                out[r1 + x2 + 1] = (a - h - v + d) * 0.5f
            }
        }
        return out
    }
}
