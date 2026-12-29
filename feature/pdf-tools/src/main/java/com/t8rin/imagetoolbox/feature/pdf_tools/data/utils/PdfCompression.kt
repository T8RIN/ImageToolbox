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

import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.logger.makeLog
import com.tom_roush.pdfbox.contentstream.PDFStreamEngine
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.contentstream.operator.OperatorName
import com.tom_roush.pdfbox.contentstream.operator.state.Concatenate
import com.tom_roush.pdfbox.contentstream.operator.state.Restore
import com.tom_roush.pdfbox.contentstream.operator.state.Save
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs
import kotlin.math.ceil

internal suspend fun PDDocument.compressImages(
    quality: Float,
    maxDpi: Int,
    lossless: Boolean
) {
    val collector = PdfImageCollector(lossless)
    pages.forEach { page ->
        currentCoroutineContext().ensureActive()
        page.removeUnusedXObjects()
        collector.processPage(page)
    }

    collector.images.values.forEach { placement ->
        val replacement = runSuspendCatching {
            placement.compress(
                document = this,
                quality = quality,
                maxDpi = maxDpi
            )
        }.onFailure {
            it.makeLog("compressPdf")
        }.getOrNull() ?: return@forEach

        placement.references.forEach { [resources, name] ->
            resources.put(name, replacement)
        }
    }
}

private class PdfImageCollector(
    private val lossless: Boolean
) : PDFStreamEngine() {
    val images = mutableMapOf<COSStream, PdfImagePlacement>()
    private val forms = mutableSetOf<COSStream>()
    private val activeForms = mutableSetOf<COSStream>()

    init {
        addOperator(Save(this))
        addOperator(Restore(this))
        addOperator(Concatenate(this))
    }

    override fun processOperator(
        operator: Operator,
        operands: List<COSBase>
    ) {
        if (operator.name != OperatorName.DRAW_OBJECT) {
            super.processOperator(operator, operands)
            return
        }

        val name = operands.firstOrNull() as? COSName ?: return
        if (lossless && resources.isImageXObject(name)) return
        when (val obj = resources.getXObject(name)) {
            is PDFormXObject -> {
                if (activeForms.size >= 50 || !activeForms.add(obj.cosObject)) return
                try {
                    if (forms.add(obj.cosObject)) {
                        obj.removeUnusedXObjects()
                    } else if (lossless && obj.resources != null) return
                    showForm(obj)
                } finally {
                    activeForms.remove(obj.cosObject)
                }
            }

            is PDImageXObject -> {
                val matrix = graphicsState.currentTransformationMatrix
                val placement = images.getOrPut(obj.cosObject) { PdfImagePlacement(obj) }
                placement.references.add(resources to name)
                val unit = currentPage.userUnit
                placement.width = maxOf(placement.width, abs(matrix.scalingFactorX) * unit)
                placement.height = maxOf(placement.height, abs(matrix.scalingFactorY) * unit)
            }
        }
    }
}

private class PdfImagePlacement(private val image: PDImageXObject) {
    val references = mutableSetOf<Pair<PDResources, COSName>>()
    var width = 0f
    var height = 0f

    fun compress(
        document: PDDocument,
        quality: Float,
        maxDpi: Int
    ): PDImageXObject? {
        val stream = image.cosObject
        if (image.isStencil || image.bitsPerComponent != 8 ||
            stream.containsKey(COSName.MASK) ||
            stream.containsKey(COSName.SMASK_IN_DATA) || stream.containsKey(COSName.OC)
        ) return null

        fun targetSize(
            original: Int,
            points: Float
        ): Int {
            if (maxDpi <= 0 || points <= 0f) return original
            return ceil(points * maxDpi / 72f).toInt().coerceIn(1, original)
        }

        val targetWidth = targetSize(
            original = image.width,
            points = width
        )
        val targetHeight = targetSize(
            original = image.height,
            points = height
        )
        if (quality >= 1f && targetWidth == image.width && targetHeight == image.height) return null

        val sample = minOf(image.width / targetWidth, image.height / targetHeight)
        val source = image.getImage(null, sample)
        val bitmap = source.scale(targetWidth, targetHeight)
        val replacement = try {
            if (!stream.containsKey(COSName.SMASK)) bitmap.setHasAlpha(false)
            bitmap.asXObject(
                document = document,
                quality = quality
            )
        } finally {
            if (bitmap !== source) bitmap.recycle()
            source.recycle()
        }

        if (replacement.cosObject.imageSize >= stream.imageSize) return null
        if (image.interpolate) replacement.interpolate = true
        return replacement
    }
}

private val COSStream.imageSize: Long
    get() = length + (getCOSStream(COSName.SMASK)?.length ?: 0L)