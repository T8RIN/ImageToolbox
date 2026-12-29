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
import androidx.compose.ui.graphics.Color
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.data.utils.outputStream
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.core.domain.saving.io.InputFileNotFoundException
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.utils.applyUse
import com.t8rin.imagetoolbox.core.domain.utils.safeCast
import com.t8rin.imagetoolbox.core.resources.utils.defaultPdfFontFile
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMetadata
import com.t8rin.logger.makeLog
import com.t8rin.trickle.colorProfile
import com.tom_roush.fontbox.ttf.TTFParser
import com.tom_roush.harmony.awt.AWTColor
import com.tom_roush.pdfbox.Loader
import com.tom_roush.pdfbox.contentstream.PDContentStream
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.contentstream.operator.OperatorName
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNull
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.io.RandomAccessReadBufferedFile
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.util.Calendar
import kotlin.math.roundToInt

private const val PDF_MAIN_MEMORY_LIMIT_BYTES = 16L * 1024L * 1024L

internal val BaseMemoryConfig = MemoryUsageSetting.setupMixed(PDF_MAIN_MEMORY_LIMIT_BYTES)

internal fun PDDocument.save(
    writeable: Writeable,
    password: String? = null
) {
    if (password.isNullOrBlank()) {
        isAllSecurityToBeRemoved = true
    } else {
        protect(
            StandardProtectionPolicy(password, password, AccessPermission()).apply {
                encryptionKeyLength = 128
            }
        )
    }
    save(writeable.outputStream())
}

internal var PDDocument.metadata: PdfMetadata
    get() = documentInformation.run {
        PdfMetadata(
            title = title,
            author = author,
            subject = subject,
            keywords = keywords,
            creator = creator,
            producer = producer
        )
    }
    set(value) {
        documentInformation.apply {
            title = value.title ?: title
            author = value.author ?: author
            subject = value.subject ?: subject
            keywords = value.keywords ?: keywords
            creator = value.creator ?: creator
            producer = value.producer ?: producer
        }
    }

@JvmName("setMetadataNullable")
internal fun PDDocument.setMetadata(value: PdfMetadata?) {
    if (value == null) {
        documentInformation = PDDocumentInformation().apply {
            creationDate = Calendar.getInstance()
            modificationDate = Calendar.getInstance()
        }
    } else {
        metadata = value
    }
}

internal val PDDocument.defaultFont: PDType0Font
    get() {
        val font = TTFParser().parse(RandomAccessReadBufferedFile(appContext.defaultPdfFontFile))
        // This font substitutes digits and punctuation with glyphs missing from ToUnicode.
        font.isEnableGsub = false
        registerTrueTypeFontForClosing(font)
        return PDType0Font.load(this, font, true)
    }

internal fun PDDocument.getPageSafe(index: Int): PDPage = getPage(
    index.coerceIn(
        minimumValue = 0,
        maximumValue = numberOfPages - 1
    )
)

internal fun PDDocument.importPagesForSplit(sourcePages: List<PDPage>) {
    importPagesForCopy(sourcePages).forEach { it.removeUnusedXObjects() }
}

internal fun PDContentStream.removeUnusedXObjects() {
    val dictionary = resources?.cosObject ?: return
    val objects = dictionary.getCOSDictionary(COSName.XOBJECT) ?: return
    if (objects.size() == 0) return
    val fonts = dictionary.getCOSDictionary(COSName.FONT)
    fonts?.keySet()?.forEach { name ->
        if (fonts.getCOSDictionary(name)?.getCOSName(COSName.SUBTYPE) == COSName.TYPE3) return
    }

    val used = COSDictionary()
    var parser: PDFStreamParser? = null
    try {
        parser = PDFStreamParser(this)
        var previous: Any? = null
        while (true) {
            val token = parser.parseNextToken() ?: break
            if (token is Operator && token.name == OperatorName.DRAW_OBJECT) {
                val name = previous as? COSName ?: return
                val obj = objects.getCOSDictionary(name) ?: return
                // Forms without their own resources can draw other objects from this page.
                if (obj.getCOSName(COSName.SUBTYPE) == COSName.FORM &&
                    obj.getCOSDictionary(COSName.RESOURCES) == null
                ) {
                    return
                }
                used.setItem(name, objects.getItem(name))
            }
            previous = token
        }
    } catch (_: Exception) {
        return
    } finally {
        parser?.close()
    }

    if (used.size() == objects.size()) return
    val filtered = PDResources(COSDictionary(dictionary).apply {
        setItem(COSName.XOBJECT, used)
    })
    when (this) {
        is PDPage -> resources = filtered
        is PDFormXObject -> resources = filtered
    }
}

internal fun PDDocument.importPagesForCopy(sourcePages: List<PDPage>): List<PDPage> {
    val importedPages = sourcePages.map { source ->
        importPage(source).apply {
            if (source.resources != null && !source.cosObject.containsKey(COSName.RESOURCES)) {
                resources = source.resources
            }
        }
    }
    val pageMapping = sourcePages.zip(importedPages).associate { [source, imported] ->
        source.cosObject to imported.cosObject
    }

    fun remapDestination(destination: COSBase?): COSBase? {
        val array = destination as? COSArray ?: return destination
        if (array.size() == 0) return destination
        val page = array.getObject(0) as? COSDictionary ?: return destination
        if (page.getCOSName(COSName.TYPE) != COSName.PAGE) return destination
        return COSArray().apply {
            addAll(array)
            set(0, pageMapping[page] ?: COSNull.NULL)
        }
    }

    sourcePages.zip(importedPages).forEach { [source, imported] ->
        imported.annotations = source.annotations.map { annotation ->
            val dictionary = COSDictionary(annotation.cosObject).apply {
                removeItem(COSName.P)
                getDictionaryObject(COSName.DEST)?.let { destination ->
                    setItem(COSName.DEST, remapDestination(destination))
                }
                val action = getDictionaryObject(COSName.A) as? COSDictionary
                if (action != null && action.getCOSName(COSName.S) == COSName.getPDFName("GoTo")) {
                    setItem(COSName.A, COSDictionary(action).apply {
                        setItem(COSName.D, remapDestination(action.getDictionaryObject(COSName.D)))
                    })
                }
            }
            PDAnnotation.createAnnotation(dictionary)
        }
    }
    return importedPages
}

internal val PDDocument.pageIndices: List<Int> get() = List(numberOfPages) { it }

internal fun PDPageContentStream.setAlpha(alpha: Float) {
    val gs = PDExtendedGraphicsState().apply {
        nonStrokingAlphaConstant = alpha
    }

    setGraphicsStateParameters(gs)
}

internal fun PDPageContentStream.setColor(color: Color) {
    if (color.alpha < 1f) {
        setAlpha(color.alpha)
    }
    setNonStrokingColor(
        AWTColor(
            (color.red * 255).roundToInt(),
            (color.green * 255).roundToInt(),
            (color.blue * 255).roundToInt(),
            (color.alpha * 255).roundToInt()
        )
    )
}

internal fun PDPageContentStream.setColor(color: Int) = setColor(Color(color))

internal fun <T> PDDocument.createPage(
    page: PDPage,
    graphics: PDPageContentStream.() -> T
) {
    addPage(page)
    writePage(
        page = page,
        overwrite = true,
        graphics = graphics
    )
}

internal fun <T> PDDocument.writePage(
    page: PDPage,
    overwrite: Boolean = false,
    graphics: PDPageContentStream.() -> T
) = if (overwrite) {
    PDPageContentStream(this, page)
} else {
    PDPageContentStream(
        this,
        page,
        PDPageContentStream.AppendMode.APPEND,
        true,
        true
    )
}.applyUse(graphics)

internal fun safeOpenPdf(
    uri: String,
    password: String?
): PDDocument {
    val inputUri = uri.toUri()
    fun load(memoryUsage: MemoryUsageSetting): PDDocument = try {
        Loader.loadPDF(appContext, inputUri, password.orEmpty(), memoryUsage.streamCache)
    } catch (e: FileNotFoundException) {
        throw InputFileNotFoundException(e)
    }

    return try {
        load(BaseMemoryConfig)
    } catch (t: Throwable) {
        if (t is InvalidPasswordException || t is InputFileNotFoundException) throw t

        "failed to open pdf from $uri - trying again".makeLog("openPdf")

        load(MemoryUsageSetting.setupTempFileOnly())
    }
}

internal fun Bitmap.asXObject(
    document: PDDocument,
    quality: Float
): PDImageXObject = if (quality >= 1f) {
    LosslessFactory.createFromImage(document, this)
} else {
    JPEGFactory.createFromImage(document, this, quality.coerceAtLeast(0f)).apply {
        colorProfile()?.let {
            setColorProfile(
                document = document,
                icc = it
            )
        }
    }
}

internal fun PDImageXObject.setColorProfile(
    document: PDDocument,
    icc: ByteArray
) {
    if (icc.size < 132 || ByteBuffer.wrap(icc).int != icc.size) return
    if (icc.decodeToString(36, 40) != "acsp") return
    val [alternate, channels] = when (icc.decodeToString(16, 20)) {
        "GRAY" -> COSName.DEVICEGRAY to 1
        "RGB " -> COSName.DEVICERGB to 3
        "CMYK" -> COSName.DEVICECMYK to 4
        else -> return
    }
    if (cosObject.getCOSName(COSName.COLORSPACE) != alternate) return

    val profile = PDStream(document, icc.inputStream(), COSName.FLATE_DECODE)
    profile.cosObject.setInt(COSName.N, channels)
    profile.cosObject.setItem(COSName.ALTERNATE, alternate)
    cosObject.setItem(COSName.COLORSPACE, COSArray().apply {
        add(COSName.ICCBASED)
        add(profile.cosObject)
    })
}

internal inline fun <T> createPdf(action: (PDDocument) -> T) =
    PDDocument(BaseMemoryConfig.streamCache).use(action)

internal fun List<Int>?.orAll(document: PDDocument) = orEmpty().ifEmpty { document.pageIndices }

internal inline fun PDDocument.transformImages(
    quality: Float,
    transform: (Bitmap) -> Bitmap
) {
    pages.forEach { page ->
        page.resources.apply {
            for (name in xObjectNames) {
                val image = getXObject(name)
                    .safeCast<PDImageXObject>()
                    ?.image
                    ?.let(transform)
                    ?.asXObject(
                        document = this@transformImages,
                        quality = quality
                    ) ?: continue

                put(name, image)
            }
        }
    }
}

internal fun PDRectangle.crop(
    rotation: Int,
    rect: RectModel
): PDRectangle {
    val width = width
    val height = height
    val originX = lowerLeftX
    val originY = lowerLeftY

    return when (rotation) {
        90 -> PDRectangle(
            originX + rect.top * width,
            originY + rect.left * height,
            (rect.bottom - rect.top) * width,
            (rect.right - rect.left) * height
        )

        180 -> PDRectangle(
            originX + (1f - rect.right) * width,
            originY + rect.top * height,
            (rect.right - rect.left) * width,
            (rect.bottom - rect.top) * height
        )

        270 -> PDRectangle(
            originX + (1f - rect.bottom) * width,
            originY + (1f - rect.right) * height,
            (rect.bottom - rect.top) * width,
            (rect.right - rect.left) * height
        )

        else -> PDRectangle(
            originX + rect.left * width,
            originY + (1f - rect.bottom) * height,
            (rect.right - rect.left) * width,
            (rect.bottom - rect.top) * height
        )
    }
}