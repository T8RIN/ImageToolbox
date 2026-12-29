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

package com.watermark.androidwm

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlin.math.roundToInt

sealed interface Watermark {

    fun asBitmap(background: Bitmap): Bitmap

    class Image(
        private val image: Bitmap,
        private val size: Float
    ) : Watermark {
        override fun asBitmap(background: Bitmap): Bitmap =
            image.resize().scaleToBackground(background, size)
    }

    class Text(
        val text: String,
        private val size: Float,
        private val alpha: Int,
        private val color: Int,
        private val backgroundColor: Int,
        private val typeface: Typeface?
    ) : Watermark {

        override fun asBitmap(background: Bitmap): Bitmap {
            val paint = TextPaint().apply {
                color = this@Text.color
                if (this@Text.alpha in 0..255) alpha = this@Text.alpha
                textSize = size * 200
                typeface = this@Text.typeface
                isAntiAlias = true
                strokeWidth = 5f
            }
            val baseline = (-paint.ascent() + 1f).toInt()
            val bounds = Rect()
            paint.getTextBounds(text, 0, text.length, bounds)
            val textWidth = paint.measureText(text).toInt()
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, textWidth)
                .setLineSpacing(2f, 2f)
                .setIncludePad(false)
                .build()
            val width = (bounds.width() + 20).coerceAtMost(textWidth)
            val height = (baseline + paint.descent() + 3).toInt() * layout.lineCount
            val bitmap = if (width > 0 && height > 0) {
                createBitmap(width, height)
            } else createBitmap(1, 1)

            return bitmap.applyCanvas {
                density = Bitmap.DENSITY_NONE
                drawColor(backgroundColor)
                layout.draw(this)
            }.scaleToBackground(background, size)
        }
    }
}

internal fun Bitmap.resize(): Bitmap {
    val ratio = 1024f / maxOf(width, height)
    return scale(
        width = (width * ratio).roundToInt(),
        height = (height * ratio).roundToInt()
    )
}

private fun Bitmap.scaleToBackground(
    background: Bitmap,
    size: Float
): Bitmap {
    val scale = background.width * size / width
    return Bitmap.createBitmap(
        this, 0, 0, width, height,
        Matrix().apply { setScale(scale, scale) }, true
    )
}