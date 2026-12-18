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

package com.t8rin.imagetoolbox.feature.markup_layers.data.utils

import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.t8rin.imagetoolbox.core.settings.presentation.model.asUi
import com.t8rin.imagetoolbox.feature.markup_layers.domain.DomainTextDecoration
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.styledRanges
import kotlin.math.ceil

private val DomainTextDecoration.isCustomLine: Boolean
    get() = this == DomainTextDecoration.DoubleUnderline ||
            this == DomainTextDecoration.WavyUnderline ||
            this == DomainTextDecoration.Overline ||
            this == DomainTextDecoration.LineThrough

internal fun DrawScope.drawTextHighlights(
    type: LayerType.Text,
    layout: TextLayoutResult
) {
    if (layout.layoutInput.text.text != type.text) return

    var index = 0
    while (index < type.spans.size) {
        val span = type.spans[index++]
        val color = span.highlight ?: continue
        var end = span.end
        var scale = span.fontScale(type)
        // Paint adjacent highlights together so rotation doesn't expose their shared edge.
        while (index < type.spans.size) {
            val next = type.spans[index]
            if (next.start != end || next.highlight != color ||
                next.decorations.baselineShift != span.decorations.baselineShift
            ) break
            scale = maxOf(scale, next.fontScale(type))
            end = next.end
            index++
        }
        val size = layout.fontSizePx * scale
        layout.forEachLine(span, end) { path, baseline ->
            clipRect(top = baseline - size, bottom = baseline + size * 0.25f) {
                drawPath(path, Color(color))
            }
        }
    }
}

private val TextLayoutResult.fontSizePx: Float
    get() = with(layoutInput.density) { layoutInput.style.fontSize.toPx() }

private inline fun TextLayoutResult.forEachLine(
    span: LayerType.Text.Span,
    to: Int = span.end,
    draw: (Path, Float) -> Unit
) {
    val offset = baselineOffset(span)
    val firstLine = getLineForOffset(span.start)
    val lastLine = getLineForOffset(to - 1)
    for (line in firstLine..lastLine) {
        val start = maxOf(span.start, getLineStart(line))
        var end = minOf(to, getLineEnd(line))
        if (end > start && layoutInput.text[end - 1] == '\n') end--
        if (start < end) draw(getPathForRange(start, end), getLineBaseline(line) + offset)
    }
}

private fun TextLayoutResult.baselineOffset(span: LayerType.Text.Span): Float {
    val shift = span.decorations.baselineShift ?: return 0f
    // Compose applies BaselineShiftSpan before the relative font size.
    val paint = TextPaint().apply {
        textSize = fontSizePx
        typeface = layoutInput.fontFamilyResolver.resolve(
            fontFamily = span.font.asUi().fontFamily,
            fontWeight = if (DomainTextDecoration.Bold in span.decorations) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (DomainTextDecoration.Italic in span.decorations) FontStyle.Italic else FontStyle.Normal
        ).value as Typeface
    }
    return ceil(paint.ascent() * shift.multiplier)
}

internal fun DrawScope.drawTextLines(
    type: LayerType.Text,
    layout: TextLayoutResult,
    inEditor: Boolean = false
) {
    if (layout.layoutInput.text.text != type.text) return
    if (type.decorations.none { it.isCustomLine } &&
        type.spans.none { span -> span.decorations.any { it.isCustomLine } }
    ) return

    val style = layout.layoutInput.style
    val fontSize = layout.fontSizePx
    val brush = style.brush ?: SolidColor(style.color)
    var strikeEnd = -1
    var strikeSize = fontSize
    type.styledRanges().forEachIndexed { index, span ->
        if (span.decorations.none { it.isCustomLine }) return@forEachIndexed

        val lineBrush = span.color?.let { SolidColor(Color(it)) }
            ?: layout.layoutInput.text.spanStyles.getOrNull(index)?.item?.brush?.takeIf { span.gradientPalette != null }
            ?: type.gradientPalette?.takeUnless { inEditor }?.let { palette ->
                Brush.horizontalGradient(
                    palette.colors.map { Color(it.colorInt) },
                    endX = layout.size.width.toFloat()
                )
            } ?: brush
        val spanSize = fontSize * span.fontScale(type)
        if (DomainTextDecoration.LineThrough in span.decorations) {
            val shifted = span.decorations.baselineShift != null
            if (strikeEnd != span.start || shifted) strikeSize = spanSize
            strikeEnd = if (shifted) -1 else span.end
        }
        layout.forEachLine(span) { path, baseline ->
            val bounds = path.getBounds()
            val descent = bounds.bottom - baseline
            clipPath(path) {
                span.decorations.forEach {
                    if (it.isCustomLine) {
                        drawTextLine(
                            decoration = it,
                            brush = lineBrush,
                            left = bounds.left,
                            right = bounds.right,
                            baseline = baseline,
                            fontSize = if (it == DomainTextDecoration.LineThrough) strikeSize else spanSize,
                            descent = descent
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawTextLine(
    decoration: DomainTextDecoration,
    brush: Brush,
    left: Float,
    right: Float,
    baseline: Float,
    fontSize: Float,
    descent: Float
) {
    val stroke = minOf(fontSize / 20f, (descent / 4.5f).coerceAtLeast(1f))
    val y = baseline + stroke * 2
    fun lineAt(height: Float) {
        drawLine(brush, Offset(left, height), Offset(right, height), stroke)
    }

    when (decoration) {
        DomainTextDecoration.DoubleUnderline -> {
            lineAt(y)
            lineAt(y + stroke * 2)
        }

        DomainTextDecoration.WavyUnderline -> {
            val wave = Path()
            var x = left
            var amplitude = stroke * 2
            wave.moveTo(x, y)
            while (x < right) {
                val end = minOf(x + stroke * 4, right)
                wave.quadraticTo((x + end) / 2, y + amplitude, end, y)
                x = end
                amplitude = -amplitude
            }
            drawPath(wave, brush, style = Stroke(stroke))
        }

        DomainTextDecoration.LineThrough -> lineAt(baseline - fontSize * 0.3f)
        DomainTextDecoration.Overline -> lineAt(baseline - fontSize * 0.82f)
        else -> Unit
    }
}