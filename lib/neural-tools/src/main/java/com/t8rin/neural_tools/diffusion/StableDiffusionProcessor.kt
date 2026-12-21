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

package com.t8rin.neural_tools.diffusion

import ai.onnxruntime.OnnxTensor
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.utils.Flavor
import com.t8rin.neural_tools.diffusion.dit.TransformerPipeline
import com.t8rin.neural_tools.imageTensor
import com.t8rin.neural_tools.openImageSession
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.writeRgbPlanes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.ceil
import kotlin.math.roundToInt

class ContentBlockedException : IllegalStateException()

object StableDiffusionProcessor {
    private const val OUTPAINT_STRENGTH = 80

    private val inference = Mutex()

    suspend fun generate(
        model: DiffusionModel,
        params: DiffusionParams,
        size: IntegerSize = DiffusionParams.DefaultSize,
        source: Bitmap? = null,
        strength: Int = DiffusionParams.DEFAULT_STRENGTH,
        threads: Int = 0,
        onProgress: (Int, Int) -> Unit
    ): Bitmap = process(model) { directory, _ ->
        require(size.width in 1..DiffusionParams.MAX_SIZE && size.height in 1..DiffusionParams.MAX_SIZE)
        val renderSize = model.renderSize(size)
        val output = createBitmap(renderSize.width, renderSize.height)
        if (source != null) {
            val scale = maxOf(
                renderSize.width.toFloat() / source.width,
                renderSize.height.toFloat() / source.height
            )
            val dx = (renderSize.width - source.width * scale) / 2
            val dy = (renderSize.height - source.height * scale) / 2
            Canvas(output).drawBitmap(
                source,
                null,
                RectF(dx, dy, renderSize.width - dx, renderSize.height - dy),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
        }
        if (model.isTransformer) {
            // Pad to the patch grid before encoding and crop it off when drawing the result.
            fun aligned(value: Int) = (value + 31) / 32 * 32
            val tile =
                DiffusionTile(0, 0, aligned(renderSize.width), aligned(renderSize.height), 0, 0)
            val pipeline = TransformerPipeline(
                directory = directory,
                model = model,
                width = tile.width,
                height = tile.height,
                threads = threads,
                onProgress = onProgress
            )
            val pixels = if (source == null) null else tile.input(output)
            tile.draw(output, pipeline.run(params, pixels, strength))
        } else {
            DiffusionPipeline(directory, model, threads, null).run(
                params = params,
                tiles = DiffusionTile.grid(renderSize, model.tileSize),
                mask = { FloatArray(it.area) { 1f } },
                pixels = if (source == null) null else { tile -> tile.input(output) },
                strength = if (source == null) null else strength,
                onProgress = onProgress,
                onResult = { tile, rgb -> tile.draw(output, rgb) }
            )
        }
        if (renderSize == size) output else output.scale(size.width, size.height)
            .also { output.recycle() }
    }

    suspend fun outpaint(
        model: DiffusionModel,
        params: DiffusionParams,
        image: Bitmap,
        margins: OutpaintMargins,
        threads: Int = 0,
        powerPaint: Boolean = false,
        onProgress: (Int, Int) -> Unit
    ): Bitmap = process(model, powerPaint) { directory, brush ->
        val pipeline = DiffusionPipeline(directory, model, threads, brush)
        require(margins.isValid)
        val width = image.width + margins.left + margins.right
        val height = image.height + margins.top + margins.bottom
        val original =
            Rect(margins.left, margins.top, width - margins.right, height - margins.bottom)
        val longest = maxOf(width, height)
        val scale = if (params.limitResolution && longest > model.tileSize ||
            model.isSdxl && longest < model.tileSize
        ) model.tileSize.toFloat() / longest else 1f
        val w = (width * scale).roundToInt().coerceAtLeast(1)
        val h = (height * scale).roundToInt().coerceAtLeast(1)
        // Give the model context above and below a panorama without distorting the photo.
        val pad = maxOf(w, h) <= model.tileSize && when {
            model == DiffusionModel.PowerPaint -> params.prompt.isBlank()
            model == DiffusionModel.SdxlLightning -> true
            else -> model.isSdxl && minOf(w, h) < model.tileSize / 2
        }
        val dx = if (pad) (model.tileSize - w) / 2 else 0
        val dy = if (pad) (model.tileSize - h) / 2 else 0
        val size = IntegerSize(w + 2 * dx, h + 2 * dy)
        val bitmap = createBitmap(size.width, size.height)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
        }
        // Round inwards so even a one-pixel margin reaches the model.
        val bounds = Rect(
            if (margins.left == 0) 0 else dx + ceil(original.left * w.toDouble() / width).toInt(),
            if (margins.top == 0) 0 else dy + ceil(original.top * h.toDouble() / height).toInt(),
            if (margins.right == 0) size.width else dx + (original.right.toLong() * w / width).toInt(),
            if (margins.bottom == 0) size.height else dy + (original.bottom.toLong() * h / height).toInt()
        )
        val transform = Matrix().apply {
            val sx = w.toFloat() / width
            val sy = h.toFloat() / height
            setScale(sx, sy)
            postTranslate(dx + original.left * sx, dy + original.top * sy)
        }
        // Give the denoiser a continuation of the local colors instead of empty borders.
        val source = image.withoutBorderLines(margins)
        paint.shader = BitmapShader(source, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR).apply {
            setLocalMatrix(transform)
        }
        Canvas(bitmap).drawPaint(paint)
        paint.shader = null
        val noPrompt = params.prompt.isBlank()
        val restoreTexture = noPrompt && (pipeline.powerPaint || model.isSdxl)
        val smoothBackground =
            noPrompt && !model.isSdxlInpainting && bitmap.hasSmoothBackground(bounds)
        // Look past objects at the photo edge without bringing distant detail into gradients.
        val matchEdge = noPrompt && (restoreTexture || !smoothBackground)
        bitmap.extendBackground(
            bounds = bounds,
            matchEdge = matchEdge,
            wideSearch = matchEdge && !model.isSdxlInpainting,
            smoothBackground = matchEdge && smoothBackground
        )
        pipeline.run(
            params = params,
            tiles = DiffusionTile.grid(size, model.tileSize),
            mask = { it.outpaintMask(size, bounds) },
            pixels = { it.input(bitmap) },
            outpaint = true,
            smoothBackground = smoothBackground,
            strength = when {
                // Start halfway through Lightning's four steps to retain the surrounding colors.
                model == DiffusionModel.SdxlLightning -> 50
                model.isSdxlInpainting -> 100
                // With full-size BrushNet tiles, let the model continue detail beyond the edge.
                powerPaint && maxOf(w, h) > model.tileSize -> OUTPAINT_STRENGTH
                params.prompt.isNotBlank() -> OUTPAINT_STRENGTH
                else -> DiffusionParams.DEFAULT_STRENGTH
            },
            onProgress = onProgress,
            onResult = { tile, rgb ->
                if (restoreTexture) {
                    tile.restoreTexture(
                        background = bitmap,
                        photo = bounds,
                        rgb = rgb,
                        scale = scale,
                        lightning = model == DiffusionModel.SdxlLightning
                    )
                }
                tile.draw(bitmap, rgb)
            }
        )
        val result = if (size.width != width || size.height != height) {
            createBitmap(width, height).also {
                Canvas(it).drawBitmap(
                    bitmap,
                    Rect(dx, dy, dx + w, dy + h),
                    Rect(0, 0, width, height),
                    paint
                )
                bitmap.recycle()
            }
        } else bitmap
        result.restorePhoto(
            source = source,
            bounds = original,
            paint = paint,
            scale = maxOf(1f, 1f / scale)
        )
        if (source !== image) source.recycle()
        result
    }

    private suspend fun process(
        model: DiffusionModel,
        powerPaint: Boolean = false,
        block: suspend (File, File?) -> Bitmap
    ) = withContext(Dispatchers.Default) {
        inference.withLock {
            DiffusionModels.use(model, powerPaint) { directory, brush ->
                val result = block(directory, brush)
                val classifier = brush?.resolve(nsfwModel.path)?.takeIf { it.exists() }
                    ?: directory.resolve(nsfwModel.path)
                if (!Flavor.isFoss() && classifier.exists() && result.isNsfw(classifier)) {
                    result.recycle()
                    throw ContentBlockedException()
                }
                result
            }
        }
    }

    private suspend fun Bitmap.isNsfw(classifier: File): Boolean {
        val size = 384
        val pixels = FloatArray(3 * size * size)
        // The classifier expects a square crop. Check both generated edges as well as the center.
        val span = maxOf(minOf(width, height), (maxOf(width, height) + 2) / 3)
        val source = Rect(0, 0, minOf(width, span), minOf(height, span))
        val target = Rect(0, 0, size, size)
        val scaled = createBitmap(size, size)
        val canvas = Canvas(scaled)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
        }
        val dx = width - source.width()
        val dy = height - source.height()
        val crops = if (dx == 0 && dy == 0) 1 else 3
        try {
            return openImageSession(classifier).use { session ->
                (0 until crops).any { index ->
                    source.offsetTo(dx * index / 2, dy * index / 2)
                    canvas.drawBitmap(this, source, target, paint)
                    scaled.writeRgbPlanes(pixels, signed = true)
                    imageTensor(pixels, 1, 3, size, size).use { input ->
                        session.runCancellable(mapOf("pixel_values" to input)).use {
                            // Marqo returns logits in [NSFW, SFW] order.
                            val logits = (it[0] as OnnxTensor).floatBuffer
                            logits[0] >= logits[1]
                        }
                    }
                }
            }
        } finally {
            scaled.recycle()
        }
    }

    private fun DiffusionTile.outpaintMask(
        size: IntegerSize,
        original: Rect
    ): FloatArray? {
        val right = minOf(left + width, size.width)
        val bottom = minOf(top + height, size.height)
        if (original.contains(left, top, right, bottom)) return null

        // Decode across the boundary so the original and the extension share context.
        val overlap = 2 * VAE_FACTOR
        val leftEdge = if (original.left > 0) original.left + overlap else 0
        val topEdge = if (original.top > 0) original.top + overlap else 0
        val rightEdge = if (original.right < size.width) original.right - overlap else left + width
        val bottomEdge =
            if (original.bottom < size.height) original.bottom - overlap else top + height
        val feather = 4f * VAE_FACTOR
        val mask = FloatArray(area)
        for (y in top until top + height step VAE_FACTOR) {
            for (x in left until left + width step VAE_FACTOR) {
                val distance = maxOf(
                    maxOf(leftEdge - x, x + VAE_FACTOR - rightEdge),
                    maxOf(topEdge - y, y + VAE_FACTOR - bottomEdge)
                )
                mask[(y - top) / VAE_FACTOR * columns + (x - left) / VAE_FACTOR] =
                    (distance / feather).coerceIn(0f, 1f)
            }
        }
        return mask
    }

    private fun DiffusionTile.input(image: Bitmap): FloatArray {
        val area = width * height
        val pixels = FloatArray(3 * area)
        val row = IntArray(width)
        val count = minOf(width, image.width - left)

        // Reflect the edges into the alignment padding instead of encoding a grey frame.
        fun mirror(index: Int, size: Int) = minOf(index, 2 * size - index - 1).coerceAtLeast(0)

        for (y in 0 until height) {
            val srcY = mirror(top + y, image.height)
            image.getPixels(row, 0, count, left, srcY, count, 1)
            for (x in 0 until width) {
                val color = row[mirror(x, count)]
                val i = y * width + x
                pixels[i] = Color.red(color) / 127.5f - 1f
                pixels[i + area] = Color.green(color) / 127.5f - 1f
                pixels[i + 2 * area] = Color.blue(color) / 127.5f - 1f
            }
        }
        return pixels
    }

    private fun DiffusionTile.draw(
        output: Bitmap,
        rgb: FloatArray
    ) {
        val area = width * height
        val row = IntArray(width)
        val count = minOf(width, output.width - left)
        for (y in 0 until minOf(height, output.height - top)) {
            val dstY = top + y
            output.getPixels(row, 0, count, left, dstY, count, 1)
            for (x in 0 until count) {
                val i = y * width + x
                val weight = weight(x, y)
                fun channel(index: Int, old: Int): Int {
                    val value = ((rgb[index] + 1f) * 127.5f).coerceIn(0f, 255f)
                    return (old + (value - old) * weight).roundToInt()
                }
                row[x] = Color.rgb(
                    channel(i, Color.red(row[x])),
                    channel(i + area, Color.green(row[x])),
                    channel(i + 2 * area, Color.blue(row[x]))
                )
            }
            output.setPixels(row, 0, count, left, dstY, count, 1)
        }
    }
}
