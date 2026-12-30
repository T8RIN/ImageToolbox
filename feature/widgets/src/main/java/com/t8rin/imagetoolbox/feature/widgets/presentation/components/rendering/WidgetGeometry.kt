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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import com.t8rin.imagetoolbox.core.ui.utils.helper.rotate
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PhotoLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.RandomShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class WidgetTarget(
    val bounds: Rect,
    val toolIndex: Int? = null,
    val photoIndex: Int? = null
) {
    fun normalized(size: Size) = copy(
        bounds = Rect(
            left = bounds.left / size.width,
            top = bounds.top / size.height,
            right = bounds.right / size.width,
            bottom = bounds.bottom / size.height
        )
    )
}

internal data class WidgetGeometry(
    val targets: List<WidgetTarget>,
    val pageCount: Int,
    val container: Rect? = null,
    val rotation: Float = 0f
)

internal val WidgetConfig.pageSize: Int
    get() = when (layout) {
        WidgetLayout.Single, WidgetLayout.Photo, WidgetLayout.Slideshow, WidgetLayout.PhotoGrid -> 1
        WidgetLayout.Grid -> {
            val cells = columns * rows
            if (tools.size > cells) (cells - 1).coerceAtLeast(1) else cells
        }

        WidgetLayout.Featured -> if (tools.size > 5) 4 else 5
        WidgetLayout.Flower, WidgetLayout.Triangle, WidgetLayout.Star,
        WidgetLayout.Oval, WidgetLayout.Polygon, WidgetLayout.Capsule -> {
            val panel = requireNotNull(toolLayout)
            if (tools.size > panel.capacity) panel.centers.lastIndex else panel.capacity
        }

        WidgetLayout.Honeycomb -> 6
        WidgetLayout.Line, WidgetLayout.Arc, WidgetLayout.Zigzag,
        WidgetLayout.Mosaic, WidgetLayout.PhotoTools -> if (tools.size > 6) 5 else 6
    }

internal fun WidgetConfig.featuredPosition(index: Int): Int {
    val position = index % pageSize
    return if (position == pageSize - 1 || index == tools.lastIndex) 4 else position
}

private val gridShapes = listOf(10, 0, 7, 1)
private val mosaicShapes = listOf(11, 4, 6, 1, 5, 7)
private val mosaicWeights = listOf(5, 3, 4)
private val photoToolShapes = listOf(11, 6, 0, 1, 12, 5)

internal fun WidgetConfig.mosaicPosition(index: Int): Int {
    val position = index % pageSize
    return if (pageSize == 5 && position == 4) 5 else position
}

internal fun WidgetConfig.toolShapeSelection(index: Int): Int = tools[index].shape ?: when {
    shape == RandomShape || shape >= 0 -> shape
    layout == WidgetLayout.Grid && columns == 2 && rows == 2 -> gridShapes[index % 4]
    layout == WidgetLayout.Featured -> 3 + featuredPosition(index)
    layout == WidgetLayout.Honeycomb -> 9
    layout == WidgetLayout.Mosaic -> mosaicShapes[mosaicPosition(index)]
    layout == WidgetLayout.Zigzag -> if (index % pageSize % 2 == 0) 10 else 5
    layout == WidgetLayout.PhotoTools -> photoToolShapes[index % pageSize]
    else -> 0
}

internal fun WidgetConfig.toolShape(index: Int): Int = resolveShape(
    selection = toolShapeSelection(index),
    index = if (layout == WidgetLayout.PhotoTools) index + 1 else index
)

internal fun WidgetConfig.resolvedPhotoShape(page: Int): Int {
    val index = photoIndex(page)
    return resolveShape(
        selection = when {
            layout == WidgetLayout.PhotoTools -> photoShape
            layout.multiplePhotos -> photos.getOrNull(index)?.shape ?: shape
            else -> shape
        },
        index = if (layout.multiplePhotos) index else 0
    )
}

internal fun WidgetConfig.geometry(
    size: Size,
    page: Int,
    borderWidth: Float = 0f
): WidgetGeometry {
    val bounds = Rect(Offset.Zero, size)
    if (layout == WidgetLayout.Photo || layout == WidgetLayout.Slideshow) {
        return WidgetGeometry(
            targets = emptyList(),
            pageCount = 1
        )
    }
    if (layout == WidgetLayout.PhotoGrid) {
        val scaled = size * scale
        return photoGrid(Rect(size.center - scaled.center, scaled))
    }
    if (layout == WidgetLayout.Single) {
        return WidgetGeometry(
            targets = if (tools.isEmpty()) emptyList() else listOf(
                WidgetTarget(
                    bounds = bounds,
                    toolIndex = 0
                )
            ),
            pageCount = 1
        )
    }

    val capacity = pageSize
    val pages = ((tools.size + capacity - 1) / capacity).coerceAtLeast(1)
    val start = page.mod(pages) * capacity
    val indices = start until min(start + capacity, tools.size)
    val targets = mutableListOf<WidgetTarget>()
    val landscape = size.width >= size.height

    if (layout == WidgetLayout.PhotoTools) {
        val scaled = size * scale
        val container = Rect(size.center - scaled.center, scaled).deflate(borderWidth / 2)
        val content = container.deflate(container.minDimension * 0.05f + borderWidth / 2)
        val count = if (pages > 1) 6 else indices.count()
        if (count == 0) {
            return WidgetGeometry(
                targets = listOf(
                    WidgetTarget(
                        bounds = content,
                        photoIndex = 0
                    )
                ),
                pageCount = pages,
                container = container
            )
        }

        val cols = if (count <= 3) 1 else 2
        val lines = (count + cols - 1) / cols
        val cellGap = content.minDimension * 0.02f * spacing
        val panel = min(
            content.maxDimension * 0.46f,
            (content.minDimension + cellGap) * cols / lines - cellGap
        )
        val gap = content.minDimension * 0.035f * spacing
        val [photo, buttons] = content.split(
            length = content.maxDimension - gap - panel,
            gap = gap
        )
        targets += WidgetTarget(
            bounds = photo,
            photoIndex = 0
        )
        val cells = buttons.cells(
            count = count,
            columns = if (landscape) cols else lines,
            gap = cellGap
        )
        indices.forEach {
            targets += WidgetTarget(
                bounds = cells[it - start],
                toolIndex = it
            )
        }
        if (pages > 1) targets += WidgetTarget(cells.last())
        return WidgetGeometry(
            targets = targets,
            pageCount = pages,
            container = container
        )
    }

    if (layout == WidgetLayout.Grid) {
        val split = pages > 1 && columns * rows == 1
        val cols = if (split && landscape) 2 else columns
        val lines = if (split && !landscape) 2 else rows

        fun cell(index: Int): Rect {
            val x = index % cols
            val y = index / cols
            return Rect(
                left = size.width * x / cols,
                top = size.height * y / lines,
                right = size.width * (x + 1) / cols,
                bottom = size.height * (y + 1) / lines
            )
        }

        indices.forEach {
            targets += WidgetTarget(
                bounds = cell(it - start),
                toolIndex = it
            )
        }
        if (pages > 1) targets += WidgetTarget(cell(capacity))
        return WidgetGeometry(
            targets = targets,
            pageCount = pages
        )
    }

    if (layout == WidgetLayout.Featured) {
        val side = min(size.minDimension, size.maxDimension / 2f)
        val left = (size.width - if (landscape) 2 * side else side) / 2f
        val top = (size.height - if (landscape) side else 2 * side) / 2f

        fun cell(position: Int): Rect {
            if (position == 4) {
                val x = if (landscape) left + side else left
                val y = if (landscape) top else top + side
                return Rect(x, y, x + side, y + side)
            }
            val x = left + (position % 2) * side / 2
            val y = top + (position / 2) * side / 2
            return Rect(x, y, x + side / 2, y + side / 2)
        }

        indices.forEach {
            targets += WidgetTarget(
                bounds = cell(featuredPosition(it)),
                toolIndex = it
            )
        }
        if (pages > 1) targets += WidgetTarget(cell(3))
        return WidgetGeometry(
            targets = targets,
            pageCount = pages
        )
    }

    if (layout == WidgetLayout.Mosaic) {
        val unit = min(size.maxDimension / 4, size.minDimension / 3)
        val cells = listOf(
            Rect(0f, 0f, 2f, 2f), Rect(2f, 0f, 3f, 1f), Rect(3f, 0f, 4f, 1f),
            Rect(0f, 2f, 1f, 3f), Rect(1f, 2f, 2f, 3f), Rect(2f, 1f, 4f, 3f)
        )

        fun cell(position: Int): Rect {
            val tile = cells[position]
            val offset = tile.center - Offset(2f, 1.5f)
            val point = if (landscape) offset else Offset(offset.y, offset.x)
            return Rect(size.center + point * unit, tile.width * unit / 2)
        }

        indices.forEach {
            targets += WidgetTarget(
                bounds = cell(mosaicPosition(it)),
                toolIndex = it
            )
        }
        if (pages > 1) targets += WidgetTarget(cell(4))
        return WidgetGeometry(
            targets = targets,
            pageCount = pages
        )
    }

    if (layout == WidgetLayout.Line || layout == WidgetLayout.Arc || layout == WidgetLayout.Zigzag) {
        val count = indices.count() + if (pages > 1) 1 else 0
        if (count == 0) {
            return WidgetGeometry(
                targets = emptyList(),
                pageCount = pages
            )
        }
        val points = List(count) { i ->
            val position = i - (count - 1) / 2f
            val point = when (layout) {
                WidgetLayout.Arc -> Offset(0f, -1.8f).rotate(position * 36.0)
                WidgetLayout.Zigzag -> Offset(position * 0.53f, (i % 2).toFloat())
                else -> Offset(position, 0f)
            }
            if (landscape) point else Offset(-point.y, point.x)
        }
        val extent = points.bounds()
        val unit = min(size.width / (extent.width + 1), size.height / (extent.height + 1))
        val radius = unit * points.touchDistance() * 0.498f
        points.forEachIndexed { i, point ->
            val center = size.center + (point - extent.center) * unit
            targets += WidgetTarget(
                bounds = Rect(center, radius),
                toolIndex = (start + i).takeIf { it in indices }
            )
        }
        return WidgetGeometry(
            targets = targets,
            pageCount = pages
        )
    }

    val panel = toolLayout
    val angle = rotation + when {
        !landscape && layout == WidgetLayout.Oval -> 90f
        else -> panel?.angle ?: 0f
    }
    val rotated = panel?.positions(angle) ?: List(6) {
        Offset(0f, -0.33f).rotate(angle + it * 60.0)
    } + Offset.Zero
    val flowerBounds = panel?.petalRadius?.let { rotated.bounds().inflate(it) }
    val side = when {
        layout == WidgetLayout.Oval -> {
            val axis = Offset(1f, 0f).rotate(angle.toDouble())
            val width = sqrt(axis.x * axis.x + axis.y * axis.y / 4)
            val height = sqrt(axis.y * axis.y + axis.x * axis.x / 4)
            min(
                (size.width * scale - borderWidth) / width,
                (size.height * scale - borderWidth) / height
            )
        }

        layout == WidgetLayout.Honeycomb -> size.minDimension * scale
        flowerBounds != null -> min(
            (size.width * scale - borderWidth) / flowerBounds.width,
            (size.height * scale - borderWidth) / flowerBounds.height
        )

        else -> size.minDimension * scale - borderWidth
    }

    val center = when {
        layout == WidgetLayout.Triangle -> size.center - rotated.bounds().center * side
        flowerBounds != null -> size.center - flowerBounds.center * side
        else -> size.center
    }
    val more = when {
        panel == null || pages > 1 && panel.more < 0 -> rotated.lastIndex
        else -> panel.more
    }
    val three = layout == WidgetLayout.Triangle && triangleTools == 3
    // The center and vertex hit boxes must fit along a diagonal at any rotation.
    val radius = if (three) side * 0.13f else rotated.touchDistance() * side * 0.498f
    var index = start
    rotated.forEachIndexed { position, point ->
        val hitRadius = if (three && position == more) side * 0.06f else radius
        val target = Rect(center + point * side, hitRadius)
        when {
            position == more -> targets += WidgetTarget(target)
            index in indices -> targets += WidgetTarget(
                bounds = target,
                toolIndex = index++
            )
        }
    }
    val container = when (layout) {
        WidgetLayout.Honeycomb -> null
        WidgetLayout.Oval -> Rect(center - Offset(side / 2, side / 4), Size(side, side / 2))
        else -> Rect(center, side / 2)
    }
    return WidgetGeometry(
        targets = targets,
        pageCount = pages,
        container = container,
        rotation = angle
    )
}

internal fun WidgetConfig.photoGrid(bounds: Rect): WidgetGeometry {
    val count = photos.size
    if (count == 0 || bounds.isEmpty) {
        return WidgetGeometry(
            targets = emptyList(),
            pageCount = 1
        )
    }
    val gap = bounds.minDimension * 0.03f * spacing
    val cells = when {
        count == 1 -> listOf(bounds)
        count == 2 && (photoLayout == PhotoLayout.Center || photoLayout == PhotoLayout.Mosaic) -> {
            bounds.cells(
                count = count,
                columns = count,
                gap = gap
            )
        }

        photoLayout == PhotoLayout.Grid -> bounds.cells(
            count = count,
            columns = columns.coerceIn(1, count),
            gap = gap
        )

        photoLayout == PhotoLayout.Row -> bounds.cells(
            count = count,
            columns = count,
            gap = gap
        )

        photoLayout == PhotoLayout.Column -> bounds.cells(
            count = count,
            columns = 1,
            gap = gap
        )

        photoLayout == PhotoLayout.Center -> bounds.centeredPhotos(
            count = count,
            gap = gap
        )

        photoLayout == PhotoLayout.Mosaic -> bounds.mosaic(
            count = count,
            gap = gap
        )

        else -> {
            val horizontal = photoLayout == PhotoLayout.Left || photoLayout == PhotoLayout.Right
            val reverse = photoLayout == PhotoLayout.Right || photoLayout == PhotoLayout.Bottom
            val length = (if (horizontal) bounds.width else bounds.height) - gap
            val fraction = if (reverse) 0.4f else 0.6f
            val [first, last] = bounds.split(
                length = length * fraction,
                gap = gap,
                horizontal = horizontal
            )
            val rest = if (reverse) first else last
            val cols = if (count == 3) {
                if (horizontal) 1 else 2
            } else rest.photoColumns(count - 1)
            listOf(if (reverse) last else first) + rest.cells(
                count = count - 1,
                columns = cols,
                gap = gap
            )
        }
    }
    return WidgetGeometry(
        targets = cells.mapIndexed { index, rect ->
            WidgetTarget(
                bounds = rect,
                photoIndex = index
            )
        },
        pageCount = 1
    )
}

private fun Rect.photoColumns(count: Int): Int =
    sqrt(count * width / height).roundToInt().coerceIn(1, count)

private fun Rect.centeredPhotos(
    count: Int,
    gap: Float
): List<Rect> {
    val horizontal = width >= height
    val side = (maxDimension - gap * 2) / 4
    val [first, rest] = split(
        length = side,
        gap = gap,
        horizontal = horizontal
    )
    val [center, last] = rest.split(
        length = side * 2,
        gap = gap,
        horizontal = horizontal
    )
    val before = count / 2
    val after = count - before - 1
    return listOf(center) + first.cells(
        count = before,
        columns = first.photoColumns(before),
        gap = gap
    ) + last.cells(
        count = after,
        columns = last.photoColumns(after),
        gap = gap
    )
}

private fun Rect.mosaic(
    count: Int,
    gap: Float
): List<Rect> {
    val horizontal = width >= height
    val bands = if (count == 3) 1 else {
        sqrt(count * minDimension / maxDimension).roundToInt().coerceIn(2, count / 2)
    }
    return cells(
        count = bands,
        columns = if (horizontal) 1 else bands,
        gap = gap
    ).flatMapIndexed { index, band ->
        val items = count / bands + if (index < count % bands) 1 else 0
        val weights = List(items) { mosaicWeights[(index + it) % mosaicWeights.size] }
        val spacing = min(gap, maxDimension / items / 2)
        val unit = (maxDimension - spacing * (items - 1)) / weights.sum()
        var remaining = band
        weights.mapIndexed { position, weight ->
            if (position == weights.lastIndex) remaining else {
                val [cell, rest] = remaining.split(
                    length = unit * weight,
                    gap = spacing,
                    horizontal = horizontal
                )
                remaining = rest
                cell
            }
        }
    }
}

private fun Rect.split(
    length: Float,
    gap: Float,
    horizontal: Boolean = width >= height
): Pair<Rect, Rect> = if (horizontal) {
    copy(right = left + length) to copy(left = left + length + gap)
} else {
    copy(bottom = top + length) to copy(top = top + length + gap)
}

private fun Rect.cells(
    count: Int,
    columns: Int,
    gap: Float
): List<Rect> {
    val rows = (count + columns - 1) / columns
    val spacing = min(gap, min(width / columns, height / rows) / 2)
    return List(count) { index ->
        val x = index % columns
        val y = index / columns
        val cols = min(columns, count - y * columns)
        Rect(
            left = left + (width + spacing) * x / cols,
            top = top + (height + spacing) * y / rows,
            right = if (x + 1 == cols) right else left + (width + spacing) * (x + 1) / cols - spacing,
            bottom = if (y + 1 == rows) bottom else top + (height + spacing) * (y + 1) / rows - spacing
        )
    }
}

internal fun List<Offset>.bounds() = Rect(
    left = minOf { it.x },
    top = minOf { it.y },
    right = maxOf { it.x },
    bottom = maxOf { it.y }
)

// Square targets touch when the larger of the two axis distances equals their side.
private fun List<Offset>.touchDistance(): Float {
    var distance = 1f
    forEachIndexed { index, point ->
        for (i in 0 until index) {
            val delta = this[i] - point
            distance = min(distance, maxOf(abs(delta.x), abs(delta.y)))
        }
    }
    return distance
}