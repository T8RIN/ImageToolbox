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
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MatrixFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import jp.co.cyberagent.android.gpuimage.GPUImage
import jp.co.cyberagent.android.gpuimage.filter.GPUImageColorMatrixFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilterGroup
import kotlinx.coroutines.runInterruptible

internal class VideoFilterThumbnail(
    source: VideoFilter<*>
) : Transformation<Bitmap> {
    private val filter = source.transformation

    override val cacheKey = when (source) {
        is UiVideoFilter<*> -> source.thumbnailKey()
        else -> source.toUiFilter().thumbnailKey()
    }

    private val needsPrevious = filter.needsHistory && filter.isAnimatedFilter

    override suspend fun transform(input: Bitmap, size: IntegerSize): Bitmap {
        if (filter is VideoFilter.CubeLut) return input
        val result = runInterruptible {
            val previous = if (needsPrevious) input.previousFrame() else null
            try {
                render(
                    input = input,
                    previous = previous
                )
            } finally {
                previous?.recycle()
            }
        }
        if (filter !is VideoFilter.ChromaKey) return result
        val uri = filter.value.background.uri.ifEmpty { return result }
        return result.withBackground(
            uri = uri,
            crop = filter.value.crop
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
        if (needsPrevious && previous == null) return input

        val gpuFilter = when {
            filter is MatrixFilter -> {
                val matrix = filter.matrix()
                GPUImageColorMatrixFilter(1f, FloatArray(16) { matrix[it / 4 + it % 4 * 4] })
            }

            filter is GPUFilterTransformation && filter.multiPass -> GPUImageFilterGroup(
                filter.createPasses(isThumbnail = true).onEach { it.currentFilter = filter }
            )

            filter is VideoFilter.MotionHeatmap -> MotionHeatmapThumbnail(
                params = filter.value,
                previous = requireNotNull(previous)
            )

            filter is VideoFilter.ToneCurves -> GPUImageToneCurveFilter(filter.value.controlPoints)
            else -> VideoGpuImageFilter(
                filter = filter,
                previousFrame = previous,
                isThumbnail = true
            ).also { it.currentFilter = filter }
        }
        return GPUImage(appContext).apply {
            setImage(input)
            setFilter(gpuFilter)
        }.bitmapWithFilterApplied
    }
}

private fun <T : Filter.ParameterValue> UiVideoFilter<T>.thumbnailKey() =
    "$serializationKey:${parameters.cacheKey(value)}"