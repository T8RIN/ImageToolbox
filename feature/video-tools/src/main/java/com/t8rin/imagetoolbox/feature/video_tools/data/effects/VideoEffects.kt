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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.effects

import android.graphics.Color
import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.Crop
import androidx.media3.effect.GaussianBlur
import androidx.media3.effect.GaussianBlurWithFrameOverlaid
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.LanczosResample
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.TimestampWrapper
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Filter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoScale
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.fadeDurationMs
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import kotlin.math.roundToInt

internal fun VideoParams.Adjust.rgbAdjustment(): RgbAdjustment = RgbAdjustment.Builder()
    .setRedScale(1f + red / 100f)
    .setGreenScale(1f + green / 100f)
    .setBlueScale(1f + blue / 100f)
    .build()

internal fun VideoParams.Visual.visualEffects(info: VideoInfo): List<Effect> = buildList {
    when (val params = this@visualEffects) {
        is VideoParams.Adjust -> with(params) {
            if (brightness != 0) add(Brightness(brightness / 100f))
            if (contrast != 0) add(Contrast(contrast / 100f))
            if (saturation != 0 || hue != 0) {
                add(
                    HslAdjustment.Builder()
                        .adjustHue(hue.toFloat())
                        .adjustSaturation(saturation.toFloat())
                        .build()
                )
            }
            if (red != 0 || green != 0 || blue != 0) {
                add(rgbAdjustment())
            }
        }

        is VideoParams.Filters -> if (params.strength > 0) {
            if (params.useLut) {
                params.lut?.let { add(it.table.effect(params.strength)) }
            } else {
                val matrix = params.filter.matrix(params.strength)
                add(RgbMatrix { _, _ -> matrix })
            }
        }

        is VideoParams.Blur -> {
            val [start, end] = params.range.resolve(info)
            val blur = GaussianBlur(params.radius.toFloat())
            if (start == 0L && end == info.durationMs) add(blur)
            else add(TimestampWrapper(blur, start * 1000, end * 1000 - 1))
        }

        is VideoParams.Fade -> if (params.fade.isEnabled && info.fadeDurationMs > 0) {
            add(fadeEffect(info.fadeDurationMs) { params })
        }
    }
}

internal fun VideoParams.Resize.resizeEffects(
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)?
): List<Effect> = buildList {
    val [targetWidth, targetHeight] = outputSize(info)
    if (lanczos && mode != VideoScale.Stretch) {
        if (mode == VideoScale.Crop) {
            val ratio = targetWidth.toFloat() / targetHeight * info.height / info.width
            val x = minOf(1f, ratio)
            val y = minOf(1f, 1f / ratio)
            add(Crop(-x, x, -y, y))
        }
        add(LanczosResample.scaleToFit(targetWidth, targetHeight))
    }

    val layout = if (mode == VideoScale.Crop && !lanczos) {
        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
    } else Presentation.LAYOUT_STRETCH_TO_FIT
    val output = Presentation.createForWidthAndHeight(targetWidth, targetHeight, layout)
    if (mode == VideoScale.Crop || mode == VideoScale.Stretch) {
        add(output)
        return@buildList
    }

    val fit = minOf(targetWidth.toFloat() / info.width, targetHeight.toFloat() / info.height)
    val frameWidth = (info.width * fit).roundToInt().coerceAtLeast(1)
    val frameHeight = (info.height * fit).roundToInt().coerceAtLeast(1)
    val previewPadding = preview != null && mode == VideoScale.Padding
    if (!previewPadding && paddingPercent == 0 && frameWidth == targetWidth && frameHeight == targetHeight) {
        add(output)
        return@buildList
    }

    val scale = 1f - paddingPercent / 100f
    val scaleX = frameWidth.toFloat() / targetWidth * scale
    val scaleY = frameHeight.toFloat() / targetHeight * scale
    if (blurred || preview != null) {
        add(
            Presentation.createForWidthAndHeight(
                frameWidth,
                frameHeight,
                Presentation.LAYOUT_STRETCH_TO_FIT
            )
        )
        if (preview != null) {
            add(info.previewBackground(targetWidth, targetHeight, preview))
        } else {
            add(GaussianBlurWithFrameOverlaid(radius.toFloat(), scaleX, scaleY))
        }
        add(output)
    } else {
        add(output)
        val matrix = Matrix().apply { setScale(scaleX, scaleY) }
        add(MatrixTransformation { matrix })
        if (color != Color.BLACK) add(
            info.videoBackground(
                targetWidth,
                targetHeight,
                color,
                fit * scale
            )
        )
    }
}

internal fun Filter.matrix(strength: Int): FloatArray {
    val filter = when (this) {
        Filter.Grayscale -> RgbFilter.createGrayscaleFilter().getMatrix(0, false)
        Filter.Negative -> RgbFilter.createInvertedFilter().getMatrix(0, false)
        Filter.Sepia -> floatArrayOf(
            0.393f, 0.349f, 0.272f, 0f,
            0.769f, 0.686f, 0.534f, 0f,
            0.189f, 0.168f, 0.131f, 0f,
            0f, 0f, 0f, 1f
        )

        Filter.Vintage -> floatArrayOf(
            0.96f, 0.08f, 0.06f, 0f,
            0.15f, 0.83f, 0.13f, 0f,
            -0.03f, 0.01f, 0.53f, 0f,
            0.015f, 0.01f, 0.025f, 1f
        )

        Filter.Pastel -> floatArrayOf(
            0.76f, 0.10f, 0.08f, 0f,
            0.18f, 0.76f, 0.19f, 0f,
            0.07f, 0.08f, 0.73f, 0f,
            0.055f, 0.045f, 0.065f, 1f
        )

        Filter.Warm, Filter.Cool -> GlUtil.create4x4IdentityMatrix().apply {
            val shift = if (this@matrix == Filter.Warm) 0.2f else -0.2f
            this[0] += shift
            this[10] -= shift
        }
    }
    val matrix = GlUtil.create4x4IdentityMatrix()
    for (i in matrix.indices) matrix[i] += (filter[i] - matrix[i]) * strength / 100f
    return matrix
}

internal fun VideoFade.alpha(timeUs: Long, durationMs: Long): Float {
    if (durationMs <= 0) return 1f
    val totalMs = inMs.toLong() + outMs
    val scale = if (totalMs > durationMs) durationMs.toFloat() / totalMs else 1f
    val enter = if (inMs > 0) timeUs / (1000f * inMs * scale) else 1f
    val exit = if (outMs > 0) (durationMs * 1000 - timeUs) / (1000f * outMs * scale) else 1f
    return minOf(enter, exit).coerceIn(0f, 1f)
}

internal fun fadeEffect(durationMs: Long, params: () -> VideoParams.Fade): RgbMatrix {
    val matrix = GlUtil.create4x4IdentityMatrix()
    return RgbMatrix { timeUs, _ ->
        val [fade, color] = params()
        val alpha = fade.alpha(timeUs, durationMs)
        matrix[0] = alpha
        matrix[5] = alpha
        matrix[10] = alpha
        matrix[12] = (1f - alpha) * Color.red(color) / 255f
        matrix[13] = (1f - alpha) * Color.green(color) / 255f
        matrix[14] = (1f - alpha) * Color.blue(color) / 255f
        matrix
    }
}