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
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType.Text.Decoration
import org.junit.Assert.assertEquals
import org.junit.Test

class TextLayerSpansTest {

    private val text = Text.Default.copy(text = "one two three")
    private val word = TextRange(4, 7)
    private val bold = text.toggleDecoration(word, Decoration.Bold, true)

    @Test
    fun overlappingStylesSplitAndMerge() {
        val selection = TextRange(9, 5)
        val styled = bold.styleSelection(selection) { it.copy(highlight = 42) }
        assertEquals(
            listOf(
                Text.Span(4, 5, setOf(Decoration.Bold)),
                Text.Span(5, 7, setOf(Decoration.Bold), highlight = 42),
                Text.Span(7, 9, emptySet(), highlight = 42)
            ),
            styled.spans
        )
        assertEquals(bold, styled.styleSelection(selection) { it.copy(highlight = null) })
    }

    @Test
    fun changesOneUnderlineWithoutRemovingTheOverline() {
        val styled = text.toggleDecoration(TextRange.Zero, Decoration.Underline, true)
            .toggleDecoration(word, Decoration.Overline, true)
            .toggleDecoration(word, Decoration.WavyUnderline, true)
            .toggleDecoration(word, Decoration.DoubleUnderline, true)
        assertEquals(
            setOf(Decoration.Overline, Decoration.DoubleUnderline),
            styled.spans.single().decorations
        )
        assertEquals(listOf(Decoration.Underline), styled.decorations)
    }

    @Test
    fun editsBeforeInsideAndAcrossAWordKeepTheRemainingStyles() {
        val inserted = bold.replaceText("a one two three", TextRange.Zero, 2)
        assertEquals(Text.Span(6, 9, setOf(Decoration.Bold)), inserted.spans.single())
        val inside = inserted.replaceText("a one twoo three", TextRange(8), 9)
        assertEquals(Text.Span(6, 10, setOf(Decoration.Bold)), inside.spans.single())
        val replaced = inside.replaceText("a one 2 three", TextRange(6, 10), 7)
        assertEquals(Text.Span(6, 7, setOf(Decoration.Bold)), replaced.spans.single())
        assertEquals(
            emptyList<Text.Span>(),
            replaced.replaceText("a three", TextRange(2, 8), 2).spans
        )
    }

    @Test
    fun keepsTheSelectionStyleWhenTypingAReplacementOneLetterAtATime() {
        var updated = bold.replaceText("one W three", word, 5)
        for (letter in "ave") {
            val cursor = updated.text.indexOf(" three")
            val value = updated.text.replaceRange(cursor, cursor, letter.toString())
            updated = updated.replaceText(value, TextRange(cursor), cursor + 1)
        }
        assertEquals("one Wave three", updated.text)
        assertEquals(Text.Span(4, 8, setOf(Decoration.Bold)), updated.spans.single())
    }

    @Test
    fun cursorUsesTheStyleImmediatelyBeforeIt() {
        val span = bold.spans.single()
        assertEquals(span, bold.spanAtCursor(5))
        assertEquals(span, bold.spanAtCursor(7))
        assertEquals(null, bold.spanAtCursor(8))
        val italic = bold.toggleDecoration(TextRange(7, 9), Decoration.Italic, true)
        assertEquals(span, italic.spanAtCursor(7))
        assertEquals(italic.spans.last(), italic.spanAtCursor(8))
    }

    @Test
    fun turnsOffFormattingForNewLettersOnly() {
        val plain = bold.spans.single().toggleDecoration(Decoration.Bold, false)
        val end = bold.replaceText("one two! three", TextRange(7), 8, plain)
        assertEquals(bold.spans, end.spans)
        assertEquals(null, end.spanAtCursor(8))

        val inside = bold.replaceText("one t!wo three", TextRange(5), 6, plain)
        assertEquals(
            listOf(
                Text.Span(4, 5, setOf(Decoration.Bold)),
                Text.Span(6, 8, setOf(Decoration.Bold))
            ), inside.spans
        )
        assertEquals(
            inside.spans, inside.replaceText("one t!!wo three", TextRange(6), 7)
                .replaceText("one t!wo three", TextRange(7), 6).spans
        )
    }

    @Test
    fun deletesTheSelectedOccurrenceOfRepeatedText() {
        val styled =
            text.copy(text = "aaaa").toggleDecoration(TextRange(1, 2), Decoration.Bold, true)
        assertEquals(emptyList<Text.Span>(), styled.replaceText("aaa", TextRange(2), 1).spans)
        assertEquals(styled.spans, styled.replaceText("aaa", TextRange(4), 3).spans)
    }
}