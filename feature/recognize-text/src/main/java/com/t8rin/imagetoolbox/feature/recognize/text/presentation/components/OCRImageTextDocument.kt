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

package com.t8rin.imagetoolbox.feature.recognize.text.presentation.components

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.withStyle
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

internal object OCRImageTextDocument {

    const val FONT_SIZE_RATIO = 0.8f

    private val bbox = Regex("""(?:^|;\s*)bbox\s+(-?\d+)\s+(-?\d+)\s+(-?\d+)\s+(-?\d+)""")

    fun read(bitmap: Bitmap, hocr: String): List<Line> {
        val page = Jsoup.parse(hocr).selectFirst(".ocr_page") ?: return emptyList()
        val pageBounds =
            page.bounds() ?: Rect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        val paint = Paint()
        val scaleX = bitmap.width / pageBounds.width
        val scaleY = bitmap.height / pageBounds.height

        return page.select(".ocrx_word, .ocr_word").mapNotNull { element ->
            val bounds = element.bounds()?.intersect(pageBounds)?.takeUnless(Rect::isEmpty)
                ?: return@mapNotNull null
            val text = element.text().takeIf(String::isNotBlank) ?: return@mapNotNull null
            val line = element.closest(".ocr_line, .ocrx_line, .ocr_header")
            (line ?: element) to Word(bounds, text)
        }.groupBy(
            keySelector = { (line, _) -> line },
            valueTransform = { (_, word) -> word }
        ).values.map { words ->
            val bounds = Rect(
                left = words.minOf { it.bounds.left },
                top = words.minOf { it.bounds.top },
                right = words.maxOf { it.bounds.right },
                bottom = words.maxOf { it.bounds.bottom }
            )
            val rtl = words.first().bounds.left > words.last().bounds.left
            paint.textSize = bounds.height * scaleY * FONT_SIZE_RATIO

            fun scaledText(text: String, width: Float) = SpanStyle(
                textGeometricTransform = TextGeometricTransform(
                    scaleX = width * scaleX / paint.measureText(text).coerceAtLeast(1f)
                )
            )

            val text = buildAnnotatedString {
                words.forEachIndexed { index, word ->
                    if (index > 0) {
                        val previous = words[index - 1].bounds
                        val gap = if (rtl) previous.left - word.bounds.right
                        else word.bounds.left - previous.right
                        withStyle(scaledText(" ", gap.coerceAtLeast(0f))) {
                            append(' ')
                        }
                    }
                    withStyle(scaledText(word.text, word.bounds.width)) {
                        append(word.text)
                    }
                }
            }
            Line(
                text = text,
                bounds = Rect(
                    left = (bounds.left - pageBounds.left) / pageBounds.width,
                    top = (bounds.top - pageBounds.top) / pageBounds.height,
                    right = (bounds.right - pageBounds.left) / pageBounds.width,
                    bottom = (bounds.bottom - pageBounds.top) / pageBounds.height
                ),
                direction = when {
                    words.size == 1 -> TextDirection.ContentOrLtr
                    rtl -> TextDirection.Rtl
                    else -> TextDirection.Ltr
                }
            )
        }
    }

    private fun Element.bounds(): Rect? {
        val groups = bbox.find(attr("title"))?.groupValues ?: return null
        val left = groups[1].toIntOrNull() ?: return null
        val top = groups[2].toIntOrNull() ?: return null
        val right = groups[3].toIntOrNull() ?: return null
        val bottom = groups[4].toIntOrNull() ?: return null
        return Rect(
            left = left.toFloat(),
            top = top.toFloat(),
            right = right.toFloat(),
            bottom = bottom.toFloat()
        ).takeUnless(Rect::isEmpty)
    }

    data class Line(
        val text: AnnotatedString,
        val bounds: Rect,
        val direction: TextDirection
    )

    private data class Word(val bounds: Rect, val text: String)
}