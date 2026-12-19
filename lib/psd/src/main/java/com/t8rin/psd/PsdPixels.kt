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

package com.t8rin.psd

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.os.Build
import android.util.Half
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream
import kotlin.math.pow
import kotlin.math.roundToInt

internal class PsdPixels(
    val width: Int,
    val height: Int,
    private val depth: Int,
    private val mode: Int,
    private val colors: Int,
    private val alpha: Boolean,
    private val palette: ByteArray?,
    private val transparentIndex: Int,
    private val profile: ByteArray?
) {
    private val wide = depth > 8 && Build.VERSION.SDK_INT >= 26
    private val stride = if (wide) 8 else 4
    private val buffer: ByteBuffer
    private val black: ByteArray?
    private var mask: ByteArray? = null

    init {
        val size = width.toLong() * height * stride
        require(size <= 256L * 1024 * 1024)
        buffer = ByteBuffer.allocate(size.toInt()).order(ByteOrder.nativeOrder())
        black = if (mode == PsdReader.CMYK) ByteArray(width * height) else null
    }

    fun write(id: Int, y: Int, row: FloatArray) {
        val channel = if (id == colors) 3 else id
        val start = y * width
        if (id == 3 && black != null) {
            for (x in row.indices) black[start + x] = row[x].toByteValue()
        } else if (wide && Build.VERSION.SDK_INT >= 26) {
            for (x in row.indices) {
                buffer.putShort((start + x) * 8 + channel * 2, Half.toHalf(row[x]))
            }
        } else {
            val bytes = buffer.array()
            for (x in row.indices) bytes[(start + x) * 4 + channel] = row[x].toByteValue()
        }
    }

    fun applyMask(source: PsdPixels, left: Int, top: Int, default: Int, inverted: Boolean) {
        mask = ByteArray(width * height) { index ->
            val x = index % width - left
            val y = index / width - top
            val value = if (x in 0 until source.width && y in 0 until source.height) {
                source.sample((y * source.width + x) * source.stride, 0)
            } else default / 255f
            (if (inverted) 1f - value else value).toByteValue()
        }
    }

    fun bitmap(requested: Bitmap.Config, merged: Boolean): Bitmap {
        val config = if (wide && Build.VERSION.SDK_INT >= 26) {
            Bitmap.Config.RGBA_F16
        } else Bitmap.Config.ARGB_8888
        val data = buffer.array()
        val mask = mask
        val opaqueRgb = mode == PsdReader.RGB && !alpha && !wide && mask == null
        for (y in 0 until height) {
            if (Thread.interrupted()) throw InterruptedException()
            for (index in y * width until (y + 1) * width) {
                val offset = index * stride
                if (opaqueRgb) {
                    data[offset + 3] = -1
                    continue
                }
                var a = when {
                    palette != null && data.byte(offset) == transparentIndex -> 0f
                    alpha -> sample(offset, 3).coerceIn(0f, 1f)
                    else -> 1f
                }
                if (mask != null) a *= mask.byte(index) / 255f
                var r = sample(offset, 0)
                var g = if (colors > 1) sample(offset, 1) else r
                var b = if (colors > 1) sample(offset, 2) else r
                when {
                    palette != null -> {
                        val entry = data.byte(offset)
                        r = palette.byte(entry) / 255f
                        g = palette.byte(entry + 256) / 255f
                        b = palette.byte(entry + 512) / 255f
                    }

                    black != null -> {
                        val k = black.byte(index) / 255f
                        r *= k
                        g *= k
                        b *= k
                    }

                    mode == PsdReader.LAB -> {
                        // Photoshop Lab uses the D50 reference white.
                        val fy = (r * 100 + 16) / 116
                        val x = 0.96422f * lab(fy + (g * 255 - 128) / 500)
                        val yValue = lab(fy)
                        val z = 0.82521f * lab(fy - (b * 255 - 128) / 200)
                        r = srgb(3.133856f * x - 1.616867f * yValue - 0.490615f * z)
                        g = srgb(-0.978769f * x + 1.916142f * yValue + 0.033454f * z)
                        b = srgb(0.071945f * x - 0.228991f * yValue + 1.405243f * z)
                    }
                }
                if (merged && alpha && mode == PsdReader.RGB && a < 1f) {
                    // Photoshop stores merged RGB against white. Android expects premultiplied RGB.
                    r = (r + a - 1).coerceAtLeast(0f)
                    g = (g + a - 1).coerceAtLeast(0f)
                    b = (b + a - 1).coerceAtLeast(0f)
                } else if (a != 1f) {
                    r *= a
                    g *= a
                    b *= a
                }
                if (wide && Build.VERSION.SDK_INT >= 26) {
                    buffer.putShort(offset, Half.toHalf(r))
                    buffer.putShort(offset + 2, Half.toHalf(g))
                    buffer.putShort(offset + 4, Half.toHalf(b))
                    buffer.putShort(offset + 6, Half.toHalf(a))
                } else {
                    data[offset] = r.toByteValue()
                    data[offset + 1] = g.toByteValue()
                    data[offset + 2] = b.toByteValue()
                    data[offset + 3] = a.toByteValue()
                }
            }
        }
        val bitmap = if (Build.VERSION.SDK_INT >= 26) {
            val space = if (mode == PsdReader.RGB || palette != null) {
                profile?.let(::readColorSpace)
            } else null
            val default =
                if (depth == 32) ColorSpace.Named.LINEAR_EXTENDED_SRGB else ColorSpace.Named.SRGB
            Bitmap.createBitmap(width, height, config, true, space ?: ColorSpace.get(default))
        } else Bitmap.createBitmap(width, height, config)
        bitmap.copyPixelsFromBuffer(buffer)
        if (!wide && requested == Bitmap.Config.RGB_565 && mask == null && !alpha && transparentIndex < 0) {
            return bitmap.copy(requested, false).also { bitmap.recycle() }
        }
        return bitmap
    }

    private fun sample(offset: Int, channel: Int): Float =
        if (wide && Build.VERSION.SDK_INT >= 26) Half.toFloat(buffer.getShort(offset + channel * 2))
        else buffer.array().byte(offset + channel) / 255f

    private fun ByteArray.byte(index: Int) = this[index].toInt() and 255

    private fun Float.toByteValue() = (coerceIn(0f, 1f) * 255).roundToInt().toByte()

    private fun lab(t: Float) = if (t > 6f / 29) t * t * t else (116 * t - 16) / 903.3f

    private fun srgb(t: Float) =
        if (t <= 0.0031308f) 12.92f * t else 1.055f * t.pow(1f / 2.4f) - 0.055f

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun readColorSpace(iccProfile: ByteArray): ColorSpace? = runCatching {
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val plain = try {
            ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                .toByteArray()
        } finally {
            bitmap.recycle()
        }
        val payload = ByteArrayOutputStream().apply {
            write(byteArrayOf(73, 67, 67, 0, 0))
            DeflaterOutputStream(this).use { it.write(iccProfile) }
        }.toByteArray()
        val type = "iCCP".encodeToByteArray()
        val crc = CRC32().apply { update(type); update(payload) }
        val png = ByteArrayOutputStream().also { bytes ->
            DataOutputStream(bytes).use { stream ->
                stream.write(plain, 0, 33)
                stream.writeInt(payload.size)
                stream.write(type)
                stream.write(payload)
                stream.writeInt(crc.value.toInt())
                stream.write(plain, 33, plain.size - 33)
            }
        }.toByteArray()
        val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(png, 0, png.size, info)
        info.outColorSpace
    }.getOrNull()
}