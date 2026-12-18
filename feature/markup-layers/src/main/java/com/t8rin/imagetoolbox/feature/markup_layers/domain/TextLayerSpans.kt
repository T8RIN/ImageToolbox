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

package com.t8rin.imagetoolbox.feature.markup_layers.domain

import androidx.compose.ui.text.TextRange
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType.Text
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType.Text.Span

internal fun Text.styledRanges(): List<Span> = buildList {
    val base = Span(0, text.length, decorations.toSet(), font = font)
    var start = 0
    spans.forEach { span ->
        if (start < span.start) add(base.copy(start = start, end = span.start))
        add(span)
        start = span.end
    }
    if (start < text.length) add(base.copy(start = start))
}

internal fun Text.withSpans(ranges: List<Span>): Text {
    val base = Span(0, 0, decorations.toSet(), font = font)
    return copy(
        spans = buildList {
            ranges.forEach { span ->
                if (span.copy(start = 0, end = 0) == base) {
                    return@forEach
                }
                val previous = lastOrNull()
                if (previous?.end == span.start && previous.copy(
                        start = span.start,
                        end = span.end
                    ) == span
                ) {
                    set(lastIndex, previous.copy(end = span.end))
                } else add(span)
            }
        }
    )
}

internal fun Text.styleSelection(
    selection: TextRange,
    transform: (Span) -> Span
): Text {
    val start = selection.min
    val end = selection.max
    if (start == end) return this

    return withSpans(
        buildList {
            styledRanges().forEach { span ->
                if (span.end <= start || span.start >= end) {
                    add(span)
                } else {
                    if (span.start < start) add(span.copy(end = start))
                    add(
                        transform(
                            span.copy(
                                start = maxOf(start, span.start),
                                end = minOf(end, span.end)
                            )
                        )
                    )
                    if (span.end > end) add(span.copy(start = end))
                }
            }
        }
    )
}

private val underlines = setOf(
    DomainTextDecoration.Underline,
    DomainTextDecoration.DoubleUnderline,
    DomainTextDecoration.WavyUnderline
)

internal fun Text.spanAtCursor(offset: Int): Span? = spans.firstOrNull {
    (offset > it.start || offset == 0 && it.start == 0) && offset <= it.end
}

internal fun Span.toggleDecoration(
    decoration: DomainTextDecoration,
    enabled: Boolean
): Span {
    if (!enabled) return copy(decorations = decorations - decoration)

    val updated = when (decoration) {
        in underlines -> decorations - underlines
        DomainTextDecoration.Superscript -> decorations - DomainTextDecoration.Subscript
        DomainTextDecoration.Subscript -> decorations - DomainTextDecoration.Superscript
        else -> decorations
    }
    return copy(decorations = updated + decoration)
}

internal fun Text.toggleDecoration(
    selection: TextRange,
    decoration: DomainTextDecoration,
    enabled: Boolean
): Text {
    fun Span.toggle() = toggleDecoration(decoration, enabled)

    if (!selection.collapsed) return styleSelection(selection) { it.toggle() }

    val base = Span(0, text.length, decorations.toSet())
    return copy(
        decorations = base.toggle().decorations.toList()
    ).withSpans(spans.map { it.toggle() })
}

internal fun Text.withTextColor(value: Int) = copy(
    color = value,
    gradientPalette = null
).withSpans(spans.map { it.copy(color = null, gradientPalette = null) })

internal fun Text.replaceText(
    value: String,
    selection: TextRange,
    cursor: Int,
    typingStyle: Span? = null
): Text {
    if (value == text || spans.isEmpty() && typingStyle == null) return copy(text = value)

    // Limit the common prefix to the edit so repeated letters keep their own styles.
    val start = minOf(text.commonPrefixWith(value).length, selection.min, cursor)
    val delta = value.length - text.length
    var end = text.length
    while (end > maxOf(start, selection.max) && end + delta > maxOf(start, cursor) &&
        text[end - 1] == value[end + delta - 1]
    ) {
        end--
    }
    val inserted = if (start == end) {
        typingStyle ?: spanAtCursor(start)
    } else spans.firstOrNull { start in it.start until it.end }

    return copy(text = value).withSpans(
        buildList {
            spans.forEach { span ->
                if (span.start < start) add(span.copy(end = minOf(span.end, start)))
            }
            if (inserted != null && end + delta > start) {
                add(inserted.copy(start = start, end = end + delta))
            }
            spans.forEach { span ->
                if (span.end > end) {
                    add(span.copy(start = maxOf(span.start, end) + delta, end = span.end + delta))
                }
            }
        }
    )
}