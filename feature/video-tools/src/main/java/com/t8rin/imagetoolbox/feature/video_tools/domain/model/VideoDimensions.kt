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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class VideoScale {
    Fit, Crop, Stretch, Padding
}

internal fun VideoParams.Sequence.outputSize(info: VideoInfo): Pair<Int, Int> =
    (clips.firstOrNull()?.info ?: info).canvasSize(
        width = width,
        height = height
    )

internal fun VideoParams.AudioToVideo.outputSize(info: VideoInfo): Pair<Int, Int> =
    info.canvasSize(
        width = width,
        height = height
    )

internal fun VideoInfo.canvasSize(width: Int = 0, height: Int = 0): Pair<Int, Int> {
    val scale = if (isImage) minOf(1f, 1920f / maxOf(this.width, this.height)) else 1f

    fun dimension(value: Int, source: Int): Int = when {
        value > 0 -> value
        isImage -> (source * scale / 2).roundToInt().coerceAtLeast(1) * 2
        else -> source
    }
    return dimension(
        value = width,
        source = this.width
    ) to dimension(
        value = height,
        source = this.height
    )
}

internal fun VideoParams.Framing.outputSize(info: VideoInfo): Pair<Int, Int> {
    val ratio = aspectRatio.value.takeIf { it > 0f && it.isFinite() }
        ?: (info.width.toFloat() / info.height)
    val side = maxOf(info.width, info.height)
    fun dimension(scale: Float) = (side * scale / 2).roundToInt().coerceAtLeast(1) * 2
    return dimension(minOf(ratio, 1f)) to dimension(minOf(1f / ratio, 1f))
}

internal fun VideoParams.DualCrop.crops(info: VideoInfo): Pair<VideoParams.Crop, VideoParams.Crop> =
    if (info.width > info.height) {
        (first ?: VideoParams.Crop(right = 0.5f)) to (second ?: VideoParams.Crop(left = 0.5f))
    } else {
        (first ?: VideoParams.Crop(bottom = 0.5f)) to (second ?: VideoParams.Crop(top = 0.5f))
    }

internal data class DualCropLayout(
    val size: Pair<Int, Int>,
    val split: Float
)

internal fun VideoParams.DualCrop.layout(info: VideoInfo): DualCropLayout {
    val [start, end] = crops(info)
    fun VideoParams.Crop.width() = (right - left) * info.width
    fun VideoParams.Crop.height() = (bottom - top) * info.height

    val common = if (horizontal) maxOf(start.height(), end.height())
    else maxOf(start.width(), end.width())

    fun VideoParams.Crop.length() = if (horizontal) common * width() / height()
    else common * height() / width()

    val firstLength = start.length()
    val total = firstLength + end.length()
    val scale = minOf(1f, maxOf(info.width, info.height) / maxOf(common, total))
    fun even(value: Float) = (value * scale / 2).roundToInt().coerceAtLeast(1) * 2

    return DualCropLayout(
        size = if (horizontal) even(total) to even(common) else even(common) to even(total),
        split = firstLength / total
    )
}

internal fun VideoParams.Resize.outputSize(info: VideoInfo): Pair<Int, Int> {
    val scale = when {
        width > 0 -> width.toFloat() / info.width
        height > 0 -> height.toFloat() / info.height
        else -> percent / 100f
    }

    fun even(value: Float) = (value / 2).roundToInt().coerceAtLeast(1) * 2

    val targetWidth = width.takeIf { it > 0 } ?: even(info.width * scale)
    val targetHeight = height.takeIf { it > 0 } ?: even(info.height * scale)
    if (mode != VideoScale.Padding) return targetWidth to targetHeight

    val ratio = aspectRatio.value.takeIf { it > 0 } ?: (info.width.toFloat() / info.height)
    val longest = maxOf(targetWidth, targetHeight)
    return even(longest * minOf(1f, ratio)) to even(longest / maxOf(1f, ratio))
}

internal fun VideoParams.Rotate.cropSize(info: VideoInfo): Pair<Int, Int>? {
    if (!autoCrop || degrees % 90f == 0f) return null

    val angle = degrees * PI / 180
    val sine = abs(sin(angle))
    val cosine = abs(cos(angle))
    val width = info.width
    val height = info.height
    val shortSide = minOf(width, height)
    val longSide = maxOf(width, height)
    val [cropWidth, cropHeight] = if (shortSide <= 2 * sine * cosine * longSide) {
        if (width > height) {
            height / (2 * sine) to height / (2 * cosine)
        } else {
            width / (2 * cosine) to width / (2 * sine)
        }
    } else {
        val divisor = cosine * cosine - sine * sine
        (width * cosine - height * sine) / divisor to (height * cosine - width * sine) / divisor
    }

    fun even(size: Double) = (size / 2).toInt().coerceAtLeast(1) * 2
    return even(cropWidth) to even(cropHeight)
}