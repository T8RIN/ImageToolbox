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

package com.t8rin.imagetoolbox.feature.pdf_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class PdfMarkup(
    val mode: PdfMarkupMode = PdfMarkupMode.Draw,
    val pathMode: DrawPathMode = DrawPathMode.Free,
    val color: Int,
    val size: Float,
    val points: List<OffsetModel>,
    val text: String = "",
    val selection: List<PdfMarkupPage.Word> = emptyList(),
    val sourceIndex: Int? = null,
    val gradientPalette: GradientPalette? = null,
    val gradientGeometry: GradientGeometry = GradientGeometry(),
    val gradientLength: Float = 1f,
    val isGradientMirrored: Boolean = false
) {
    val opacity: Float
        get() = (color ushr 24) / 255f

    val fillPalette =
        if (pathMode.isFilled) gradientPalette else pathMode.outlinedFillGradientPalette

    val fillColor = when {
        fillPalette != null -> null
        pathMode.isFilled -> color
        else -> pathMode.outlinedFillColor?.colorInt
    }

    val paths: List<List<OffsetModel>> = when (pathMode) {
        is DrawPathMode.PointingArrow -> arrowPaths(
            angle = pathMode.angle,
            sizeScale = pathMode.sizeScale
        )

        is DrawPathMode.LinePointingArrow -> arrowPaths(
            angle = pathMode.angle,
            sizeScale = pathMode.sizeScale
        )

        is DrawPathMode.DoublePointingArrow -> arrowPaths(
            angle = pathMode.angle,
            sizeScale = pathMode.sizeScale,
            double = true
        )

        is DrawPathMode.DoubleLinePointingArrow -> arrowPaths(
            angle = pathMode.angle,
            sizeScale = pathMode.sizeScale,
            double = true
        )

        else -> listOf(points)
    }

    private fun arrowPaths(
        angle: Float,
        sizeScale: Float,
        double: Boolean = false
    ) = buildList {
        val length = this@PdfMarkup.size * sizeScale
        add(points)
        points.asReversed().arrowHead(
            length = length,
            angle = angle
        )?.let(::add)
        if (double) {
            points.arrowHead(
                length = length,
                angle = angle
            )?.let(::add)
        }
    }

    val bounds: RectModel = if (selection.isNotEmpty()) {
        RectModel(
            left = selection.minOf { it.bounds.left },
            top = selection.minOf { it.bounds.top },
            right = selection.maxOf { it.bounds.right },
            bottom = selection.maxOf { it.bounds.bottom }
        )
    } else {
        RectModel(
            left = paths.minOf { path -> path.minOf { it.x } },
            top = paths.minOf { path -> path.minOf { it.y } },
            right = paths.maxOf { path -> path.maxOf { it.x } },
            bottom = paths.maxOf { path -> path.maxOf { it.y } }
        )
    }
}

private fun List<OffsetModel>.arrowHead(
    length: Float,
    angle: Float
): List<OffsetModel>? {
    val tip = first()
    var remaining = length
    var base = tip
    for (index in 1 until size) {
        val point = this[index]
        val dx = point.x - base.x
        val dy = point.y - base.y
        val distance = hypot(dx, dy)
        if (distance >= remaining) {
            base = OffsetModel(
                x = base.x + dx * remaining / distance,
                y = base.y + dy * remaining / distance
            )
            break
        }
        remaining -= distance
        base = point
    }
    if (base == tip) return null

    val radians = angle * PI / 180
    val dx = tip.x - base.x
    val dy = tip.y - base.y
    val cos = cos(radians).toFloat()
    val sin = sin(radians).toFloat()
    val x = tip.x + dx * cos
    val y = tip.y + dy * cos
    return listOf(
        OffsetModel(x - dy * sin, y + dx * sin),
        tip,
        OffsetModel(x + dy * sin, y - dx * sin)
    )
}