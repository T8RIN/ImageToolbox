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

package com.t8rin.crop.advanced.task

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import androidx.core.net.toUri
import com.t8rin.crop.advanced.callback.BitmapCropCallback
import com.t8rin.crop.advanced.model.CropParameters
import com.t8rin.crop.advanced.model.ImageState
import com.t8rin.crop.advanced.util.BitmapLoadUtils
import com.t8rin.crop.advanced.util.ImageHeaderParser
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import com.t8rin.trickle.Crop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.roundToInt

internal class BitmapCropTask(
    private val viewBitmap: Bitmap?,
    private val imageState: ImageState,
    cropParameters: CropParameters,
    private val cropCallback: BitmapCropCallback,
    private val fixedAspectRatio: Boolean
) {

    private val cancelled = AtomicBoolean()
    private val source = File(cropParameters.imageInputPath)
    private val output = File(cropParameters.imageOutputPath)
    private val exif = cropParameters.exifInfo
    private val rotation = cropParameters.sourceRotationDegrees
    private val flip = cropParameters.flipHorizontally
    private val fineAngle =
        (((imageState.currentAngle - rotation + 180f) % 360f + 360f) % 360f - 180f)
            .let { if (abs(it) < 0.01f) 0f else it }

    fun execute() {
        CoroutineScope(Dispatchers.Main).launch {
            val result = withContext(Dispatchers.IO) { runCatching { crop() } }
            if (cancelled.get()) {
                withContext(Dispatchers.IO) { output.delete() }
                cropCallback.onCropFailure(CancellationException("Crop cancelled"))
                return@launch
            }

            result.fold(
                onSuccess = { bounds ->
                    cropCallback.onBitmapCropped(
                        resultUri = output.toUri(),
                        offsetX = bounds.left,
                        offsetY = bounds.top,
                        imageWidth = bounds.width,
                        imageHeight = bounds.height
                    )
                },
                onFailure = cropCallback::onCropFailure
            )
        }
    }

    fun cancel() {
        cancelled.set(true)
    }

    private fun ensureNotCancelled() {
        if (cancelled.get()) throw CancellationException("Crop cancelled")
    }

    private fun crop(): CropBounds {
        ensureNotCancelled()
        val preview = viewBitmap ?: throw NullPointerException("ViewBitmap is null")
        if (preview.isRecycled) throw NullPointerException("ViewBitmap is recycled")
        if (imageState.currentImageRect.isEmpty) {
            throw NullPointerException("CurrentImageRect is empty")
        }

        val bounds = calculateBounds(preview)
        val shouldCrop = shouldCropGeometry(bounds)
        "Should crop: $shouldCrop".makeLog(TAG, Logger.Level.Info)
        ensureNotCancelled()
        if (!shouldCrop && rotation == 0 && !flip && exif.degrees == 0 && exif.translation == 1 &&
            ImageHeaderParser.hasPngSignature(source)
        ) {
            source.inputStream().channel.use { input ->
                output.outputStream().channel.use { destination ->
                    input.transferTo(0, input.size(), destination)
                }
            }
        } else {
            val region = decodeRegion(bounds, preview) ?: decodeImage()
            val written = try {
                ensureNotCancelled()
                writeRegion(region, bounds)
            } finally {
                region.bitmap.recycle()
            }
            if (!written) {
                ensureNotCancelled()
                throw IOException("Native bitmap crop failed")
            }
            ImageHeaderParser.copyIccProfileToPng(source.path, output.path, cancelled)
        }
        ensureNotCancelled()
        if (!output.exists()) throw IOException("Output file was not created: $output")
        return bounds
    }

    private fun calculateBounds(preview: Bitmap): CropBounds {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, options)
        val swap = exif.degrees == 90 || exif.degrees == 270
        val width = if (swap) options.outHeight else options.outWidth
        val height = if (swap) options.outWidth else options.outHeight

        val rect = imageState.cropRect
        val image = imageState.currentImageRect
        val [scaleX, scaleY] = if (fineAngle == 0f) {
            val sideways = abs(rotation) % 180 == 90
            CropBoundsCalculator.calculateScales(
                sourceWidth = if (sideways) height else width,
                sourceHeight = if (sideways) width else height,
                imageWidth = image.width(),
                imageHeight = image.height(),
                cropWidth = rect.width(),
                cropHeight = rect.height(),
                fixedAspectRatio = fixedAspectRatio
            )
        } else {
            val scale = imageState.currentScale / minOf(
                width / preview.width.toFloat(),
                height / preview.height.toFloat()
            )
            scale to scale
        }

        return CropBoundsCalculator.calculate(
            cropLeft = rect.left,
            cropTop = rect.top,
            cropWidth = rect.width(),
            cropHeight = rect.height(),
            imageLeft = image.left,
            imageTop = image.top,
            scaleX = scaleX,
            scaleY = scaleY
        )
    }

    private fun shouldCropGeometry(bounds: CropBounds): Boolean {
        val pixelError = 1 + (maxOf(bounds.width, bounds.height) / 1000f).roundToInt()
        val rect = imageState.cropRect
        val image = imageState.currentImageRect
        return abs(rect.left - image.left) > pixelError ||
                abs(rect.top - image.top) > pixelError ||
                abs(rect.bottom - image.bottom) > pixelError ||
                abs(rect.right - image.right) > pixelError ||
                fineAngle != 0f
    }

    private fun bitmapOptions() = BitmapFactory.Options().apply {
        inPreferredConfig = ColorPreservingCrop.preferredConfig(viewBitmap)
        inScaled = false
    }

    private fun decodeRegion(bounds: CropBounds, preview: Bitmap): DecodedRegion? {
        return try {
            val decoder = BitmapLoadUtils.openRegionDecoder(source.path) ?: return null
            try {
                val region = Crop.calculateSourceRegion(
                    decoder.width, decoder.height,
                    bounds.left, bounds.top, bounds.width, bounds.height,
                    fineAngle, 1f, rotation, flip, exif.degrees, exif.translation
                ) ?: return null
                val [left, top, right, bottom] = region
                val bitmap = decoder.decodeRegion(
                    Rect(left, top, right, bottom),
                    bitmapOptions()
                ) ?: return null
                if (!ColorPreservingCrop.preservesColorInfo(bitmap, preview)) {
                    bitmap.recycle()
                    return null
                }
                DecodedRegion(bitmap.ensureArgb8888(), decoder.width, decoder.height, left, top)
            } finally {
                decoder.recycle()
            }
        } catch (e: Exception) {
            e.makeLog(
                TAG,
                Logger.Level.Warn
            ) { "Region decode failed, falling back to a full decode" }
            null
        }
    }

    private fun decodeImage(): DecodedRegion {
        ensureNotCancelled()
        val bitmap = try {
            BitmapFactory.decodeFile(source.path, bitmapOptions())?.ensureArgb8888()
        } catch (e: Exception) {
            e.makeLog(TAG, Logger.Level.Error) { "Full bitmap decode failed" }
            null
        } ?: throw IOException("Native bitmap crop failed")

        return DecodedRegion(bitmap, bitmap.width, bitmap.height, 0, 0)
    }

    private fun Bitmap.ensureArgb8888(): Bitmap {
        if (config == Bitmap.Config.ARGB_8888 || ColorPreservingCrop.needsColorPreservingRender(this)) {
            return this
        }

        return try {
            copy(Bitmap.Config.ARGB_8888, false)
                ?: throw OutOfMemoryError("Unable to convert crop region to ARGB_8888")
        } finally {
            recycle()
        }
    }

    private fun writeRegion(region: DecodedRegion, bounds: CropBounds): Boolean {
        if (ColorPreservingCrop.needsColorPreservingRender(region.bitmap)) {
            val transform = Crop.calculateBitmapCropMatrix(
                region.sourceWidth, region.sourceHeight,
                region.left, region.top, bounds.left, bounds.top,
                fineAngle, 1f, rotation, flip, exif.degrees, exif.translation
            )
            ensureNotCancelled()
            return ColorPreservingCrop.write(
                source = region.bitmap,
                cropToSource = transform,
                width = bounds.width,
                height = bounds.height,
                outputPath = output.path,
                cancelled = cancelled
            )
        }

        return Crop.cropBitmapRegion(
            region.bitmap, output.path,
            region.sourceWidth, region.sourceHeight, region.left, region.top,
            bounds.left, bounds.top, bounds.width, bounds.height,
            fineAngle, 1f, rotation, flip, exif.degrees, exif.translation,
            cancelled
        )
    }

    private class DecodedRegion(
        val bitmap: Bitmap,
        val sourceWidth: Int,
        val sourceHeight: Int,
        val left: Int,
        val top: Int
    )

    private companion object {
        const val TAG = "BitmapCropTask"
    }
}