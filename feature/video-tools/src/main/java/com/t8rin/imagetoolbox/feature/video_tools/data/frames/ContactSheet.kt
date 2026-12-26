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

package com.t8rin.imagetoolbox.feature.video_tools.data.frames

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.input.maxMediaBufferSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import kotlin.math.roundToInt

internal class ContactSheet(
    info: VideoInfo,
    private val params: VideoParams.ContactSheet,
    maxSize: Int = Int.MAX_VALUE,
    extension: String? = null
) {
    private val available = with(params) { width - margin * 2 - spacing * (columns - 1) }
    private val cellWidth = (available / params.columns).also { require(it > 0) }
    val cellHeight = (cellWidth * info.height.toFloat() / info.width).roundToInt().coerceAtLeast(1)
    private val fullHeight = with(params) {
        margin * 2L + rows * cellHeight.toLong() + spacing * (rows - 1)
    }
    private val scale = minOf(1f, maxSize.toFloat() / maxOf(params.width.toLong(), fullHeight))
    private val bitmapWidth = (params.width * scale).roundToInt().coerceAtLeast(1)
    private val bitmapHeight = (fullHeight * scale).roundToInt().coerceAtLeast(1)

    init {
        if (extension.equals("jpg", true) || extension.equals("jpeg", true)) {
            require(maxOf(bitmapWidth, bitmapHeight) <= UShort.MAX_VALUE.toInt()) {
                getString(R.string.data_is_too_large)
            }
        }
        require(bitmapWidth.toLong() * bitmapHeight * 4 <= maxMediaBufferSize()) {
            getString(R.string.oom_description)
        }
    }

    val bitmap = createBitmap(bitmapWidth, bitmapHeight)
    private val canvas = Canvas(bitmap).apply {
        scale(scale, scale)
        drawColor(params.background)
    }
    private val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val withMillis = params.range.resolve(info).let { [start, end] ->
        end - start < params.columns * params.rows * 1000L
    }
    private val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.MONOSPACE
        textSize = minOf(cellWidth / (if (withMillis) 9f else 7f), cellHeight / 10f)
        textAlign = Paint.Align.RIGHT
        setShadowLayer(textSize * 0.15f, 0f, textSize * 0.05f, Color.BLACK)
    }

    fun draw(index: Int, time: Long, frame: Bitmap) = with(params) {
        val column = index % columns
        val top = margin + index / columns * (cellHeight + spacing)
        val left = margin + column * spacing + available * column / columns
        val right = margin + column * spacing + available * (column + 1) / columns
        val rect = Rect(left, top, right, top + cellHeight)
        canvas.drawBitmap(frame, null, rect, imagePaint)
        if (timestamps) {
            val padding = timePaint.textSize / 2f
            canvas.drawText(
                time.videoTime(withMillis),
                right - padding,
                rect.bottom - padding,
                timePaint
            )
        }
    }
}