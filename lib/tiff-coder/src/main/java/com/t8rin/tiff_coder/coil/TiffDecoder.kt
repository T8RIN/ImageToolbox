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

@file:Suppress("DEPRECATION")

package com.t8rin.tiff_coder.coil

import android.graphics.Bitmap
import android.os.Build
import androidx.core.graphics.scale
import coil3.Extras
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.DecodeUtils
import coil3.decode.Decoder
import coil3.fetch.SourceFetchResult
import coil3.getExtra
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.bitmapConfig
import coil3.size.Size
import coil3.size.pxOrElse
import com.t8rin.tiff_coder.TiffCoder
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import java.io.File
import kotlin.math.roundToInt

class TiffDecoder private constructor(
    private val file: File,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult? {
        currentCoroutineContext().ensureActive()
        var bounds = TiffCoder.readBounds(file, options.tiffPage) ?: return null
        val sourceWidth = bounds.outWidth
        val sourceHeight = bounds.outHeight
        val [targetWidth, targetHeight] = targetDimensions(sourceWidth, sourceHeight)
        if (targetWidth.toLong() * targetHeight > MAX_PIXELS) return null
        if (bounds.outTileWidth > 0 && bounds.outDirectoryCount > 1 && options.size != Size.ORIGINAL) {
            val page = options.tiffPage
            val end =
                TiffCoder.pageIndices(file).firstOrNull { it > page } ?: bounds.outDirectoryCount
            for (index in page + 1 until end) {
                currentCoroutineContext().ensureActive()
                val level = TiffCoder.readBounds(file, index) ?: break
                if (level.outWidth < targetWidth || level.outHeight < targetHeight ||
                    level.outWidth >= bounds.outWidth || level.outHeight >= bounds.outHeight
                ) break
                bounds = level
            }
        }
        if (bounds.outWidth.toLong() * bounds.outHeight > MAX_PIXELS) return null
        val sampleSize = DecodeUtils.calculateInSampleSize(
            srcWidth = bounds.outWidth,
            srcHeight = bounds.outHeight,
            dstWidth = targetWidth,
            dstHeight = targetHeight,
            scale = options.scale
        )
        var bitmap = runInterruptible {
            TiffCoder.decodePage(file, bounds, sampleSize)
        } ?: return null
        currentCoroutineContext().ensureActive()
        if (bitmap.width != targetWidth || bitmap.height != targetHeight) {
            val resized = bitmap.scale(targetWidth, targetHeight)
            if (resized != bitmap) bitmap.recycle()
            bitmap = resized
        }
        val config = requestedConfig()
        if (bounds.outBitsPerSample != 16 && bitmap.config != config) {
            val converted = bitmap.copy(config, false)
            if (converted != bitmap) bitmap.recycle()
            bitmap = converted
        }
        return DecodeResult(
            image = bitmap.asImage(),
            isSampled = bitmap.width < sourceWidth || bitmap.height < sourceHeight
        )
    }

    private fun targetDimensions(sourceWidth: Int, sourceHeight: Int): Pair<Int, Int> {
        if (options.size == Size.ORIGINAL) return sourceWidth to sourceHeight
        val requestedWidth = options.size.width.pxOrElse { sourceWidth }
        val requestedHeight = options.size.height.pxOrElse { sourceHeight }
        val multiplier = when (options.scale) {
            coil3.size.Scale.FILL -> maxOf(
                requestedWidth.toDouble() / sourceWidth,
                requestedHeight.toDouble() / sourceHeight
            )

            coil3.size.Scale.FIT -> minOf(
                requestedWidth.toDouble() / sourceWidth,
                requestedHeight.toDouble() / sourceHeight
            )
        }.coerceIn(0.0, 1.0)
        return (sourceWidth * multiplier).roundToInt().coerceAtLeast(1) to
                (sourceHeight * multiplier).roundToInt().coerceAtLeast(1)
    }

    private fun requestedConfig(): Bitmap.Config {
        return options.bitmapConfig.takeIf {
            Build.VERSION.SDK_INT < 26 || it != Bitmap.Config.HARDWARE
        }?.takeIf {
            Build.VERSION.SDK_INT >= 26
        } ?: Bitmap.Config.ARGB_8888
    }

    class Factory : Decoder.Factory {
        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? {
            val file = runCatching { result.source.file().toFile() }.getOrNull() ?: return null
            return if (TiffCoder.isTiff(file)) TiffDecoder(file, options) else null
        }
    }

    private companion object {
        const val MAX_PIXELS = 100_000_000L
    }
}

fun ImageRequest.Builder.tiffPage(page: Int) = apply {
    extras[tiffPageKey] = page.coerceAtLeast(0)
}

val ImageRequest.tiffPage: Int
    get() = getExtra(tiffPageKey)

val Options.tiffPage: Int
    get() = getExtra(tiffPageKey)

val Extras.Key.Companion.tiffPage: Extras.Key<Int>
    get() = tiffPageKey

private val tiffPageKey = Extras.Key(default = 0)