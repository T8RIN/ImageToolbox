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

import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PageOrientation
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PageSize
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PrintPdfParams
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal fun PDPage.displaySize(): PDRectangle = cropBox.run {
    val unit = userUnit
    if (rotation % 180 == 0) PDRectangle(width * unit, height * unit)
    else PDRectangle(height * unit, width * unit)
}

private fun PrintPdfParams.sheetSize(firstPage: PDPage): PDRectangle {
    val original = firstPage.displaySize()
    val size = if (pageSize == PageSize.Auto) {
        original
    } else {
        PDRectangle(pageSize.width.toFloat(), pageSize.height.toFloat())
    }
    val landscape = booklet || when (orientation) {
        PageOrientation.ORIGINAL -> original.width > original.height
        PageOrientation.HORIZONTAL -> true
        PageOrientation.VERTICAL -> false
    }
    return if (landscape == (size.width > size.height)) size else PDRectangle(
        size.height,
        size.width
    )
}

private fun PDPage.placement(
    x: Float,
    y: Float,
    scale: Float
): Matrix = cropBox.run {
    when (rotation) {
        90 -> Matrix(0f, -scale, scale, 0f, x - lowerLeftY * scale, y + upperRightX * scale)
        180 -> Matrix(-scale, 0f, 0f, -scale, x + upperRightX * scale, y + upperRightY * scale)
        270 -> Matrix(0f, scale, -scale, 0f, x + upperRightY * scale, y - lowerLeftX * scale)
        else -> Matrix(scale, 0f, 0f, scale, x - lowerLeftX * scale, y - lowerLeftY * scale)
    }
}

internal suspend fun PDDocument.printPages(
    source: PDDocument,
    params: PrintPdfParams,
    rasterize: ((pageIndex: Int, scale: Float) -> PDImageXObject)? = null
) {
    val context = currentCoroutineContext()
    val layers = LayerUtility(this)
    if (rasterize == null) {
        source.prepareStaticForm()
        source.pages.forEach { page ->
            context.ensureActive()
            source.drawPrintableAnnotations(page)
        }
    }

    val [rows, columns] = params.gridSize
    val pageCount = source.numberOfPages
    params.sheetPages(pageCount).forEach { indices ->
        val firstPage = source.getPage(if (params.booklet) 0 else indices.first())
        val sheet = params.sheetSize(firstPage)
        val margin = (minOf(sheet.width, sheet.height) * params.marginPercent / 100f)
            .coerceAtMost(minOf(sheet.width / (columns + 1), sheet.height / (rows + 1)) * 0.99f)
        val width = (sheet.width - (columns + 1) * margin) / columns
        val height = (sheet.height - (rows + 1) * margin) / rows

        createPage(PDPage(sheet)) {
            indices.forEachIndexed { cell, index ->
                context.ensureActive()
                if (index >= pageCount) return@forEachIndexed

                val page = source.getPage(index)
                val size = page.displaySize()
                val scale = minOf(width / size.width, height / size.height, 1f)
                val scaledWidth = size.width * scale
                val scaledHeight = size.height * scale
                val x = margin + cell % columns * (width + margin) + (width - scaledWidth) / 2f
                val y = sheet.height - margin - cell / columns * (height + margin) -
                        (height + scaledHeight) / 2f

                if (rasterize != null) {
                    drawImage(rasterize(index, scale), x, y, scaledWidth, scaledHeight)
                } else if (page.hasContents()) {
                    val form = layers.importPageAsForm(source, page)
                    val matrix = page.placement(
                        x = x,
                        y = y,
                        scale = scale * page.userUnit
                    )
                    form.setMatrix(matrix.createAffineTransform())
                    drawForm(form)
                }
            }
        }
    }
}