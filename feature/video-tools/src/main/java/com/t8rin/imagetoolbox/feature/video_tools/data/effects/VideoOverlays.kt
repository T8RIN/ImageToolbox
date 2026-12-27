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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import androidx.annotation.OptIn
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import androidx.core.text.getSpans
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.OverlaySettings
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.CanvasOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.text.ssa.SsaParser
import androidx.media3.extractor.text.subrip.SubripParser
import androidx.media3.extractor.text.webvtt.WebvttParser
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.toTypeface
import com.t8rin.imagetoolbox.feature.video_tools.data.input.maxMediaBufferSize
import com.t8rin.imagetoolbox.feature.video_tools.data.input.readMediaBytes
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.contains
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.frameDurationMs
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import com.t8rin.imagetoolbox.feature.watermarking.domain.resolveFilenamePlaceholder
import kotlin.math.roundToInt

private fun createOverlayBitmap(width: Int, height: Int): Bitmap {
    require(width.toLong() * height <= maxMediaBufferSize() / 4) {
        getString(R.string.oom_description)
    }
    return createBitmap(width, height)
}

internal suspend fun WatermarkApplier<Bitmap>.videoWatermark(
    input: Uri,
    info: VideoInfo,
    watermark: VideoParams.Watermark,
    preview: (() -> VideoPreviewFrame)?
): OverlayEffect {
    val bitmap = checkNotNull(
        applyWatermark(
            image = createOverlayBitmap(
                width = info.width,
                height = info.height
            ),
            originalSize = true,
            params = watermark.params.resolveFilenamePlaceholder(getFilename = { input.filename() })
        )
    )
    val overlay = object : BitmapOverlay() {
        private val settings = object : OverlaySettings {
            var alpha = 0f

            override fun getAlphaScale(): Float = alpha
        }

        override fun getBitmap(presentationTimeUs: Long): Bitmap = bitmap

        override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
            val frame = preview?.invoke()
            val current = frame?.params as? VideoParams.Watermark ?: watermark
            val interval = current.range.resolve(info)
            val timeUs = frame?.pausedPositionMs?.times(1000) ?: presentationTimeUs
            settings.alpha = if (timeUs / 1000 in interval) {
                current.fade.alpha(
                    timeUs = timeUs - interval.startMs * 1000,
                    durationMs = interval.endMs - interval.startMs - info.frameDurationMs
                )
            } else 0f
            return settings
        }
    }
    return OverlayEffect(listOf(overlay))
}

internal fun VideoInfo.videoBackground(
    targetWidth: Int,
    targetHeight: Int,
    color: Int,
    scale: Float
): OverlayEffect {
    val left = (targetWidth - width * scale) / 2f
    val top = (targetHeight - height * scale) / 2f
    val bitmap = createOverlayBitmap(
        width = targetWidth,
        height = targetHeight
    ).applyCanvas {
        drawColor(color)
        drawRect(
            left, top, targetWidth - left, targetHeight - top,
            Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        )
    }
    return OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(bitmap)))
}

internal suspend fun Uri.videoSubtitles(params: VideoParams.Subtitles): OverlayEffect {
    val parser = when (filename()?.substringAfterLast('.')?.lowercase()) {
        "vtt", "webvtt" -> WebvttParser()
        "ass", "ssa" -> SsaParser()
        else -> SubripParser()
    }
    val data = checkNotNull(appContext.contentResolver.openInputStream(this)).use {
        readMediaBytes(it)
    }
    val cues = mutableListOf<CuesWithTiming>()
    parser.parse(data, SubtitleParser.OutputOptions.allCues()) { cues.add(it) }
    require(cues.isNotEmpty()) { getString(R.string.video_unsupported) }
    val merge = parser.cueReplacementBehavior == Format.CUE_REPLACEMENT_BEHAVIOR_MERGE
    if (merge) {
        cues.sortWith(compareBy<CuesWithTiming> { it.startTimeUs }.thenByDescending { it.durationUs })
    } else {
        cues.sortBy { it.startTimeUs }
    }
    return OverlayEffect(
        listOf(
            SubtitleOverlay(
                cues = cues,
                params = params,
                merge = merge
            )
        )
    )
}

private class SubtitleOverlay(
    private val cues: List<CuesWithTiming>,
    private val params: VideoParams.Subtitles,
    private val merge: Boolean
) : CanvasOverlay(true) {

    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = params.color
        typeface = params.font.toTypeface()
    }
    private val background = Paint().apply { color = params.background }
    private val starts = LongArray(cues.size) { cues[it].startTimeUs }
    private val maxDuration = cues.maxOf { it.durationUs }
    private var lastCanvas: Canvas? = null
    private var lastDrawUs = 0L
    private var nextChangeUs = 0L

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        val timeUs = presentationTimeUs - params.offsetMs * 1000
        if (canvas === lastCanvas && timeUs in lastDrawUs until nextChangeUs) return

        lastCanvas = canvas
        lastDrawUs = timeUs
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val next = Util.binarySearchCeil(starts, timeUs, false, false)
        nextChangeUs = starts.getOrNull(next) ?: Long.MAX_VALUE
        if (next == 0) return

        val first = if (merge) {
            Util.binarySearchCeil(starts, timeUs - maxDuration, false, false)
        } else next - 1
        val text = SpannableStringBuilder()
        for (index in first until next) {
            val cue = cues[index]
            if (cue.endTimeUs != C.TIME_UNSET) {
                if (cue.endTimeUs <= timeUs) continue
                nextChangeUs = minOf(nextChangeUs, cue.endTimeUs)
            }
            cue.cues.forEach {
                val line = it.text ?: return@forEach
                if (text.isNotEmpty()) text.append('\n')
                text.append(line)
            }
        }
        if (text.isEmpty()) return

        paint.textSize = canvas.height * params.size
        val width = (canvas.width * 0.9f).roundToInt()
        val layout = text.layout(
            paint = paint,
            width = width
        )

        val padding = paint.textSize / 5
        val top = (canvas.height * params.y - layout.height / 2f)
            .coerceIn(0f, (canvas.height - layout.height).coerceAtLeast(0).toFloat())

        canvas.withTranslation((canvas.width - layout.width) / 2f, top) {
            for (line in 0 until layout.lineCount) {
                drawRect(
                    layout.getLineLeft(line) - padding,
                    layout.getLineTop(line).toFloat(),
                    layout.getLineRight(line) + padding,
                    layout.getLineBottom(line).toFloat(),
                    background
                )
            }
            params.outline?.let { outline ->
                val stroke = TextPaint(paint).apply {
                    color = outline.color
                    style = Paint.Style.STROKE
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = textSize * outline.width / 100f
                }
                val border = SpannableStringBuilder(text)
                border.getSpans<ForegroundColorSpan>().forEach(border::removeSpan)
                border.getSpans<BackgroundColorSpan>().forEach(border::removeSpan)
                border.layout(
                    paint = stroke,
                    width = width
                ).draw(this)
            }
            layout.draw(this)
        }
    }

    private fun CharSequence.layout(paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(this, 0, length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
}