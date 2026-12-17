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

package com.t8rin.imagetoolbox.core.ui.widget.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.core.net.toFile
import androidx.core.net.toUri
import coil3.request.ImageRequest
import com.gemalto.jp2.JP2Decoder
import com.t8rin.djvu_coder.DJVUDecoder
import com.t8rin.exif.ExifInterface
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.tiff_coder.TiffCoder
import com.t8rin.tiff_coder.coil.tiffPage
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.beyka.tiffbitmapfactory.Orientation
import java.io.File

internal class PagerRegionDecoder(
    val width: Int,
    val height: Int,
    val rotation: Int = 0,
    val flipped: Boolean = false,
    val previewSample: Int = 1,
    val largeJpeg: Boolean = false,
    val decode: (Rect, Int) -> Bitmap?
) {
    val rotated = rotation == 90 || rotation == 270
}

internal inline fun <T> Uri.withPagerFile(block: (File) -> T): T? {
    if (scheme == "file") return block(toFile())

    val descriptor = runCatching {
        appContext.contentResolver.openFileDescriptor(this, "r")
    }.getOrNull() ?: return null
    return descriptor.use {
        if (it.statSize <= 0) return null

        // Native codecs reopen this path, so keep the descriptor alive through the last read.
        val file = File("/proc/self/fd/${it.fd}")
        if (file.canRead()) block(file) else null
    }
}

internal suspend fun withPagerDecoder(
    model: Any,
    block: suspend (PagerRegionDecoder) -> Unit
) {
    val uri = when (model) {
        is Uri -> model
        is String -> model.toUri()
        is ImageRequest -> {
            val file = model.data as? File ?: return
            tiffDecoder(file, model.tiffPage)?.let { block(it) }
            return
        }

        else -> return
    }

    val resolver = appContext.contentResolver
    val jpeg: Boolean
    val decoder = resolver.openInputStream(uri)?.buffered()?.use { input ->
        val header = ByteArray(12)
        input.mark(header.size)
        if (input.read(header) != header.size) return
        input.reset()
        jpeg = header[0] == 0xff.toByte() && header[1] == 0xd8.toByte()

        val extension = when {
            header.decodeToString(0, 8) == "AT&TFORM" -> ".djvu"
            header.decodeToString(0, 2) in listOf("II", "MM") -> ".tiff"
            JP2Decoder.isJPEG2000(header) -> ".jp2"
            else -> null
        }
        if (extension != null) {
            fun open(file: File) = when (extension) {
                ".jp2" -> jp2Decoder(file)
                ".djvu" -> djvuDecoder(file)
                else -> tiffDecoder(file, 0)
            }

            uri.withPagerFile { file ->
                open(file)?.let { block(it) }
                return
            }

            val file = File.createTempFile("region", extension, appContext.cacheDir)
            try {
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val size = input.read(buffer)
                        if (size < 0) break
                        output.write(buffer, 0, size)
                    }
                }
                open(file)?.let { block(it) }
            } finally {
                file.delete()
            }
            return
        }

        // A stream makes Android copy the entire encoded image before the first region.
        val fileDecoder = runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                if (descriptor.statSize <= 0) return@use null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    BitmapRegionDecoder.newInstance(descriptor)
                } else {
                    @Suppress("DEPRECATION")
                    BitmapRegionDecoder.newInstance(descriptor.fileDescriptor, false)
                }
            }
        }.getOrNull()
        fileDecoder ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BitmapRegionDecoder.newInstance(input)
        } else {
            @Suppress("DEPRECATION")
            BitmapRegionDecoder.newInstance(input, false)
        }
    } ?: return

    try {
        val exif = resolver.openInputStream(uri)?.use { ExifInterface(it) }
        val source = PagerRegionDecoder(
            width = decoder.width,
            height = decoder.height,
            rotation = exif?.rotationDegrees ?: 0,
            flipped = exif?.isFlipped == true,
            largeJpeg = jpeg && decoder.width.toLong() * decoder.height > 64_000_000
        ) { region, sample ->
            decoder.decodeRegion(region, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        block(source)
    } finally {
        decoder.recycle()
    }
}

private fun jp2Decoder(file: File): PagerRegionDecoder? {
    val decoder = JP2Decoder(file.path)
    val header = decoder.readHeader() ?: return null
    return PagerRegionDecoder(header.width, header.height) { region, sample ->
        val reduce = sample.countTrailingZeroBits()
        if (reduce >= header.numResolutions) null
        else decoder.setSkipResolutions(reduce).decodeRegion(region)
    }
}

private fun djvuDecoder(file: File): PagerRegionDecoder? {
    val decoder = DJVUDecoder(file)
    val size = decoder.pageSize(0) ?: return null
    // Coil renders DjVu at one third of the page dimensions before scaling to the target.
    return PagerRegionDecoder(size.width, size.height, previewSample = 3) { region, sample ->
        decoder.decodeRegion(0, region, sample)
    }
}

private fun tiffDecoder(file: File, page: Int): PagerRegionDecoder? {
    val options = TiffCoder.readBounds(file, page) ?: return null
    val orientation = options.outImageOrientation
    val rotation = when {
        orientation == Orientation.RIGHT_TOP || orientation == Orientation.RIGHT_BOT -> 90
        orientation == Orientation.BOT_RIGHT || orientation == Orientation.BOT_LEFT -> 180
        orientation == Orientation.LEFT_TOP || orientation == Orientation.LEFT_BOT -> 270
        else -> 0
    }
    val rotated = rotation == 90 || rotation == 270
    return PagerRegionDecoder(
        width = if (rotated) options.outHeight else options.outWidth,
        height = if (rotated) options.outWidth else options.outHeight,
        rotation = rotation,
        flipped = orientation in setOf(
            Orientation.TOP_RIGHT, Orientation.BOT_LEFT, Orientation.LEFT_TOP, Orientation.RIGHT_BOT
        ),
        decode = TiffCoder.regionDecoder(file, options) ?: return null
    )
}