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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import com.t8rin.curves.GPUImageToneCurveFilter
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.transformation.Transformation
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import jp.co.cyberagent.android.gpuimage.GPUImage
import jp.co.cyberagent.android.gpuimage.filter.GPUImageColorMatrixFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilterGroup
import kotlinx.coroutines.runInterruptible

internal class VideoFilterThumbnail(
    private val value: VideoFilter
) : Transformation<Bitmap> {
    override val cacheKey = "video_${value.forTemplate()}"

    override suspend fun transform(input: Bitmap, size: IntegerSize): Bitmap {
        if (!value.enabled || value.type == Type.CubeLut) return input
        val result = runInterruptible {
            val previous = if (value.type.needsHistory && value.type != Type.Deinterlace) {
                input.previousFrame()
            } else null
            try {
                render(
                    input = input,
                    previous = previous
                )
            } finally {
                previous?.recycle()
            }
        }
        val key = value.chromaKey ?: return result
        val uri = key.background?.uri ?: key.backgroundUri ?: return result
        return result.withBackground(
            uri = uri,
            crop = key.crop
        )
    }

    private suspend fun Bitmap.withBackground(uri: String, crop: Boolean): Bitmap {
        val request = ImageRequest.Builder(appContext)
            .data(uri)
            .size(width, height)
            .scale(if (crop) Scale.FILL else Scale.FIT)
            .allowHardware(false)
            .build()
        val background = appContext.imageLoader.execute(request).image?.toBitmap() ?: return this
        return createBitmap(width, height).applyCanvas {
            val scaleX = width.toFloat() / background.width
            val scaleY = height.toFloat() / background.height
            val scale = if (crop) maxOf(scaleX, scaleY) else minOf(scaleX, scaleY)
            val left = (width - background.width * scale) / 2
            val top = (height - background.height * scale) / 2
            drawColor(Color.BLACK)
            drawBitmap(
                background,
                null,
                RectF(left, top, width - left, height - top),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            drawBitmap(this@withBackground, 0f, 0f, null)
        }
    }

    private fun Bitmap.previousFrame(): Bitmap {
        val tile = Shader.TileMode.CLAMP
        val source = BitmapShader(this, tile, tile).apply {
            setLocalMatrix(Matrix().apply { setTranslate(width / 24f, height / 48f) })
        }
        return createBitmap(width, height).applyCanvas {
            drawPaint(Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = source })
        }
    }

    internal fun render(input: Bitmap, previous: Bitmap?): Bitmap {
        if (value.type.needsHistory && previous == null && value.type != Type.Deinterlace) return input

        val filter = when {
            value.type.isMatrix -> {
                val matrix = value.matrix()
                GPUImageColorMatrixFilter(1f, FloatArray(16) { matrix[it / 4 + it % 4 * 4] })
            }

            value.type.multiPass -> GPUImageFilterGroup(
                value.type.passes(isThumbnail = true).onEach { it.layer = value }
            )

            value.type == Type.MotionHeatmap -> MotionHeatmapThumbnail(
                params = requireNotNull(value.heatmap),
                previous = requireNotNull(previous)
            )

            value.type == Type.ToneCurves -> GPUImageToneCurveFilter(value.controlPoints)
            else -> VideoGpuImageFilter(
                type = value.type,
                previousFrame = previous,
                isThumbnail = true
            ).apply { layer = value }
        }
        return GPUImage(appContext).apply {
            setImage(input)
            setFilter(filter)
        }.bitmapWithFilterApplied
    }
}