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
    private val value: VideoFilter,
    private val previous: Bitmap?
) : Transformation<Bitmap> {
    override val cacheKey = "video_${value.hashCode()}_${previous.hashCode()}"

    override suspend fun transform(input: Bitmap, size: IntegerSize): Bitmap = runInterruptible {
        if (!value.enabled || value.type == Type.CubeLut ||
            value.type.needsHistory && previous == null && value.type != Type.Deinterlace
        ) {
            return@runInterruptible input
        }
        val filter = when {
            value.type.isMatrix -> {
                val matrix = value.matrix()
                GPUImageColorMatrixFilter(1f, FloatArray(16) { matrix[it / 4 + it % 4 * 4] })
            }

            value.type.twoPass -> GPUImageFilterGroup(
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
        GPUImage(appContext).apply {
            setImage(input)
            setFilter(filter)
        }.bitmapWithFilterApplied
    }
}