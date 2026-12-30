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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.ui.graphics.asComposePath
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal fun Canvas.drawPhoto(
    photo: Bitmap?,
    mask: Path,
    config: WidgetConfig,
    background: Int,
    border: Paint?
) {
    drawColor(background)
    if (photo != null) {
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = config.photoFilter()
        }
        val matrix = config.photoMatrix(
            photo = photo,
            mask = mask
        )
        drawBitmap(photo, matrix, paint)
    }
    if (border != null && border.strokeWidth > 0f) {
        val width = min(border.strokeWidth, mask.asComposePath().getBounds().minDimension / 4)
        drawPath(mask, Paint(border).apply { strokeWidth = width * 2 })
    }

    mask.toggleInverseFillType()
    drawPath(
        mask,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
    )
}

private fun WidgetConfig.photoMatrix(
    photo: Bitmap,
    mask: Path
): Matrix {
    val matrix = Matrix()
    val width = photo.width.toFloat()
    val height = photo.height.toFloat()
    matrix.setTranslate(-width / 2, -height / 2)

    if (fit) {
        val bounds = mask.asComposePath().getBounds()
        val angle = Math.toRadians(photoRotation.toDouble())
        val x = abs(cos(angle)).toFloat()
        val y = abs(sin(angle)).toFloat()
        val rotatedWidth = width * x + height * y
        val rotatedHeight = width * y + height * x
        val scale = min(bounds.width / rotatedWidth, bounds.height / rotatedHeight) * zoom
        matrix.postScale(scale, scale)
        matrix.postRotate(photoRotation)
        matrix.postTranslate(
            bounds.center.x + abs(bounds.width - rotatedWidth * scale) * offsetX / 2,
            bounds.center.y + abs(bounds.height - rotatedHeight * scale) * offsetY / 2
        )
    } else {
        // Fit the entire mask in photo coordinates so rotating never uncovers an edge.
        val bounds = Path(mask).apply {
            transform(Matrix().apply { setRotate(-photoRotation) })
        }.asComposePath().getBounds()
        val scale = max(bounds.width / width, bounds.height / height) * zoom
        matrix.postScale(scale, scale)
        matrix.postTranslate(
            bounds.center.x + (width * scale - bounds.width) * offsetX / 2,
            bounds.center.y + (height * scale - bounds.height) * offsetY / 2
        )
        matrix.postRotate(photoRotation)
    }
    return matrix
}

private fun WidgetConfig.photoFilter(): ColorMatrixColorFilter? {
    if (saturation == 1f && contrast == 1f && brightness == 0f) return null
    val shift = brightness * 255f + (1 - contrast) * 127.5f
    val matrix = ColorMatrix().apply {
        setSaturation(saturation)
        postConcat(
            ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, shift,
                    0f, contrast, 0f, 0f, shift,
                    0f, 0f, contrast, 0f, shift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    return ColorMatrixColorFilter(matrix)
}