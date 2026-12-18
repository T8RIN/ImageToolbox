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

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.util.TypedValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.settings.presentation.model.asUi
import com.t8rin.imagetoolbox.core.utils.toTypeface
import com.t8rin.imagetoolbox.feature.markup_layers.domain.DomainTextDecoration
import com.t8rin.imagetoolbox.feature.markup_layers.domain.DropShadow
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.styledRanges
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

internal fun LayerType.Text.boxConstraints(canvasWidth: Int, canvasHeight: Int): Constraints =
    Constraints.fitPrioritizingWidth(
        minWidth = 0,
        maxWidth = (canvasWidth * (widthRatio ?: 1f)).roundToInt().coerceIn(1, Int.MAX_VALUE - 1),
        minHeight = 0,
        maxHeight = (canvasHeight * (heightRatio ?: 1f)).roundToInt().coerceIn(1, Int.MAX_VALUE - 1)
    )

internal val MinTextBoxSize = 48.dp

internal data class TextLayerPadding(
    val leftPx: Float,
    val topPx: Float,
    val rightPx: Float,
    val bottomPx: Float
) {
    val horizontalPx: Float
        get() = leftPx + rightPx

    val verticalPx: Float
        get() = topPx + bottomPx

    fun rounded(): TextLayerPadding = TextLayerPadding(
        leftPx = leftPx.roundToInt().toFloat(),
        topPx = topPx.roundToInt().toFloat(),
        rightPx = rightPx.roundToInt().toFloat(),
        bottomPx = bottomPx.roundToInt().toFloat()
    )

    companion object {
        val Zero = TextLayerPadding(
            leftPx = 0f,
            topPx = 0f,
            rightPx = 0f,
            bottomPx = 0f
        )
    }
}

internal data class TextLayerMetrics(
    val fontSizePx: Float,
    val lineHeightPx: Float,
    val basePadding: TextLayerPadding,
    val padding: TextLayerPadding,
    val typeface: Typeface
)

internal fun Context.calculateTextLayerMetrics(
    type: LayerType.Text,
    textFullSize: Int,
    fontScale: Float? = null,
    typeface: Typeface = createTextLayerTypeface(type)
): TextLayerMetrics {
    val displayMetrics = resources.displayMetrics
    val baseTextSize = textFullSize.coerceAtLeast(1) * type.size
    val fontSizeSp = baseTextSize / 12.5f
    val fontSizePx = (
            fontScale
                ?.takeIf { it > 0f }
                ?.let { fontSizeSp * displayMetrics.density * it }
                ?: TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP,
                    fontSizeSp,
                    displayMetrics
                )
    ).coerceAtLeast(1f)
    val lineHeightPx = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textSize = fontSizePx
        hinting = Paint.HINTING_ON
        isLinearText = true
        isUnderlineText = type.decorations.any { it == LayerType.Text.Decoration.Underline }
        isStrikeThruText = type.decorations.any { it == LayerType.Text.Decoration.LineThrough }
        this.typeface = typeface
    }.fontMetrics.run {
        ceil((descent - ascent + leading.coerceAtLeast(0f)).toDouble())
            .toFloat()
            .coerceAtLeast(fontSizePx)
    }
    val textPaddingPx = fontSizePx * type.textPadding
    val baseHorizontalPaddingPx = baseTextSize / 10f + textPaddingPx
    val baseVerticalPaddingPx = baseTextSize / 12f + textPaddingPx
    val shadowPadding = calculateShadowPadding(type.shadow)
    val geometricTransformPaddingPx = lineHeightPx * abs(type.geometricTransform?.skewX ?: 0f)

    val basePadding = TextLayerPadding(
        leftPx = baseHorizontalPaddingPx + geometricTransformPaddingPx,
        topPx = baseVerticalPaddingPx,
        rightPx = baseHorizontalPaddingPx + geometricTransformPaddingPx,
        bottomPx = baseVerticalPaddingPx
    )

    return TextLayerMetrics(
        fontSizePx = fontSizePx,
        lineHeightPx = lineHeightPx * type.lineSpacing,
        basePadding = basePadding,
        padding = TextLayerPadding(
            leftPx = basePadding.leftPx + shadowPadding.leftPx,
            topPx = basePadding.topPx + shadowPadding.topPx,
            rightPx = basePadding.rightPx + shadowPadding.rightPx,
            bottomPx = basePadding.bottomPx + shadowPadding.bottomPx
        ),
        typeface = typeface
    )
}

internal val LayerType.Text.textAlign: TextAlign
    get() = when (alignment) {
        LayerType.Text.Alignment.Start, LayerType.Text.Alignment.Justify -> TextAlign.Start
        LayerType.Text.Alignment.Center -> TextAlign.Center
        LayerType.Text.Alignment.End -> TextAlign.End
    }

internal fun LayerType.Text.textDirection(
    defaultDirection: TextDirection = TextDirection.Unspecified
): TextDirection = if (alignment == LayerType.Text.Alignment.Justify) {
    TextDirection.Content
} else defaultDirection

internal fun LayerType.Text.letterSpacing(
    fontSizePx: Float,
    density: Density,
    defaultSpacing: TextUnit = 0.5.sp
): TextUnit {
    if (letterSpacing == 0f) return defaultSpacing

    val defaultSpacingEm = when {
        defaultSpacing.isEm -> defaultSpacing.value
        defaultSpacing.isSp -> with(density) { defaultSpacing.toPx() } / fontSizePx
        else -> 0f
    }
    return (defaultSpacingEm + letterSpacing).em
}

private fun Collection<DomainTextDecoration>.textDecoration() =
    if (DomainTextDecoration.Underline in this) TextDecoration.Underline else TextDecoration.None

internal val Collection<DomainTextDecoration>.baselineShift: BaselineShift?
    get() = when {
        DomainTextDecoration.Superscript in this -> BaselineShift.Superscript
        DomainTextDecoration.Subscript in this -> BaselineShift(-0.25f)
        else -> null
    }

internal fun TextStyle.withDecorations(type: LayerType.Text): TextStyle {
    if (type.spans.isNotEmpty()) {
        val maxScale = type.spans.maxOf { it.fontScale(type) }.coerceAtLeast(1f)
        return copy(lineHeight = lineHeight * maxScale)
    }
    if (type.decorations.baselineShift != null) return this

    return copy(
        textDecoration = type.decorations.textDecoration(),
        fontWeight = if (DomainTextDecoration.Bold in type.decorations) FontWeight.Bold else fontWeight,
        fontStyle = if (DomainTextDecoration.Italic in type.decorations) FontStyle.Italic else FontStyle.Normal
    )
}

// Compose normally stretches a span brush across the entire paragraph.
private class SpanGradient(
    val palette: GradientPalette,
    val start: Int,
    var end: Int
) : ShaderBrush() {
    var bounds by mutableStateOf(Rect.Zero)

    override fun createShader(size: Size): Shader = LinearGradientShader(
        from = Offset(bounds.left, 0f),
        to = Offset(bounds.right.coerceAtLeast(bounds.left + 1f), 0f),
        colors = palette.colors.map { Color(it.colorInt) }
    )
}

internal fun TextLayoutResult.updateSpanGradients() {
    layoutInput.text.spanStyles.forEach { range ->
        val brush = range.item.brush as? SpanGradient ?: return@forEach
        if (range.start == brush.start) {
            brush.bounds = getPathForRange(brush.start, brush.end).getBounds()
        }
    }
}

internal fun LayerType.Text.styledText(inEditor: Boolean = false): AnnotatedString {
    if (spans.isEmpty() && decorations.baselineShift == null && !inEditor) return AnnotatedString(
        text
    )

    return buildAnnotatedString {
        append(text)
        var gradient: SpanGradient? = null
        styledRanges().forEach { span ->
            val shift = span.decorations.baselineShift
            val scale = span.fontScale(this@styledText)
            gradient = span.gradientPalette?.let { palette ->
                gradient?.takeIf { it.palette == palette }?.apply { end = span.end }
                    ?: SpanGradient(palette, span.start, span.end)
            }
            val brush = gradient ?: gradientPalette?.takeIf { !inEditor && span.color == null }
                ?.let { palette ->
                    Brush.horizontalGradient(palette.colors.map { Color(it.colorInt) })
                }
            val style = SpanStyle(
                baselineShift = shift,
                fontSize = if (scale == 1f) TextUnit.Unspecified else scale.em,
                fontFamily = if (span.font != font || inEditor) span.font.asUi().fontFamily else null,
                letterSpacing = span.letterSpacing?.em ?: TextUnit.Unspecified,
                color = span.color?.let { Color(it) } ?: Color.Unspecified,
                fontWeight = if (DomainTextDecoration.Bold in span.decorations) FontWeight.Bold else null,
                fontStyle = if (DomainTextDecoration.Italic in span.decorations) FontStyle.Italic else null,
                textDecoration = span.decorations.textDecoration()
            )
            addStyle(
                style = if (brush == null) style else style.copy(brush = brush),
                start = span.start,
                end = span.end
            )
        }
    }
}

internal fun LayerType.Text.Span.fontScale(type: LayerType.Text): Float {
    val scale = size?.let { it / type.size.coerceIn(LayerType.Text.FontScaleRange) } ?: 1f
    return if (decorations.baselineShift == null) scale else scale * 0.7f
}

internal fun AnnotatedString.forOutline() = AnnotatedString(
    text = text,
    spanStyles = spanStyles.map {
        it.copy(
            item = it.item.copy(
                color = Color.Unspecified,
                textDecoration = null
            )
        )
    }
)

internal fun AnnotatedString.justifiedText(
    wordSpacing: Float,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    maxWidth: Int,
    density: Density,
    layoutDirection: LayoutDirection
): AnnotatedString {
    fun measure(text: AnnotatedString) = textMeasurer.measure(
        text = text,
        style = style,
        constraints = Constraints(maxWidth = maxWidth),
        density = density,
        layoutDirection = layoutDirection
    )

    val text = withWordSpacing(wordSpacing)
    val layout = measure(text)
    val lines = mutableListOf<JustifiedLine>()
    // Android's inter-word justification clears letter spacing when drawing a justified line.
    for (line in 0 until layout.lineCount) {
        val end = layout.getLineEnd(line)
        if (end !in 1 until length || this[end - 1] == '\n') continue

        val extraWidth =
            layout.size.width - (layout.getLineRight(line) - layout.getLineLeft(line)) - 1f
        if (extraWidth <= 0f) continue

        val spaces = (layout.getLineStart(line) until layout.getLineEnd(line, visibleEnd = true))
            .filter { this[it] == ' ' }
        val spacesWidth = spaces.sumOf { layout.getBoundingBox(it).width.toDouble() }.toFloat()
        if (spacesWidth <= 0f) continue

        lines.add(JustifiedLine(spaces, extraWidth, extraWidth / spacesWidth))
    }
    if (lines.isEmpty()) return text

    fun stretch(fraction: Float): AnnotatedString {
        val justifiedSpaces = mutableMapOf<Int, SpanStyle>()
        lines.forEach { line ->
            val style = SpanStyle(
                textGeometricTransform = TextGeometricTransform(
                    scaleX = wordSpacing * (1f + fraction * line.extraScale)
                )
            )
            line.spaces.forEach { justifiedSpaces[it] = style }
        }
        return withWordSpacing(wordSpacing, justifiedSpaces)
    }

    fun keepsLineBreaks(text: AnnotatedString): Boolean {
        val result = measure(text)
        return result.lineCount == layout.lineCount &&
                (0 until layout.lineCount).all { result.getLineEnd(it) == layout.getLineEnd(it) }
    }

    val justifiedText = stretch(1f)
    if (keepsLineBreaks(justifiedText)) return justifiedText

    // Span advances are rounded during shaping. Find the widest spacing that keeps the original wrapping.
    val maxExtraWidth = lines.maxOf { it.extraWidth }
    var min = 0f
    var max = 1f
    var result = text
    repeat(8) {
        if ((max - min) * maxExtraWidth <= 1f) return result
        val fraction = (min + max) / 2f
        val candidate = stretch(fraction)
        if (keepsLineBreaks(candidate)) {
            min = fraction
            result = candidate
        } else {
            max = fraction
        }
    }
    return result
}

private data class JustifiedLine(
    val spaces: List<Int>,
    val extraWidth: Float,
    val extraScale: Float
)

internal fun AnnotatedString.withWordSpacing(
    scale: Float,
    justifiedSpaces: Map<Int, SpanStyle> = emptyMap()
): AnnotatedString {
    if (scale == 1f && justifiedSpaces.isEmpty()) return this

    val spaceStyle = SpanStyle(textGeometricTransform = TextGeometricTransform(scaleX = scale))
    return buildAnnotatedString {
        append(this@withWordSpacing)
        this@withWordSpacing.forEachIndexed { index, char ->
            val style = justifiedSpaces[index]
                ?: spaceStyle.takeIf { scale != 1f && char.category == CharCategory.SPACE_SEPARATOR }
            if (style != null) {
                addStyle(style, index, index + 1)
            }
        }
    }
}

internal fun createTextLayerTypeface(type: LayerType.Text): Typeface {
    val isBold = type.decorations.any { it == LayerType.Text.Decoration.Bold }
    val isItalic = type.decorations.any { it == LayerType.Text.Decoration.Italic }
    val style = when {
        isBold && isItalic -> Typeface.BOLD_ITALIC
        isBold -> Typeface.BOLD
        isItalic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }

    return Typeface.create(type.font.toTypeface() ?: Typeface.DEFAULT, style)
}

internal fun calculateShadowPadding(
    shadow: DropShadow?
): TextLayerPadding {
    shadow ?: return TextLayerPadding.Zero
    val blurRadius = shadow.blurRadius.coerceAtLeast(0f)

    return TextLayerPadding(
        leftPx = (blurRadius - shadow.offsetX).coerceAtLeast(0f),
        topPx = (blurRadius - shadow.offsetY).coerceAtLeast(0f),
        rightPx = (blurRadius + shadow.offsetX).coerceAtLeast(0f),
        bottomPx = (blurRadius + shadow.offsetY).coerceAtLeast(0f)
    )
}
