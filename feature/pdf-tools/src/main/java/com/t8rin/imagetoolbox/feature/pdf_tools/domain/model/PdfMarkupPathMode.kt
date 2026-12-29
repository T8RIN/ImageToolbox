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

import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal val DrawPathMode.isFreehand: Boolean
    get() = this == DrawPathMode.Free || this == DrawPathMode.Lasso ||
            this is DrawPathMode.PointingArrow || this is DrawPathMode.DoublePointingArrow

internal val DrawPathMode.isArrow: Boolean
    get() = this is DrawPathMode.PointingArrow || this is DrawPathMode.DoublePointingArrow ||
            this is DrawPathMode.LinePointingArrow || this is DrawPathMode.DoubleLinePointingArrow

internal val DrawPathMode.isPdfPolygon: Boolean
    get() = when (this) {
        is DrawPathMode.Rect -> rotationDegrees != 0 || cornerRadius != 0f
        is DrawPathMode.OutlinedRect -> rotationDegrees != 0 || cornerRadius != 0f
        is DrawPathMode.Polygon, is DrawPathMode.OutlinedPolygon,
        is DrawPathMode.Star, is DrawPathMode.OutlinedStar,
        DrawPathMode.Triangle, is DrawPathMode.OutlinedTriangle, DrawPathMode.Lasso -> true

        else -> false
    }

internal fun DrawPathMode.createPoints(stroke: List<OffsetModel>): List<OffsetModel> {
    if (!isPdfPolygon || this == DrawPathMode.Lasso) return stroke
    val start = stroke.first()
    val end = stroke.last()
    val cx = (start.x + end.x) / 2f
    val cy = (start.y + end.y) / 2f
    val rx = abs(end.x - start.x) / 2f
    val ry = abs(end.y - start.y) / 2f
    val radius = minOf(rx, ry)

    fun polygon(
        vertices: Int,
        rotation: Int,
        regular: Boolean,
        innerRadius: Float? = null
    ): List<OffsetModel> {
        val count = if (innerRadius == null) vertices else vertices * 2
        val width = if (regular) radius else rx
        val height = if (regular) radius else ry
        return List(count) { index ->
            val angle = 2 * PI * index / count + rotation * PI / 180
            val factor = if (index % 2 == 1) innerRadius ?: 1f else 1f
            OffsetModel(
                x = cx - width * factor * sin(angle).toFloat(),
                y = cy + height * factor * cos(angle).toFloat()
            )
        }
    }

    fun rectangle(
        rotation: Int,
        cornerRadius: Float
    ): List<OffsetModel> = buildList {
        val corner = radius * 2f * cornerRadius
        val cos = cos(rotation * PI / 180).toFloat()
        val sin = sin(rotation * PI / 180).toFloat()
        val steps = if (corner == 0f) 0 else 16
        val stepAngle = if (steps == 0) 0.0 else PI / (2 * steps)
        repeat(4) { side ->
            val centerX = if (side == 0 || side == 3) rx - corner else corner - rx
            val centerY = if (side < 2) ry - corner else corner - ry
            for (step in 0..steps) {
                val angle = side * PI / 2 + step * stepAngle
                val x = centerX + corner * cos(angle).toFloat()
                val y = centerY + corner * sin(angle).toFloat()
                add(
                    OffsetModel(
                        x = cx + x * cos - y * sin,
                        y = cy + y * cos + x * sin
                    )
                )
            }
        }
    }

    return when (this) {
        is DrawPathMode.Rect -> rectangle(
            rotation = rotationDegrees,
            cornerRadius = cornerRadius
        )

        is DrawPathMode.OutlinedRect -> rectangle(
            rotation = rotationDegrees,
            cornerRadius = cornerRadius
        )

        is DrawPathMode.Polygon -> polygon(
            vertices = vertices,
            rotation = rotationDegrees,
            regular = isRegular
        )

        is DrawPathMode.OutlinedPolygon -> polygon(
            vertices = vertices,
            rotation = rotationDegrees,
            regular = isRegular
        )

        is DrawPathMode.Star -> polygon(
            vertices = vertices,
            rotation = rotationDegrees,
            regular = isRegular,
            innerRadius = innerRadiusRatio
        )

        is DrawPathMode.OutlinedStar -> polygon(
            vertices = vertices,
            rotation = rotationDegrees,
            regular = isRegular,
            innerRadius = innerRadiusRatio
        )

        else -> listOf(start, OffsetModel(end.x, start.y), OffsetModel(cx, end.y))
    }
}