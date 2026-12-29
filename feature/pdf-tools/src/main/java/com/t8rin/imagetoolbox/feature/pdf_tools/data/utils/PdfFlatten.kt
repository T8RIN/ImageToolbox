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

import android.graphics.Bitmap
import android.graphics.RectF
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.pdf_tools.data.AndroidPdfHelper
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationFileAttachment
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationPopup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationSound
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationUnknown
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDVariableText
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.rendering.RenderDestination
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal inline fun <T> AndroidPdfHelper.useFlattenRenderer(
    uri: String,
    document: PDDocument,
    forPrint: Boolean = false,
    action: (render: (index: Int, dpi: Float) -> Bitmap) -> T
): T = useAndroidPdfRenderer(uri) { system ->
    document.prepareForm()
    val renderer = PDFRenderer(document).apply {
        isSubsamplingAllowed = true
        if (forPrint) defaultDestination = RenderDestination.PRINT
    }
    val printLayers = forPrint && document.documentCatalog.ocProperties != null
    action { index, dpi ->
        val page = document.getPage(index)
        val unit = page.userUnit
        if (printLayers || unit != 1f || page.annotations.isNotEmpty()) {
            document.renderPage(
                renderer = renderer,
                index = index,
                scale = dpi / 72f,
                mode = PdfPageRenderMode.Color
            )
        } else {
            system.safeRenderDpi(
                pageIndex = index,
                dpi = dpi
            )
        }
    }
}

internal fun PDDocument.prepareForm(): PDAcroForm? {
    val form = documentCatalog.acroForm ?: return null
    val missingAppearances = form.fieldTree.filter { field ->
        field is PDVariableText && !field.valueAsString.isNullOrEmpty() &&
                field.widgets.any { it.normalAppearanceStream == null }
    }
    if (missingAppearances.isNotEmpty()) form.refreshAppearances(missingAppearances)
    return form
}

internal fun PDDocument.prepareStaticForm(): PDAcroForm? = prepareForm()?.also {
    require(!it.xfaIsDynamic()) { getString(R.string.unsupported_type, "XFA") }
}

internal fun PDDocument.flattenForms() {
    prepareStaticForm() ?: return
    pages.forEach { page ->
        val annotations = page.annotations
        val widgets = annotations.filterIsInstance<PDAnnotationWidget>()
        if (widgets.isNotEmpty()) {
            drawAppearances(
                page = page,
                marks = widgets.filter { !it.isNoView && !it.isHidden && !it.isInvisible }
            )
            page.annotations = annotations.filterNot { it is PDAnnotationWidget }
        }
    }
    documentCatalog.acroForm = null
}

internal fun PDDocument.drawPrintableAnnotations(page: PDPage) {
    drawAppearances(
        page = page,
        marks = page.annotations.filter {
            it.isPrinted && !it.isHidden && !(it.isInvisible && it is PDAnnotationUnknown)
        }
    )
}

internal suspend fun PDDocument.flattenAnnotations(): Boolean {
    var flattened = false
    pages.forEach { page ->
        currentCoroutineContext().ensureActive()
        if (flattenAnnotations(page)) flattened = true
    }
    return flattened
}

internal fun PDDocument.flattenAnnotations(page: PDPage): Boolean {
    if (!page.cosObject.containsKey(COSName.ANNOTS)) return false
    val annotations = page.annotations
    val marks = annotations.filterIsInstance<PDAnnotationMarkup>().filter {
        it !is PDAnnotationFileAttachment && it !is PDAnnotationSound &&
                !it.isHidden && !it.isInvisible && !it.isNoView
    }
    val flattened = mutableSetOf<COSDictionary>()
    drawAppearances(
        page = page,
        marks = marks
    ) { mark ->
        flattened.add(mark.cosObject)
        mark.popup?.let { flattened.add(it.cosObject) }
    }
    if (flattened.isEmpty()) return false
    page.annotations = annotations.filterNot {
        it.cosObject in flattened || it is PDAnnotationPopup && it.parent?.cosObject in flattened
    }
    return true
}

private fun <T : PDAnnotation> PDDocument.drawAppearances(
    page: PDPage,
    marks: List<T>,
    onDrawn: (T) -> Unit = {}
) {
    if (marks.isEmpty()) return
    writePage(page) {
        marks.forEach { mark ->
            if (mark.normalAppearanceStream == null) {
                mark.constructAppearances(this@drawAppearances)
            }
            val appearance = mark.normalAppearanceStream ?: return@forEach
            val rect = mark.rectangle ?: return@forEach
            val box = appearance.bBox ?: return@forEach
            val bounds = RectF()
            box.transform(appearance.matrix).computeBounds(bounds, true)
            if (bounds.isEmpty || rect.width <= 0f || rect.height <= 0f) return@forEach

            val placement = Matrix.getTranslateInstance(rect.lowerLeftX, rect.lowerLeftY)
            if (mark.isNoRotate && page.rotation != 0) {
                placement.translate(0f, rect.height)
                placement.rotate(Math.toRadians(page.rotation.toDouble()))
                placement.translate(0f, -rect.height)
            }
            placement.scale(rect.width / bounds.width(), rect.height / bounds.height())
            placement.translate(-bounds.left, -bounds.top)

            val layer = mark.optionalContent
            if (layer != null) beginMarkedContent(COSName.OC, layer)
            saveGraphicsState()
            transform(placement)
            drawForm(appearance)
            restoreGraphicsState()
            if (layer != null) endMarkedContent()

            onDrawn(mark)
        }
    }
}