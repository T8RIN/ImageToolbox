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

package com.t8rin.imagetoolbox.core.data.image.utils.compressor

import android.graphics.Bitmap
import android.os.Build
import com.t8rin.imagetoolbox.core.data.utils.compress
import com.t8rin.imagetoolbox.core.data.utils.createCompatibleBitmap
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.zip.InflaterInputStream

fun Bitmap.colorProfile(): ByteArray? {
    val png = colorSamplePng() ?: return null
    val profile = png.pngChunks().firstOrNull { it.type == ICCP } ?: return null
    val separator = (profile.start + 8 until profile.end - 4).first { png[it] == 0.toByte() }
    val compressed = separator + 2
    return InflaterInputStream(png.inputStream(compressed, profile.end - 4 - compressed)).use {
        it.readBytes()
    }
}

internal fun ByteArray.withPngColorProfile(source: Bitmap): ByteArray {
    val png = source.colorSamplePng() ?: return this
    val color = png.pngChunks().filter { it.type in PNG_COLOR_CHUNKS }.toList()
    if (color.isEmpty()) return this
    return ByteArrayOutputStream(size + color.sumOf { it.end - it.start }).use { out ->
        out.write(this, 0, 8)
        pngChunks().forEach { chunk ->
            if (chunk.type !in PNG_COLOR_CHUNKS) out.write(
                this,
                chunk.start,
                chunk.end - chunk.start
            )
            if (chunk.type == IHDR) color.forEach { out.write(png, it.start, it.end - it.start) }
        }
        out.toByteArray()
    }
}

private fun Bitmap.colorSamplePng(): ByteArray? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || colorSpace?.isSrgb != false) return null

    val sample = createCompatibleBitmap(1, 1)
    return try {
        sample.compress(Bitmap.CompressFormat.PNG, 100)
    } finally {
        sample.recycle()
    }
}

internal fun ByteArray.withJpegColorProfile(profile: ByteArray?): ByteArray {
    if (profile == null) return this
    require(profile.size <= 65_519)
    val header = "ICC_PROFILE\u0000".encodeToByteArray()
    return ByteArrayOutputStream(size + profile.size + 18).use { out ->
        out.write(this, 0, 2)
        val length = 2 + header.size + 2 + profile.size
        out.write(0xff)
        out.write(0xe2)
        out.write(length ushr 8)
        out.write(length)
        out.write(header)
        out.write(1)
        out.write(1)
        out.write(profile)
        out.write(this, 2, size - 2)
        out.toByteArray()
    }
}

private data class PngChunk(val start: Int, val end: Int, val type: Int)

private fun ByteArray.pngChunks() = sequence {
    val buffer = ByteBuffer.wrap(this@pngChunks)
    var start = 8
    while (size - start >= 12) {
        val length = buffer.getInt(start)
        if (length !in 0..size - start - 12) break
        val end = start + length + 12
        yield(PngChunk(start, end, buffer.getInt(start + 4)))
        start = end
    }
}

private const val IHDR = 0x49484452
private const val ICCP = 0x69434350
private val PNG_COLOR_CHUNKS = setOf(ICCP, 0x73524742, 0x63494350, 0x67414d41, 0x6348524d)