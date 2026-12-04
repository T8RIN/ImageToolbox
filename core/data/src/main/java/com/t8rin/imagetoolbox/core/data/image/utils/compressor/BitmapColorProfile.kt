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

internal fun ByteArray.withPngColorInfo(source: Bitmap): ByteArray {
    val png = source.gainmapSample(Bitmap.CompressFormat.PNG) ?: source.colorSamplePng()
    ?: return this
    val chunks = png.pngChunks().filter { it.type in PNG_COLOR_INFO_CHUNKS }.toList()
    if (chunks.isEmpty()) return this
    return ByteArrayOutputStream(size + chunks.sumOf { it.end - it.start }).use { out ->
        out.write(this, 0, 8)
        pngChunks().forEach { chunk ->
            if (chunk.type !in PNG_COLOR_INFO_CHUNKS) out.write(
                this,
                chunk.start,
                chunk.end - chunk.start
            )
            if (chunk.type == IHDR) chunks.forEach { out.write(png, it.start, it.end - it.start) }
        }
        out.toByteArray()
    }
}

private fun Bitmap.colorSamplePng(): ByteArray? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || colorSpace?.isSrgb != false) return null
    return encodeSample(Bitmap.CompressFormat.PNG)
}

internal fun Bitmap.gainmapSample(format: Bitmap.CompressFormat): ByteArray? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || !hasGainmap()) return null
    return encodeSample(format, includeGainmap = true).takeIf { it.isNotEmpty() }
}

private fun Bitmap.encodeSample(
    format: Bitmap.CompressFormat,
    includeGainmap: Boolean = false
): ByteArray {
    val sample = createCompatibleBitmap(1, 1)
    return try {
        if (includeGainmap && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Only the auxiliary image and its metadata are taken from the encoded sample.
            sample.gainmap = gainmap
        }
        sample.compress(format, 100)
    } finally {
        sample.recycle()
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
private const val GMAP = 0x676D4150
private const val GDAT = 0x67644154
private val PNG_COLOR_INFO_CHUNKS = setOf(
    ICCP, 0x73524742, 0x63494350, 0x67414d41, 0x6348524d, GMAP, GDAT
)