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

@file:Suppress("UsePropertyAccessSyntax")

package com.t8rin.imagetoolbox.feature.video_tools.data.frames

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Paint
import android.graphics.Rect
import android.media.Image
import android.media.MediaFormat
import android.os.Build
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

internal fun Bitmap.writeYuv(image: Image, background: Int) {
    val [luma, u, v] = image.planes
    val yBuffer = luma.buffer
    val uBuffer = u.buffer
    val vBuffer = v.buffer
    val yPixelStride = luma.pixelStride
    val uPixelStride = u.pixelStride
    val vPixelStride = v.pixelStride
    val yRowStride = luma.rowStride
    val uRowStride = u.rowStride
    val vRowStride = v.rowStride
    val stride = width + width % 2
    val pixels = IntArray(stride * 2) { background }
    for (row in 0 until height step 2) {
        if (row + 1 == height) pixels.fill(background, stride)
        getPixels(pixels, 0, stride, 0, row, width, minOf(2, height - row))

        for (column in 0 until width step 2) {
            var red = 0
            var green = 0
            var blue = 0
            for (y in 0..1) {
                val start = (row + y) * yRowStride
                for (x in column..column + 1) {
                    val pixel = pixels[y * stride + x]
                    val color = if (Color.alpha(pixel) == 255) pixel else {
                        ColorUtils.compositeColors(pixel, background)
                    }
                    val r = Color.red(color)
                    val g = Color.green(color)
                    val b = Color.blue(color)
                    red += r
                    green += g
                    blue += b
                    val value = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                    yBuffer.put(start + x * yPixelStride, value.toByte())
                }
            }
            val cb = ((-38 * red - 74 * green + 112 * blue + 512) shr 10) + 128
            val cr = ((112 * red - 94 * green - 18 * blue + 512) shr 10) + 128
            uBuffer.put(row / 2 * uRowStride + column / 2 * uPixelStride, cb.toByte())
            vBuffer.put(row / 2 * vRowStride + column / 2 * vPixelStride, cr.toByte())
        }
    }
}

internal class FrameReader(
    format: MediaFormat,
    rotation: Int,
    width: Int,
    height: Int
) : AutoCloseable {

    private val full = format.containsKey(MediaFormat.KEY_COLOR_RANGE) &&
            format.getInteger(MediaFormat.KEY_COLOR_RANGE) == MediaFormat.COLOR_RANGE_FULL
    private val yScale = if (full) 256 else 298
    private val yOffset = if (full) 0 else 16
    private val chroma = when (
        format.takeIf { it.containsKey(MediaFormat.KEY_COLOR_STANDARD) }
            ?.getInteger(MediaFormat.KEY_COLOR_STANDARD)
    ) {
        MediaFormat.COLOR_STANDARD_BT709 -> if (full) {
            intArrayOf(403, 48, 120, 475)
        } else intArrayOf(459, 55, 136, 541)

        MediaFormat.COLOR_STANDARD_BT2020 -> if (full) {
            intArrayOf(377, 42, 146, 482)
        } else intArrayOf(430, 48, 167, 548)

        else -> if (full) intArrayOf(359, 88, 183, 454) else intArrayOf(409, 100, 208, 516)
    }

    private val toneMap = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
        format.containsKey(MediaFormat.KEY_COLOR_TRANSFER)
    ) {
        val space = when (format.getInteger(MediaFormat.KEY_COLOR_TRANSFER)) {
            MediaFormat.COLOR_TRANSFER_ST2084 -> ColorSpace.Named.BT2020_PQ
            MediaFormat.COLOR_TRANSFER_HLG -> ColorSpace.Named.BT2020_HLG
            else -> null
        }
        space?.let {
            val decode = (ColorSpace.get(it) as ColorSpace.Rgb).eotf
            val encode = (ColorSpace.get(ColorSpace.Named.BT2020) as ColorSpace.Rgb).oetf
            val peak = decode.applyAsDouble(1.0)
            IntArray(256) { code ->
                val light = decode.applyAsDouble(code / 255.0)
                val mapped = light * (1 + light / (peak * peak)) / (1 + light)
                (encode.applyAsDouble(mapped) * 255).roundToInt().coerceIn(0, 255)
            }
        }
    } else null

    private val bitmap = createBitmap(width, height)
    private val rotated = rotation % 180 != 0
    private val target = Rect(0, 0, if (rotated) height else width, if (rotated) width else height)
    private val canvas = Canvas(bitmap).apply {
        translate(width / 2f, height / 2f)
        rotate(rotation.toFloat())
        translate(-target.width() / 2f, -target.height() / 2f)
    }
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var source: Bitmap? = null
    private var pixels = IntArray(0)
    private val needsRotation = rotation != 0

    fun read(image: Image): Bitmap {
        val crop = image.cropRect
        val sample = (minOf(crop.width() / target.width(), crop.height() / target.height()) / 2)
            .coerceAtLeast(1)
        val width = crop.width() / sample
        val height = crop.height() / sample
        if (!needsRotation && toneMap == null && width == bitmap.width && height == bitmap.height) {
            readPixels(
                image = image,
                crop = crop,
                output = bitmap,
                sample = sample
            )
        } else {
            val frame = source?.takeIf { it.width == width && it.height == height }
                ?: createBitmap(width, height).also {
                    source?.recycle()
                    source = it
                }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && toneMap != null) {
                frame.setColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                readPixels(
                    image = image,
                    crop = crop,
                    output = frame,
                    sample = sample
                )
                frame.setColorSpace(ColorSpace.get(ColorSpace.Named.BT2020))
            } else readPixels(
                image = image,
                crop = crop,
                output = frame,
                sample = sample
            )
            canvas.drawBitmap(frame, null, target, paint)
        }
        return bitmap
    }

    private fun channel(value: Int): Int {
        val code = value.coerceIn(0, 255)
        return toneMap?.get(code) ?: code
    }

    private fun readPixels(image: Image, crop: Rect, output: Bitmap, sample: Int) {
        val [luma, u, v] = image.planes
        val [redV, greenU, greenV, blueU] = chroma
        val yBuffer = luma.buffer
        val uBuffer = u.buffer
        val vBuffer = v.buffer
        val yStride = luma.pixelStride
        val uStride = u.pixelStride
        val vStride = v.pixelStride
        if (pixels.size != output.width) pixels = IntArray(output.width)
        val left = crop.left + (crop.width() % sample + sample) / 2
        val top = crop.top + (crop.height() % sample + sample) / 2
        for (line in 0 until output.height) {
            val row = top + line * sample
            val yStart = row * luma.rowStride
            val uStart = row / 2 * u.rowStride
            val vStart = row / 2 * v.rowStride
            for (x in pixels.indices) {
                val column = left + x * sample
                val l = yBuffer[yStart + column * yStride].toInt() and 0xff
                val cb = (uBuffer[uStart + column / 2 * uStride].toInt() and 0xff) - 128
                val cr = (vBuffer[vStart + column / 2 * vStride].toInt() and 0xff) - 128
                val y = (l - yOffset) * yScale + 128
                val r = (y + redV * cr) shr 8
                val g = (y - greenU * cb - greenV * cr) shr 8
                val b = (y + blueU * cb) shr 8
                pixels[x] = Color.rgb(channel(r), channel(g), channel(b))
            }
            output.setPixels(pixels, 0, pixels.size, 0, line, pixels.size, 1)
        }
    }

    override fun close() {
        source?.recycle()
        bitmap.recycle()
    }
}