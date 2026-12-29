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
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupPage
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageEdits
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isArrow
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isFreehand
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isPdfPolygon
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.contentstream.operator.OperatorName
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceCMYK
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceGray
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationCircle
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationFreeText
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationHighlight
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationInk
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLine
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationPolygon
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationPopup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationSquare
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationSquareCircle
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationStrikeout
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationTextMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationUnderline
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.rendering.PageDrawer
import com.tom_roush.pdfbox.rendering.PageDrawerParameters
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import com.tom_roush.pdfbox.util.Matrix
import java.io.IOException
import java.io.StringWriter
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal fun PDDocument.markupPreview(
    index: Int,
    removed: Set<Int>,
    render: (PDFRenderer) -> Any
): PdfMarkupPage {
    val page = getPage(index)
    val coords = PageCoordinates(page)
    val originals = page.annotations
    page.removeMarkup(
        indices = removed,
        current = originals
    )
    val words = mutableListOf<PdfMarkupPage.Word>()
    object : PDFTextStripper() {
        init {
            output = StringWriter()
            sortByPosition = true
        }

        override fun writeString(text: String, textPositions: List<TextPosition>) {
            var start = 0
            textPositions.forEachIndexed { position, glyph ->
                if (glyph.unicode.isNullOrBlank()) {
                    if (position > start) words.add(
                        coords.word(
                            textPositions.subList(
                                start,
                                position
                            )
                        )
                    )
                    start = position + 1
                }
            }
            if (start < textPositions.size) {
                words.add(coords.word(textPositions.subList(start, textPositions.size)))
            }
        }
    }.processPage(page)
    val visible = mutableSetOf<COSDictionary>()
    val lines = mutableMapOf<COSDictionary, List<List<OffsetModel>>>()
    val renderer = object : PDFRenderer(this) {
        override fun createPageDrawer(parameters: PageDrawerParameters): PageDrawer =
            object : PageDrawer(parameters) {
                private var paths: MutableList<MutableList<OffsetModel>>? = null

                override fun moveTo(x: Float, y: Float) {
                    super.moveTo(x, y)
                    paths?.add(mutableListOf(coords.point(x, y)))
                }

                override fun lineTo(x: Float, y: Float) {
                    super.lineTo(x, y)
                    paths?.lastOrNull()?.add(coords.point(x, y))
                }

                override fun processAnnotation(
                    annotation: PDAnnotation,
                    appearance: PDAppearanceStream
                ) {
                    if (annotation is PDAnnotationLine) paths = mutableListOf()
                    super.processAnnotation(annotation, appearance)
                    if (annotation is PDAnnotationMarkup) visible.add(annotation.cosObject)
                    paths?.takeIf { it.isNotEmpty() }?.let { lines[annotation.cosObject] = it }
                    paths = null
                }
            }
    }
    renderer.isSubsamplingAllowed = true
    val image = render(renderer)
    val existing = originals.mapIndexedNotNull { annotationIndex, mark ->
        if (mark !is PDAnnotationMarkup || mark.cosObject !in visible || mark.isInvisible ||
            mark.isLocked || mark.isReadOnly || mark.isLockedContents
        ) return@mapIndexedNotNull null
        val rect = mark.rectangle ?: return@mapIndexedNotNull null
        val fill = when (mark) {
            is PDAnnotationPolygon -> mark.interiorColor
            is PDAnnotationSquareCircle -> mark.interiorColor
            else -> null
        }?.toArgb()
        val mode = when (mark) {
            is PDAnnotationInk, is PDAnnotationSquareCircle,
            is PDAnnotationPolygon, is PDAnnotationLine -> PdfMarkupMode.Draw

            is PDAnnotationHighlight -> PdfMarkupMode.Highlight
            is PDAnnotationStrikeout -> PdfMarkupMode.Strikeout
            is PDAnnotationUnderline -> PdfMarkupMode.Underline
            is PDAnnotationFreeText -> PdfMarkupMode.Text
            else -> return@mapIndexedNotNull null
        }
        val pathMode = when (mark) {
            is PDAnnotationSquare -> if (fill != null) {
                DrawPathMode.Rect()
            } else DrawPathMode.OutlinedRect()

            is PDAnnotationCircle -> if (fill != null) {
                DrawPathMode.Oval
            } else DrawPathMode.OutlinedOval()

            is PDAnnotationPolygon -> if (fill != null) {
                DrawPathMode.Polygon()
            } else DrawPathMode.OutlinedPolygon()

            is PDAnnotationLine -> when {
                mark.endPointEndingStyle != PDAnnotationLine.LE_OPEN_ARROW -> DrawPathMode.Line
                mark.startPointEndingStyle == PDAnnotationLine.LE_OPEN_ARROW -> DrawPathMode.DoubleLinePointingArrow()
                else -> DrawPathMode.LinePointingArrow()
            }

            else -> DrawPathMode.Free
        }
        val [size, color] = if (mark is PDAnnotationFreeText) {
            mark.textStyle()
        } else {
            (mark.borderStyle?.width ?: 1f) to (fill ?: mark.color?.toArgb())
        }
        PdfMarkupPage.Annotation(
            index = annotationIndex,
            bounds = if (mark is PDAnnotationSquareCircle) {
                coords.bounds(rect).deflate(size / 2f)
            } else coords.bounds(rect),
            mode = mode,
            pathMode = pathMode,
            text = mark.contents.orEmpty(),
            size = size,
            color = color?.let { ColorUtils.setAlphaComponent(it, mark.alpha) },
            paths = when (mark) {
                is PDAnnotationInk -> mark.inkList.map(coords::points)
                is PDAnnotationLine -> lines[mark.cosObject]
                    ?: listOfNotNull(mark.line?.let(coords::points))
                is PDAnnotationPolygon -> listOfNotNull(mark.vertices?.let(coords::points))
                else -> emptyList()
            },
            regions = if (mark is PDAnnotationTextMarkup) {
                mark.quadPoints?.let(coords::points).orEmpty().windowed(4, 4) { corners ->
                    PdfMarkupPage.Word(
                        topLeft = corners[0],
                        topRight = corners[1],
                        bottomLeft = corners[2],
                        bottomRight = corners[3]
                    )
                }
            } else emptyList()
        )
    }
    return PdfMarkupPage(
        index = index,
        removed = removed,
        image = image,
        width = coords.width,
        height = coords.height,
        pageCount = numberOfPages,
        words = words,
        annotations = existing
    )
}

internal fun PDDocument.applyMarkup(
    edits: Map<Int, PdfPageEdits>,
    cleanText: (String, PDFont) -> String
) {
    val font by lazy { defaultFont }
    val removed = mutableSetOf<COSDictionary>()
    edits.forEach { [index, changes] ->
        val page = getPage(index)
        val originals = page.annotations
        removed += page.removeMarkup(
            indices = changes.removed - changes.added.mapNotNullTo(mutableSetOf()) { it.sourceIndex },
            current = originals
        )
        val coords = PageCoordinates(page)
        val marks = page.annotations
        for (mark in changes.added) {
            val mode = mark.mode
            val pathMode = mark.pathMode
            val bounds = mark.bounds
            val original = mark.sourceIndex?.let { originals[it] as PDAnnotationFreeText }
            if (original != null) {
                if (original.contents.orEmpty() == mark.text &&
                    original.alpha == Color.alpha(mark.color)
                ) {
                    val previous = coords.bounds(original.rectangle)
                    original.rectangle = coords.rectangle(
                        previous.translate(
                            translateX = bounds.left - previous.left,
                            translateY = bounds.top - previous.top
                        )
                    )
                    continue
                }
                original.contents = mark.text
                original.cosObject.removeItem(COSName.RC)
            }
            val annotation = original ?: when (mode) {
                PdfMarkupMode.Draw, PdfMarkupMode.Marker -> mark.createAnnotation(coords)
                PdfMarkupMode.Highlight -> PDAnnotationHighlight()
                PdfMarkupMode.Underline -> PDAnnotationUnderline()
                PdfMarkupMode.Strikeout -> PDAnnotationStrikeout()
                PdfMarkupMode.Text -> PDAnnotationFreeText().apply {
                    contents = mark.text
                }
            }
            if (annotation is PDAnnotationTextMarkup) {
                annotation.quadPoints = coords.coordinates(
                    mark.selection.flatMap {
                        listOf(
                            it.topLeft,
                            it.topRight,
                            it.bottomLeft,
                            it.bottomRight
                        )
                    }
                )
            }
            val strokeWidth = when {
                mode == PdfMarkupMode.Strikeout -> 1.5f
                mode.supportsPath && !pathMode.isFilled -> mark.size
                else -> 0f
            }
            val padding = when {
                mode == PdfMarkupMode.Marker && pathMode == DrawPathMode.Free -> strokeWidth / sqrt(
                    2f
                )

                pathMode is DrawPathMode.OutlinedRect && pathMode.isPdfPolygon -> strokeWidth / sqrt(
                    2f
                )

                else -> strokeWidth / 2f
            }
            annotation.rectangle = coords.rectangle(bounds.inflate(padding))
            annotation.constantOpacity = mark.opacity
            val color = mark.color.toPdfColor()
            if (original == null) {
                annotation.page = page
                annotation.isPrinted = true
                annotation.color = color
                val fill = mark.fillColor?.toPdfColor() ?: mark.fillPalette?.let {
                    it.colors.first().colorInt.toPdfColor()
                }
                if (fill != null) {
                    when (annotation) {
                        is PDAnnotationPolygon -> annotation.interiorColor = fill
                        is PDAnnotationSquareCircle -> annotation.interiorColor = fill
                    }
                }
                annotation.borderStyle = PDBorderStyleDictionary().apply {
                    width = if (mode.supportsPath) strokeWidth else 0f
                }
            }
            when (annotation) {
                is PDAnnotationInk, is PDAnnotationLine, is PDAnnotationPolygon,
                is PDAnnotationSquareCircle, is PDAnnotationStrikeout -> annotation.writePathAppearance(
                    document = this,
                    mark = mark,
                    coords = coords,
                    width = strokeWidth
                )

                is PDAnnotationFreeText -> annotation.writeTextAppearance(
                    document = this,
                    font = font,
                    color = color,
                    size = mark.size,
                    rotation = coords.rotation,
                    lines = mark.text.lines().map { cleanText(it, font) }
                )

                else -> annotation.constructAppearances(this)
            }
            if (original == null) marks.add(annotation)
        }
    }
    if (removed.isEmpty()) return
    for (page in pages) {
        val annotations = page.cosObject.getCOSArray(COSName.ANNOTS) ?: continue
        for (index in 0 until annotations.size()) {
            val reply = annotations.getObject(index) as? COSDictionary ?: continue
            if (reply.getCOSDictionary(COSName.IRT) in removed) {
                reply.removeItem(COSName.IRT)
                reply.removeItem(COSName.RT)
            }
        }
    }
}

private fun PdfMarkup.createAnnotation(coords: PageCoordinates): PDAnnotationMarkup = when {
    pathMode.isPdfPolygon -> PDAnnotationPolygon().also {
        it.vertices = coords.coordinates(
            if (points.first() == points.last()) points.dropLast(1) else points
        )
    }

    pathMode.isFreehand || (pathMode.isArrow && gradientPalette != null) -> PDAnnotationInk().also {
        it.inkList = paths.map(coords::coordinates).toTypedArray()
    }

    pathMode == DrawPathMode.Line || pathMode.isArrow -> PDAnnotationLine().also {
        it.line = coords.coordinates(points)
        if (pathMode.isArrow) it.endPointEndingStyle = PDAnnotationLine.LE_OPEN_ARROW
        if (pathMode is DrawPathMode.DoubleLinePointingArrow) {
            it.startPointEndingStyle = PDAnnotationLine.LE_OPEN_ARROW
        }
    }

    pathMode is DrawPathMode.OutlinedOval || pathMode == DrawPathMode.Oval -> PDAnnotationCircle()
    else -> PDAnnotationSquare()
}

private fun Int.toPdfColor() = PDColor(
    floatArrayOf(Color.red(this) / 255f, Color.green(this) / 255f, Color.blue(this) / 255f),
    PDDeviceRGB.INSTANCE
)

private val PDAnnotationMarkup.alpha: Int
    get() = (constantOpacity.coerceIn(0f, 1f) * 255).roundToInt()

private fun PDAnnotationMarkup.writePathAppearance(
    document: PDDocument,
    mark: PdfMarkup,
    coords: PageCoordinates,
    width: Float
) {
    val stream = PDAppearanceStream(document).apply {
        resources = PDResources()
        bBox = rectangle
    }
    PDPageContentStream(document, stream).use { content ->
        if (mark.gradientPalette != null || mark.fillPalette != null) {
            content.drawGradientMarkup(
                document = document,
                mark = mark,
                coords = coords,
                bounds = coords.bounds(rectangle)
            )
            return@use
        }

        val fill = mark.fillColor
        val fillAlpha = when {
            fill == null -> 1f
            Color.alpha(fill) == 255 -> mark.opacity
            else -> Color.alpha(fill) / 255f
        }
        if (constantOpacity < 1f || fillAlpha < 1f) {
            content.setGraphicsStateParameters(
                PDExtendedGraphicsState().apply {
                    strokingAlphaConstant = constantOpacity
                    nonStrokingAlphaConstant = fillAlpha
                }
            )
        }
        if (fill != null) content.setNonStrokingColor(fill.toPdfColor())
        content.setStrokingColor(color)
        content.setLineWidth(width)
        content.setLineCapStyle(
            when {
                mark.mode == PdfMarkupMode.Marker && mark.pathMode == DrawPathMode.Free -> 2
                mark.pathMode == DrawPathMode.Line || this is PDAnnotationStrikeout -> 0
                else -> 1
            }
        )
        content.setLineJoinStyle(if (mark.pathMode.isSharpEdge) 0 else 1)
        when (this) {
            is PDAnnotationSquare -> with(coords.rectangle(mark.bounds)) {
                content.addRect(lowerLeftX, lowerLeftY, this.width, height)
            }

            is PDAnnotationCircle -> content.addOval(coords.rectangle(mark.bounds))
            is PDAnnotationStrikeout -> mark.selection.forEach { word ->
                val start = coords.toPdf(word.centerLeft)
                val end = coords.toPdf(word.centerRight)
                content.moveTo(start.x, start.y)
                content.lineTo(end.x, end.y)
            }

            else -> mark.paths.forEach { path ->
                val start = coords.toPdf(path.first())
                content.moveTo(start.x, start.y)
                for (index in 1 until path.size) {
                    val point = coords.toPdf(path[index])
                    content.lineTo(point.x, point.y)
                }
                if (mark.pathMode.isPdfPolygon) content.closePath()
            }
        }
        when {
            mark.pathMode.isFilled -> content.fill()
            fill != null -> content.fillAndStroke()
            else -> content.stroke()
        }
    }
    appearance = PDAppearanceDictionary().apply { setNormalAppearance(stream) }
}

private fun PDPageContentStream.addOval(rect: PDRectangle) = with(rect) {
    val cx = lowerLeftX + width / 2f
    val cy = lowerLeftY + height / 2f
    val dx = width * 0.27614237f
    val dy = height * 0.27614237f
    moveTo(upperRightX, cy)
    curveTo(upperRightX, cy + dy, cx + dx, upperRightY, cx, upperRightY)
    curveTo(cx - dx, upperRightY, lowerLeftX, cy + dy, lowerLeftX, cy)
    curveTo(lowerLeftX, cy - dy, cx - dx, lowerLeftY, cx, lowerLeftY)
    curveTo(cx + dx, lowerLeftY, upperRightX, cy - dy, upperRightX, cy)
    closePath()
}

private fun PDPageContentStream.drawGradientMarkup(
    document: PDDocument,
    mark: PdfMarkup,
    coords: PageCoordinates,
    bounds: RectModel
) {
    val scale = minOf(3f, 2048f / bounds.maxDimension)
    val bitmap = createBitmap(
        width = (bounds.width * scale).roundToInt().coerceAtLeast(1),
        height = (bounds.height * scale).roundToInt().coerceAtLeast(1)
    )
    try {
        Canvas(bitmap).apply {
            translate(-bounds.left * scale, -bounds.top * scale)
            drawMarkupPath(
                mark = mark,
                pageSize = IntegerSize(
                    width = (coords.width * scale).roundToInt(),
                    height = (coords.height * scale).roundToInt()
                ),
                scale = scale
            )
        }
        val origin = coords.toPdf(bounds.bottomLeft)
        val right = coords.toPdf(bounds.bottomRight)
        val top = coords.toPdf(bounds.topLeft)
        drawImage(
            bitmap.asXObject(
                document = document,
                quality = 1f
            ),
            Matrix(
                right.x - origin.x, right.y - origin.y,
                top.x - origin.x, top.y - origin.y,
                origin.x, origin.y
            )
        )
    } finally {
        bitmap.recycle()
    }
}

private fun PDAnnotationFreeText.writeTextAppearance(
    document: PDDocument,
    font: PDFont,
    color: PDColor,
    size: Float,
    rotation: Int,
    lines: List<String>
) {
    val stream = PDAppearanceStream(document).apply {
        resources = PDResources()
        bBox = PDRectangle(rectangle.width, rectangle.height)
    }
    val width = rectangle.width
    val height = rectangle.height
    val transform = when (rotation) {
        90 -> Matrix(0f, 1f, -1f, 0f, width, 0f)
        180 -> Matrix(-1f, 0f, 0f, -1f, width, height)
        270 -> Matrix(0f, -1f, 1f, 0f, 0f, height)
        else -> Matrix()
    }
    val name = stream.resources.add(font).name
    defaultAppearance = "/$name $size Tf ${color.components.joinToString(" ")} rg"
    PDPageContentStream(document, stream).use { content ->
        content.transform(transform)
        if (constantOpacity < 1f) content.setAlpha(constantOpacity)
        content.setNonStrokingColor(color)
        content.beginText()
        content.setFont(font, size)
        content.setLeading(size * 1.2f)
        content.newLineAtOffset(0f, (if (rotation % 180 == 0) height else width) - size)
        lines.forEach {
            content.showText(it)
            content.newLine()
        }
        content.endText()
    }
    appearance = (appearance ?: PDAppearanceDictionary()).apply { setNormalAppearance(stream) }
}

private class PageCoordinates(page: PDPage) {
    private val box = page.cropBox
    val rotation = page.rotation
    private val sideways = rotation == 90 || rotation == 270
    val width = if (sideways) box.height else box.width
    val height = if (sideways) box.width else box.height

    fun toPdf(point: OffsetModel): OffsetModel = with(box) {
        val [x, y] = point
        when (rotation) {
            90 -> OffsetModel(lowerLeftX + y, lowerLeftY + x)
            180 -> OffsetModel(upperRightX - x, lowerLeftY + y)
            270 -> OffsetModel(upperRightX - y, upperRightY - x)
            else -> OffsetModel(lowerLeftX + x, upperRightY - y)
        }
    }

    fun toScreen(x: Float, y: Float): OffsetModel = when (rotation) {
        90 -> OffsetModel(y, x)
        180 -> OffsetModel(width - x, y)
        270 -> OffsetModel(width - y, height - x)
        else -> OffsetModel(x, height - y)
    }

    fun point(x: Float, y: Float): OffsetModel = toScreen(x - box.lowerLeftX, y - box.lowerLeftY)

    fun points(values: FloatArray): List<OffsetModel> = List(values.size / 2) { index ->
        point(values[2 * index], values[2 * index + 1])
    }

    fun bounds(rect: PDRectangle): RectModel {
        val start = toScreen(rect.lowerLeftX - box.lowerLeftX, rect.lowerLeftY - box.lowerLeftY)
        val end = toScreen(rect.upperRightX - box.lowerLeftX, rect.upperRightY - box.lowerLeftY)
        return RectModel(
            left = minOf(start.x, end.x),
            top = minOf(start.y, end.y),
            right = maxOf(start.x, end.x),
            bottom = maxOf(start.y, end.y)
        )
    }

    fun rectangle(bounds: RectModel): PDRectangle {
        val start = toPdf(bounds.topLeft)
        val end = toPdf(bounds.bottomRight)
        return PDRectangle(
            minOf(start.x, end.x),
            minOf(start.y, end.y),
            abs(end.x - start.x),
            abs(end.y - start.y)
        )
    }

    fun word(glyphs: List<TextPosition>): PdfMarkupPage.Word {
        val first = glyphs.first()
        val matrix = first.textMatrix
        val last = glyphs.last()
        val capHeight = first.font.fontDescriptor?.capHeight ?: 0f
        val scale = if (capHeight > 0f) {
            capHeight / 1000f
        } else {
            glyphs.maxOf { it.height }.coerceAtLeast(1f) / abs(matrix.scalingFactorY).coerceAtLeast(
                0.01f
            )
        }
        val x = matrix.shearX * scale
        val y = matrix.scaleY * scale
        return PdfMarkupPage.Word(
            topLeft = toScreen(matrix.translateX + x * 1.2f, matrix.translateY + y * 1.2f),
            topRight = toScreen(last.endX + x * 1.2f, last.endY + y * 1.2f),
            bottomLeft = toScreen(matrix.translateX - x * 0.2f, matrix.translateY - y * 0.2f),
            bottomRight = toScreen(last.endX - x * 0.2f, last.endY - y * 0.2f)
        )
    }

    fun coordinates(points: List<OffsetModel>): FloatArray {
        val result = FloatArray(points.size * 2)
        points.forEachIndexed { index, point ->
            val [x, y] = toPdf(point)
            result[index * 2] = x
            result[index * 2 + 1] = y
        }
        return result
    }
}

private fun PDPage.removeMarkup(
    indices: Set<Int>,
    current: List<PDAnnotation>
): Set<COSDictionary> {
    if (indices.isEmpty()) return emptySet()
    val removed = indices.map { current[it].cosObject }.toSet()
    annotations = current.filterNot {
        it.cosObject in removed || it is PDAnnotationPopup && it.parent?.cosObject in removed
    }
    return removed
}

private fun PDColor.toArgb(): Int? = runCatching { Color.BLACK or toRGB() }.getOrNull()

private fun PDAnnotationFreeText.textStyle(): Pair<Float, Int?> {
    val style = defaultAppearance ?: return 0f to null
    val parser = PDFStreamParser(style.encodeToByteArray())
    val values = mutableListOf<Float>()
    var size = 0f
    var color: Int? = null
    try {
        while (true) {
            when (val token = parser.parseNextToken() ?: break) {
                is COSNumber -> values.add(token.floatValue())
                is Operator -> {
                    if (token.name == OperatorName.SET_FONT_AND_SIZE) {
                        size = values.lastOrNull() ?: 0f
                    }
                    val space = when (token.name) {
                        OperatorName.NON_STROKING_RGB -> PDDeviceRGB.INSTANCE
                        OperatorName.NON_STROKING_GRAY -> PDDeviceGray.INSTANCE
                        OperatorName.NON_STROKING_CMYK -> PDDeviceCMYK.INSTANCE
                        else -> null
                    }
                    if (space != null && values.size == space.numberOfComponents) {
                        color = PDColor(values.toFloatArray(), space).toArgb()
                    }
                    values.clear()
                }
            }
        }
    } catch (_: IOException) {
        return 0f to null
    } finally {
        parser.close()
    }
    return size to color
}