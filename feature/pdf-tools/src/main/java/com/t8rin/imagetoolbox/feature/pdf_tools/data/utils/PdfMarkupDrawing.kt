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

package com.t8rin.imagetoolbox.feature.pdf_tools.data.utils

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.GradientStrokeCache
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.drawOutlinedFill
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.drawPathWithGradient
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isArrow
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isFreehand
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isPdfPolygon

internal fun Path.addMarkup(
    mode: DrawPathMode,
    bounds: RectModel,
    paths: List<List<OffsetModel>>
) {
    when {
        mode == DrawPathMode.Oval || mode is DrawPathMode.OutlinedOval ->
            addOval(bounds.left, bounds.top, bounds.right, bounds.bottom, Path.Direction.CW)

        mode.isPdfPolygon || mode.isFreehand || mode.isArrow || mode == DrawPathMode.Line -> {
            paths.forEach { points ->
                val start = points.firstOrNull() ?: return@forEach
                moveTo(start.x, start.y)
                for (index in 1 until points.size) {
                    val point = points[index]
                    lineTo(point.x, point.y)
                }
            }
            if (mode.isPdfPolygon) close()
        }

        else -> addRect(bounds.left, bounds.top, bounds.right, bounds.bottom, Path.Direction.CW)
    }
}

internal fun Paint.setStroke(
    mode: PdfMarkupMode,
    pathMode: DrawPathMode,
    width: Float
) {
    style = Paint.Style.STROKE
    strokeWidth = width
    strokeCap = when {
        mode == PdfMarkupMode.Marker && pathMode == DrawPathMode.Free -> Paint.Cap.SQUARE
        pathMode.isFreehand || pathMode.isArrow -> Paint.Cap.ROUND
        else -> Paint.Cap.BUTT
    }
    strokeJoin = if (pathMode.isSharpEdge) Paint.Join.MITER else Paint.Join.ROUND
}

internal fun Canvas.drawMarkupPath(
    mark: PdfMarkup,
    pageSize: IntegerSize,
    scale: Float,
    cache: GradientStrokeCache? = null
) {
    val path = Path().apply {
        addMarkup(
            mode = mark.pathMode,
            bounds = mark.bounds,
            paths = mark.paths
        )
        if (scale != 1f) transform(Matrix().apply { setScale(scale, scale) })
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mark.color
        if (!mark.pathMode.isFilled) {
            setStroke(
                mode = mark.mode,
                pathMode = mark.pathMode,
                width = mark.size * scale
            )
        }
    }
    if (mark.pathMode is DrawPathMode.Outlined) {
        drawOutlinedFill(
            path = path,
            strokePaint = paint,
            mode = mark.pathMode,
            alpha = mark.opacity
        )
    }
    drawPathWithGradient(
        path = path,
        paint = paint,
        palette = mark.gradientPalette,
        isFilled = mark.pathMode.isFilled,
        canvasSize = pageSize,
        cache = cache,
        gradientLength = mark.gradientLength,
        isGradientMirrored = mark.isGradientMirrored,
        gradientGeometry = mark.gradientGeometry
    )
}