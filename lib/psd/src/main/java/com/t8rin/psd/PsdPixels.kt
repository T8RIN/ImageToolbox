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
import android.graphics.Color
import android.graphics.ColorSpace
import android.os.Build
import android.util.Half
import androidx.annotation.RequiresApi
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import com.t8rin.psd.PsdColorProfile.Companion.lookup
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ShortBuffer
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
    private val data: ByteArray
    private val half: ShortArray
    private val black: ByteArray?
    private var mask: ByteArray? = null
    var isOpaque = true
        private set

    init {
        val size = width.toLong() * height * 4 * if (wide) 2 else 1
        require(size <= 256L * 1024 * 1024)
        data = ByteArray(if (wide) 0 else size.toInt())
        half = ShortArray(if (wide) size.toInt() / 2 else 0)
        black = if (mode == PsdReader.CMYK) ByteArray(width * height) else null
    }

    fun write(id: Int, y: Int, row: FloatArray) {
        val channel = if (id == colors) 3 else id
        val start = y * width
        if (id == 3 && black != null) {
            for (x in row.indices) black[start + x] = row[x].toByteValue()
        } else if (wide) {
            for (x in row.indices) {
                half[(start + x) * 4 + channel] = row[x].toHalfBits()
            }
        } else {
            for (x in row.indices) data[(start + x) * 4 + channel] = row[x].toByteValue()
        }
    }

    fun coverage(x: Int, y: Int, info: PsdLayerInfo): Int {
        val value = if (x in 0 until width && y in 0 until height) {
            sample((y * width + x) * 4, 0)
        } else info.maskDefault / 255f
        val hidden = if (info.maskInverted) value else 1f - value
        return (255 - hidden * info.maskDensity).roundToInt().coerceIn(0, 255)
    }

    fun applyMask(
        source: PsdPixels,
        left: Int,
        top: Int,
        info: PsdLayerInfo
    ) {
        mask = ByteArray(width * height) { index ->
            source.coverage(index % width - left, index / width - top, info).toByte()
        }
    }

    fun adjust(
        adjustment: PsdAdjustment,
        info: PsdLayerInfo,
        mask: PsdPixels?,
        left: Int,
        top: Int
    ) {
        fun write(index: Int, value: Int) {
            if (wide) half[index] = (value / 255f).toHalfBits() else data[index] = value.toByte()
        }
        for (y in 0 until height) {
            if (Thread.interrupted()) throw InterruptedException()
            for (x in 0 until width) {
                val amount = mask?.coverage(x - left, y - top, info) ?: 255
                if (amount == 0) continue
                val i = y * width + x
                val offset = i * 4
                fun channel(c: Int) = (sample(offset, c) * 255).roundToInt().coerceIn(0, 255)
                val input = if (black == null) {
                    val gray = channel(0)
                    Color.rgb(gray, gray, gray)
                } else Color.argb(black.byte(i), channel(0), channel(1), channel(2))
                val adjusted = when {
                    black == null || info.adjustmentKey == "selc" -> adjustment.color(input)
                    else -> adjustment.cmyk(input)
                }
                val output = if (amount == 255) adjusted else ColorUtils.blendARGB(
                    input,
                    adjusted,
                    amount / 255f
                )
                write(offset, Color.red(output))
                if (black != null) {
                    write(offset + 1, Color.green(output))
                    write(offset + 2, Color.blue(output))
                    black[i] = Color.alpha(output).toByte()
                }
            }
        }
    }

    fun bitmap(requested: Bitmap.Config, merged: Boolean): Bitmap {
        val config = if (wide) {
            Bitmap.Config.RGBA_F16
        } else Bitmap.Config.ARGB_8888
        val cmyk = if (black != null) profile?.let { PsdColorProfile(it).cmykTable() } else null
        val gray = if (mode == PsdReader.GRAYSCALE && depth != 32) {
            profile?.let { PsdColorProfile(it).grayCurve() }
        } else null
        val mask = mask
        val opaqueRgb = mode == PsdReader.RGB && !alpha && mask == null
        val opaque = if (wide) 1f.toHalfBits() else 0
        for (y in 0 until height) {
            if (Thread.interrupted()) throw InterruptedException()
            for (index in y * width until (y + 1) * width) {
                val offset = index * 4
                if (opaqueRgb) {
                    if (wide) half[offset + 3] = opaque else data[offset + 3] = -1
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

                    gray != null -> {
                        r = srgb(gray.lookup(r))
                        g = r
                        b = r
                    }

                    black != null -> {
                        val k = black.byte(index) / 255f
                        if (cmyk == null) {
                            r *= k
                            g *= k
                            b *= k
                        } else {
                            val lab = cmyk.convert(r, g, b, k)
                            r = lab[0]
                            g = lab[1]
                            b = lab[2]
                        }
                    }
                }
                if (mode == PsdReader.LAB || cmyk != null) {
                    // Photoshop Lab uses the D50 reference white.
                    val fy = (r * 100 + 16) / 116
                    val x = 0.96422f * lab(fy + (g * 255 - 128) / 500)
                    val yValue = lab(fy)
                    val z = 0.82521f * lab(fy - (b * 255 - 128) / 200)
                    r = srgb(3.133856f * x - 1.616867f * yValue - 0.490615f * z)
                    g = srgb(-0.978769f * x + 1.916142f * yValue + 0.033454f * z)
                    b = srgb(0.071945f * x - 0.228991f * yValue + 1.405243f * z)
                }
                if (merged && alpha && mode == PsdReader.RGB && a < 1f) {
                    // Photoshop stores merged RGB against white. Android expects premultiplied RGB.
                    r = (r + a - 1).coerceAtLeast(0f)
                    g = (g + a - 1).coerceAtLeast(0f)
                    b = (b + a - 1).coerceAtLeast(0f)
                } else if (a != 1f) {
                    isOpaque = false
                    r *= a
                    g *= a
                    b *= a
                }
                if (wide) {
                    half[offset] = r.toHalfBits()
                    half[offset + 1] = g.toHalfBits()
                    half[offset + 2] = b.toHalfBits()
                    half[offset + 3] = a.toHalfBits()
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
            createBitmap(width, height, config, true, space ?: ColorSpace.get(default))
        } else createBitmap(width, height, config)
        bitmap.copyPixelsFromBuffer(if (wide) ShortBuffer.wrap(half) else ByteBuffer.wrap(data))
        if (!wide && requested == Bitmap.Config.RGB_565 && mask == null && !alpha && transparentIndex < 0) {
            return bitmap.copy(requested, false).also { bitmap.recycle() }
        }
        return bitmap
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun Float.toHalfBits(): Short = Half.toHalf(this)

    private fun sample(offset: Int, channel: Int): Float =
        if (wide) half[offset + channel].let(Half::toFloat) else data.byte(offset + channel) / 255f

    private fun ByteArray.byte(index: Int) = this[index].toInt() and 255

    private fun Float.toByteValue() = (coerceIn(0f, 1f) * 255).roundToInt().toByte()

    private fun lab(t: Float) = if (t > 6f / 29) t * t * t else (116 * t - 16) / 903.3f

    private fun srgb(t: Float) =
        if (t <= 0.0031308f) 12.92f * t else 1.055f * t.pow(1f / 2.4f) - 0.055f

    @RequiresApi(Build.VERSION_CODES.O)
    private fun readColorSpace(iccProfile: ByteArray): ColorSpace? = runCatching {
        val bitmap = createBitmap(1, 1)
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