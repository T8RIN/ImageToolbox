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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.components

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toIntSize
import com.t8rin.image.imageMagnifier
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.TextSticky
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.observePointersCountWithOffset
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.GradientStrokeCache
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.addMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.drawMarkupPath
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.setStroke
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupPage
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageEdits
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.createPoints
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isFreehand
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isPdfPolygon
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.rememberPdfTextStyle
import net.engawapg.lib.zoomable.ZoomableDefaults.defaultZoomOnDoubleTap
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable
import kotlin.math.roundToInt

@Composable
internal fun PdfMarkupCanvas(
    modifier: Modifier,
    page: PdfMarkupPage,
    edits: () -> PdfPageEdits,
    mode: PdfMarkupMode,
    pathMode: DrawPathMode,
    color: Int,
    width: Float,
    panEnabled: Boolean,
    erasing: Boolean,
    gradientPalette: GradientPalette? = null,
    gradientGeometry: GradientGeometry = GradientGeometry(),
    gradientLength: Float = 1f,
    isGradientMirrored: Boolean = false,
    onTextInput: (Offset) -> Unit,
    onAddMark: (PdfMarkup) -> Unit,
    onUpdate: (PdfPageEdits) -> Unit
) {
    val bitmap = remember(page) { (page.image as Bitmap).asImageBitmap() }
    val gradientStroke = remember { GradientStrokeCache() }
    DisposableEffect(gradientStroke) {
        onDispose(gradientStroke::clear)
    }
    val zoomState = rememberZoomState()
    val settings = LocalSettingsState.current
    var pointers by remember { mutableIntStateOf(0) }
    var touchPosition by remember { mutableStateOf(Offset.Unspecified) }
    var moving by remember { mutableStateOf<PdfMarkup?>(null) }
    val stroke = remember { mutableStateListOf<OffsetModel>() }
    val freehand = mode.supportsPath && pathMode.isFreehand
    val eraserPaint = remember { Paint().apply { style = Paint.Style.STROKE } }
    val textStyle = rememberPdfTextStyle()
    val measurer = rememberTextMeasurer()

    fun eraserPath(): Path {
        val start = stroke.first()
        val eraser = Path()
        if (stroke.all { it == start }) {
            eraser.addOval(Rect(start.toOffset(), width / 2f))
        } else {
            val path = Path().apply { addStroke(stroke) }
            eraserPaint.strokeCap = Paint.Cap.ROUND
            eraserPaint.strokeJoin = Paint.Join.ROUND
            eraserPaint.strokeWidth = width
            eraserPaint.getFillPath(path.asAndroidPath(), eraser.asAndroidPath())
        }
        return eraser
    }

    fun createMark(): PdfMarkup {
        val mark = PdfMarkup(
            mode = mode,
            pathMode = pathMode,
            color = color,
            size = width,
            points = pathMode.createPoints(stroke.toList()),
            gradientPalette = gradientPalette,
            gradientGeometry = gradientGeometry,
            gradientLength = gradientLength,
            isGradientMirrored = isGradientMirrored
        )
        if (!mode.usesTextSelection) return mark

        val bounds = mark.bounds.inflate(2f)
        val words = page.words.filter { it.bounds.overlaps(bounds) }
        return mark.copy(selection = words.ifEmpty { mark.freeSelection() })
    }

    fun moved(mark: PdfMarkup): PdfMarkup {
        val delta = stroke.last().toOffset() - stroke.first().toOffset()
        val bounds = mark.bounds
        val maxX = (page.width - bounds.width).coerceAtLeast(0f)
        val maxY = (page.height - bounds.height).coerceAtLeast(0f)
        val rect = bounds.translate(
            translateX = (bounds.left + delta.x).coerceIn(0f, maxX) - bounds.left,
            translateY = (bounds.top + delta.y).coerceIn(0f, maxY) - bounds.top
        )
        return mark.copy(points = listOf(rect.topLeft, rect.bottomRight))
    }

    fun finishStroke() {
        if (erasing) {
            val currentEdits = edits()
            val updated = currentEdits.erase(
                annotations = page.annotations,
                eraser = eraserPath(),
                paint = eraserPaint
            )
            if (updated != currentEdits) onUpdate(updated)
        } else if (mode == PdfMarkupMode.Text) {
            val target = moving
            if (target == null) onTextInput(stroke.first().toOffset())
            else onUpdate(
                edits().withText(
                    previous = target,
                    mark = moved(target)
                )
            )
        } else {
            val mark = createMark()
            if (!mark.isEmpty()) onAddMark(mark)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .observePointersCountWithOffset { count, offset ->
                pointers = count
                touchPosition = offset
            }
            .then(
                if (settings.magnifierEnabled && zoomState.scale <= 3f && !panEnabled) {
                    Modifier.imageMagnifier(
                        sourceCenter = { if (stroke.isNotEmpty()) touchPosition else Offset.Unspecified },
                        dotColor = settings.activeMagnifierDotColor,
                        dotSize = settings.magnifierDotSize
                    )
                } else Modifier
            )
            .clipToBounds()
            .zoomable(
                zoomState = zoomState,
                zoomEnabled = panEnabled || pointers >= 2,
                enableOneFingerZoom = panEnabled,
                onDoubleTap = { if (panEnabled) zoomState.defaultZoomOnDoubleTap(it) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = modifier
                .aspectRatio(page.width / page.height)
                .clipToBounds()
                .pointerInput(
                    page, mode, pathMode, color, width, erasing, panEnabled,
                    gradientPalette, gradientGeometry, gradientLength, isGradientMirrored
                ) {
                    if (panEnabled) return@pointerInput

                    fun Offset.toPage() = OffsetModel(
                        x = (x / size.width).coerceIn(0f, 1f) * page.width,
                        y = (y / size.height).coerceIn(0f, 1f) * page.height
                    )

                    awaitEachGesture {
                        val first = awaitFirstDown()
                        val start = first.position.toPage()
                        val text = if (mode == PdfMarkupMode.Text && !erasing) {
                            edits().textAt(
                                page = page,
                                point = start,
                                color = color,
                                width = width
                            )
                        } else null
                        stroke.add(start)
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.singleOrNull() ?: break
                                if (change.isConsumed || pointers > 1) break

                                if (text != null && moving == null) {
                                    val distance = (change.position - first.position).getDistance()
                                    if (distance > viewConfiguration.touchSlop) moving = text
                                }
                                val point = change.position.toPage()
                                if (!erasing && !freehand && stroke.size == 2) stroke[1] = point
                                else stroke.add(point)

                                if (!change.pressed) {
                                    finishStroke()
                                    break
                                }
                            }
                        } finally {
                            moving = null
                            stroke.clear()
                        }
                    }
                }
        ) {
            fun DrawScope.render(
                mark: PdfMarkup,
                cache: GradientStrokeCache? = null
            ) {
                val scale = size.width / page.width
                if (mark.mode.supportsPath) {
                    drawIntoCanvas {
                        it.nativeCanvas.drawMarkupPath(
                            mark = mark,
                            pageSize = IntegerSize(
                                width = size.width.roundToInt(),
                                height = size.height.roundToInt()
                            ),
                            scale = scale,
                            cache = cache
                        )
                    }
                } else {
                    scale(scale, Offset.Zero) {
                        drawTextMarkup(
                            mark = mark,
                            measurer = measurer,
                            style = textStyle
                        )
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer()
            ) {
                drawImage(
                    image = bitmap,
                    dstSize = size.toIntSize()
                )
                edits().added.forEach { if (it !== moving) render(it) }
            }
            Canvas(modifier = Modifier.matchParentSize()) {
                if (stroke.isEmpty()) return@Canvas
                if (erasing) {
                    scale(size.width / page.width, Offset.Zero) {
                        drawPath(
                            path = eraserPath(),
                            color = Color.Red.copy(alpha = 0.5f)
                        )
                    }
                } else if (mode == PdfMarkupMode.Text) {
                    moving?.let { render(moved(it)) }
                } else {
                    render(
                        mark = createMark(),
                        cache = gradientStroke
                    )
                }
            }
        }
    }
}

@Composable
internal fun PdfMarkupTextDialog(
    page: PdfMarkupPage,
    edits: PdfPageEdits,
    color: Int,
    width: Float,
    position: Offset?,
    onUpdate: (PdfPageEdits) -> Unit,
    onDismiss: () -> Unit
) {
    val textStyle = rememberPdfTextStyle()
    val measurer = rememberTextMeasurer()
    val point = position?.toModel()
    val current = point?.let {
        edits.textAt(
            page = page,
            point = it,
            color = color,
            width = width
        )
    }
    var value by rememberSaveable(position) { mutableStateOf(current?.text.orEmpty()) }

    EnhancedAlertDialog(
        visible = position != null,
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.TextSticky,
                contentDescription = null
            )
        },
        title = {
            Text(stringResource(R.string.text))
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                OutlinedTextField(
                    shape = ShapeDefaults.default,
                    value = value,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        textAlign = TextAlign.Center
                    ),
                    onValueChange = { value = it },
                    maxLines = 6
                )
            }
        },
        dismissButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.close))
            }
        },
        confirmButton = {
            EnhancedButton(
                enabled = value.isNotBlank(),
                onClick = {
                    val start = current?.bounds?.topLeft ?: point ?: return@EnhancedButton
                    val mark = page.textMarkup(
                        text = value.trim(),
                        position = start,
                        color = current?.color ?: color,
                        size = current?.size ?: width,
                        sourceIndex = current?.sourceIndex,
                        measurer = measurer,
                        style = textStyle
                    )
                    onUpdate(
                        edits.withText(
                            previous = current,
                            mark = mark
                        )
                    )
                    onDismiss()
                }
            ) {
                Text(stringResource(if (current != null) R.string.save else R.string.add))
            }
        }
    )
}

private fun PdfPageEdits.textAt(
    page: PdfMarkupPage,
    point: OffsetModel,
    color: Int,
    width: Float
): PdfMarkup? {
    added.lastOrNull {
        it.mode == PdfMarkupMode.Text && point in it.bounds.inflate(6f)
    }?.let { return it }

    val original = page.annotations.lastOrNull {
        it.mode == PdfMarkupMode.Text && point in it.bounds.inflate(6f)
    } ?: return null

    return PdfMarkup(
        mode = PdfMarkupMode.Text,
        color = original.color ?: color,
        size = original.size.takeIf { it > 0f } ?: width,
        text = original.text,
        points = listOf(original.bounds.topLeft, original.bounds.bottomRight),
        sourceIndex = original.index
    )
}

private fun PdfPageEdits.withText(
    previous: PdfMarkup?,
    mark: PdfMarkup
): PdfPageEdits {
    val index = added.indexOfLast { it === previous }
    return if (index >= 0) {
        copy(added = added.toMutableList().apply { set(index, mark) })
    } else {
        copy(
            added = added + mark,
            removed = mark.sourceIndex?.let { removed + it } ?: removed
        )
    }
}

private fun PdfMarkup.freeSelection(): List<PdfMarkupPage.Word> {
    val start = points.first().toOffset()
    val end = points.last().toOffset()
    val delta = end - start
    val distance = delta.getDistance()
    if (distance < 0.1f) return emptyList()

    val height = if (mode == PdfMarkupMode.Highlight) size else 12f
    val up = Offset(delta.y, -delta.x) / distance
    val offset = if (mode == PdfMarkupMode.Underline) height / 7f else height / 2f
    val left = start - up * offset
    val right = end - up * offset
    return listOf(
        PdfMarkupPage.Word(
            topLeft = (left + up * height).toModel(),
            topRight = (right + up * height).toModel(),
            bottomLeft = left.toModel(),
            bottomRight = right.toModel()
        )
    )
}

private fun Offset.toModel() = OffsetModel(x, y)

private fun OffsetModel.toOffset() = Offset(x, y)

private fun RectModel.toRect() = Rect(left, top, right, bottom)

private fun Path.addRegion(word: PdfMarkupPage.Word) {
    moveTo(word.topLeft.x, word.topLeft.y)
    lineTo(word.topRight.x, word.topRight.y)
    lineTo(word.bottomRight.x, word.bottomRight.y)
    lineTo(word.bottomLeft.x, word.bottomLeft.y)
    close()
}

private fun Path.addStroke(points: List<OffsetModel>) {
    val first = points.firstOrNull() ?: return
    moveTo(first.x, first.y)
    for (index in 1 until points.size) {
        val point = points[index]
        lineTo(point.x, point.y)
    }
}

private fun PdfMarkup.isEmpty(): Boolean {
    if (mode.supportsPath && pathMode == DrawPathMode.Free) return false
    val rect = bounds
    if (rect.maxDimension < 0.1f) return true
    if (!pathMode.isPdfPolygon) return pathMode.isFilled && rect.isEmpty
    if (points.size < 3 || rect.isEmpty) return true

    val polygon = Path().apply {
        addStroke(points)
        close()
    }
    val area = Path().apply { addRect(rect.toRect()) }
    return !polygon.op(polygon, area, PathOperation.Intersect) || polygon.isEmpty
}

private fun PdfPageEdits.erase(
    annotations: List<PdfMarkupPage.Annotation>,
    eraser: Path,
    paint: Paint
): PdfPageEdits {
    val path = Path()
    val area = eraser.getBounds()
    val outline = Path()

    fun intersects(
        mode: PdfMarkupMode,
        pathMode: DrawPathMode,
        bounds: RectModel,
        width: Float,
        paths: List<List<OffsetModel>>,
        regions: List<PdfMarkupPage.Word>,
        filled: Boolean
    ): Boolean {
        val rect = bounds.toRect()
        if (!area.overlaps(rect.inflate(width))) return false

        path.rewind()
        val text = mode == PdfMarkupMode.Text || mode.usesTextSelection
        when {
            mode.usesTextSelection && regions.isNotEmpty() -> {
                regions.forEach { path.addRegion(it) }
            }

            text -> path.addRect(rect)
            else -> path.asAndroidPath().addMarkup(
                mode = pathMode,
                bounds = bounds,
                paths = paths
            )
        }
        if (text || (pathMode.isFilled && width == 0f)) {
            return path.op(path, eraser, PathOperation.Intersect) && !path.isEmpty
        }
        paint.setStroke(
            mode = mode,
            pathMode = pathMode,
            width = width
        )
        paint.getFillPath(path.asAndroidPath(), outline.asAndroidPath())
        if (filled) outline.op(outline, path, PathOperation.Union)
        return outline.op(outline, eraser, PathOperation.Intersect) && !outline.isEmpty
    }

    return copy(
        added = added.filterNot { mark ->
            intersects(
                mode = mark.mode,
                pathMode = mark.pathMode,
                bounds = mark.bounds,
                width = if (mark.pathMode.isFilled) 0f else mark.size,
                paths = mark.paths,
                regions = mark.selection,
                filled = mark.fillColor != null || mark.fillPalette != null
            )
        },
        removed = removed + annotations.mapNotNull { mark ->
            mark.index.takeIf {
                intersects(
                    mode = mark.mode,
                    pathMode = mark.pathMode,
                    bounds = mark.bounds,
                    width = mark.size,
                    paths = mark.paths,
                    regions = mark.regions,
                    filled = mark.pathMode.isFilled
                )
            }
        }
    )
}

private fun PdfMarkupPage.textMarkup(
    text: String,
    position: OffsetModel,
    color: Int,
    size: Float,
    sourceIndex: Int?,
    measurer: TextMeasurer,
    style: TextStyle
): PdfMarkup {
    val layout = measurer.measure(
        text = text,
        style = style.copy(
            fontSize = size.sp,
            lineHeight = (size * 1.2f).sp
        ),
        constraints = Constraints(maxWidth = width.toInt().coerceAtLeast(1)),
        density = Density(1f)
    )
    val content = List(layout.lineCount) { index ->
        text.substring(layout.getLineStart(index), layout.getLineEnd(index, visibleEnd = true))
    }.joinToString("\n")
    val box = Size(
        width = layout.size.width + size * 0.25f,
        height = (layout.lineCount * 1.2f + 0.2f) * size
    )
    val x = position.x.coerceIn(0f, (width - box.width).coerceAtLeast(0f))
    val y = position.y.coerceIn(0f, (height - box.height).coerceAtLeast(0f))
    return PdfMarkup(
        mode = PdfMarkupMode.Text,
        color = color,
        size = size,
        points = listOf(OffsetModel(x, y), OffsetModel(x + box.width, y + box.height)),
        text = content,
        sourceIndex = sourceIndex
    )
}

private fun DrawScope.drawTextMarkup(
    mark: PdfMarkup,
    measurer: TextMeasurer,
    style: TextStyle
) {
    val color = Color(mark.color)
    val width = mark.size
    when (val mode = mark.mode) {
        PdfMarkupMode.Highlight, PdfMarkupMode.Underline, PdfMarkupMode.Strikeout -> {
            val path = Path()
            mark.selection.forEach { word ->
                when (mode) {
                    PdfMarkupMode.Highlight -> path.addRegion(word)
                    PdfMarkupMode.Strikeout -> {
                        val start = word.centerLeft
                        val end = word.centerRight
                        path.moveTo(start.x, start.y)
                        path.lineTo(end.x, end.y)
                    }

                    else -> {
                        val offset = (word.topLeft.toOffset() - word.bottomLeft.toOffset()) / 7f
                        path.moveTo(word.bottomLeft.x + offset.x, word.bottomLeft.y + offset.y)
                        path.lineTo(word.bottomRight.x + offset.x, word.bottomRight.y + offset.y)
                    }
                }
            }
            drawPath(
                path = path,
                color = color,
                style = if (mode == PdfMarkupMode.Highlight) Fill else Stroke(1.5f)
            )
        }

        PdfMarkupMode.Text -> drawText(
            textLayoutResult = measurer.measure(
                text = mark.text,
                style = style.copy(
                    fontSize = width.sp,
                    lineHeight = (width * 1.2f).sp
                ),
                density = Density(1f)
            ),
            topLeft = mark.points.first().toOffset(),
            color = color
        )

        else -> Unit
    }
}