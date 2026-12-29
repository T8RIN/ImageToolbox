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

package com.t8rin.imagetoolbox.feature.pdf_tools.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color.WHITE
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.core.text.HtmlCompat
import com.t8rin.exif.ExifInterface
import com.t8rin.imagetoolbox.core.data.utils.aspectRatio
import com.t8rin.imagetoolbox.core.data.utils.observeHasChanges
import com.t8rin.imagetoolbox.core.domain.PDF
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleDirection
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.image.model.ScaleColorSpace
import com.t8rin.imagetoolbox.core.domain.model.sizeTo
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.mimeType
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.HocrData
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.HocrPageBox
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.HocrWord
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.PdfPageImage
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.asXObject
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.createPage
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.createPdf
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.defaultFont
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.readPdfJpeg
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.safeOpenPdf
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.save
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.setMetadata
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfHelper
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCheckResult
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCreationParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMetadata
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.t8rin.logger.makeLog
import com.t8rin.opencv_tools.image_comparison.ImageDiffTool
import com.t8rin.opencv_tools.image_comparison.model.ComparisonType
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.graphics.blend.BlendMode
import com.tom_roush.pdfbox.rendering.ImageType
import com.tom_roush.pdfbox.rendering.PDFRenderer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.io.deleteRecursively
import kotlin.io.outputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.use
import android.graphics.Matrix as AndroidMatrix
import android.graphics.pdf.PdfRenderer as AndroidPdfRenderer

private const val MAX_RENDERED_PDF_PAGE_DIMENSION = 4096
private const val MAX_RENDERED_PDF_PAGE_PIXELS = 12_000_000

internal class AndroidPdfHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appScope: AppScope,
    private val shareProvider: ShareProvider,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageScaler: ImageScaler<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : PdfHelper, DispatchersHolder by dispatchersHolder {

    companion object {
        private const val SIGNATURES_LIMIT = 20

        val HOCR_PAGE_REGEX = Regex(
            pattern = "<(?:div|span)[^>]*class=[\"'][^\"']*ocr_page[^\"']*[\"'][^>]*title=[\"'][^\"']*bbox\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)[^\"']*[\"'][^>]*>",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val HOCR_WORD_REGEX = Regex(
            pattern = "<span[^>]*class=[\"'][^\"']*ocrx_word[^\"']*[\"'][^>]*title=[\"'][^\"']*bbox\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)[^\"']*[\"'][^>]*>(.*?)</span>",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val HOCR_TAG_REGEX = Regex("<[^>]+>")
        val PDF_CONTROL_REGEX = Regex("[\\p{Cntrl}&&[^\\n\\r\\t]]")
    }

    private val signaturesDir: File get() = File(context.filesDir, "signatures").apply(File::mkdirs)

    private val updateFlow: MutableSharedFlow<Unit> = MutableSharedFlow()

    private var _masterPassword: String? = null
    val masterPassword: String? get() = _masterPassword

    override val savedSignatures: StateFlow<List<String>> =
        merge(
            updateFlow,
            signaturesDir.observeHasChanges().debounce(100)
        ).map {
            signaturesDir
                .listFiles()
                .orEmpty()
                .sortedByDescending { it.lastModified() }
                .map { it.toUri().toString() }
        }.stateIn(
            scope = appScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    override suspend fun saveSignature(signature: Any): Boolean {
        return runSuspendCatching {
            val currentSignatures = savedSignatures.value

            if (currentSignatures.size + 1 > SIGNATURES_LIMIT) {
                currentSignatures.last().toUri().toFile().delete()
            }

            File(signaturesDir, "signature_${System.currentTimeMillis()}.png")
                .outputStream()
                .use { out ->
                    imageGetter.getImage(signature)?.compress(
                        Bitmap.CompressFormat.PNG,
                        100,
                        out
                    )
                }
            updateFlow.emit(Unit)
        }.onFailure {
            it.makeLog("saveSignature")
        }.isSuccess
    }

    override fun setMasterPassword(password: String?) {
        _masterPassword = password
    }

    override fun createTempName(key: String, uri: String?): String = tempName(
        key = key,
        uri = uri
    ).removePrefix(PDF)

    override fun clearPdfCache(uri: String?) {
        appScope.launch {
            runCatching {
                if (uri.isNullOrBlank()) {
                    File(context.cacheDir, "pdf").deleteRecursively()
                } else {
                    context.contentResolver.delete(uri.toUri(), null, null)
                }
            }.onFailure {
                "failed to delete $uri".makeLog("delete")
            }
        }
    }

    override suspend fun checkPdf(uri: String): PdfCheckResult =
        checkPdf(uri, masterPassword, decryptWithoutPassword = false)

    override suspend fun checkPdf(
        uri: String,
        password: String?
    ): PdfCheckResult = checkPdf(uri, password, decryptWithoutPassword = true)

    private suspend fun checkPdf(
        uri: String,
        password: String?,
        decryptWithoutPassword: Boolean
    ): PdfCheckResult = try {
        withPdfOutput { onSaved ->
            withContext(defaultDispatcher) {
                usePdf(uri, password) { document ->
                    val pageCount = document.numberOfPages
                    if (!password.isNullOrBlank() || (decryptWithoutPassword && document.isEncrypted)) {
                        PdfCheckResult.Protected.Unlocked(
                            decryptedUri = document.save(
                                filename = uri.toUri().filename()?.let { "$PDF$it" } ?: tempName(
                                    key = "unlocked",
                                    uri = uri
                                )
                            ).also(onSaved),
                            pageCount = pageCount
                        )
                    } else {
                        PdfCheckResult.Open(pageCount)
                    }
                }
            }
        }
    } catch (t: Throwable) {
        currentCoroutineContext().ensureActive()
        if (t is InvalidPasswordException) PdfCheckResult.Protected.NeedsPassword
        else PdfCheckResult.Failure(t)
    }.makeLog("checkPdf")

    internal suspend fun <T> withPdfOutput(
        block: suspend (onSaved: (String) -> Unit) -> T
    ): T {
        var pending: String? = null
        try {
            val result = block { pending = it }
            currentCoroutineContext().ensureActive()
            return result
        } catch (throwable: Throwable) {
            pending?.let(::clearPdfCache)
            throw throwable
        }
    }

    internal fun tempName(
        key: String,
        uri: String? = null
    ): String {
        val keyFixed = if (key.isBlank()) "_" else "_${key}_"

        return PDF + (uri?.toUri()?.filename()?.substringBeforeLast('.')?.let {
            "${it}${keyFixed.removeSuffix("_")}.pdf"
        } ?: "PDF$keyFixed${timestamp()}_${
            Random(Random.nextInt()).hashCode().toString().take(4)
        }.pdf")
    }

    internal inline fun <T> usePdf(
        uri: String,
        password: String? = masterPassword,
        action: (PDDocument) -> T
    ): T = openPdf(
        uri = uri,
        password = password
    ).use(action)

    internal fun openPdf(
        uri: String,
        password: String? = masterPassword
    ): PDDocument = safeOpenPdf(
        uri = uri,
        password = password
    )

    inline fun <T> useAndroidPdfRenderer(
        uri: String,
        action: (AndroidPdfRenderer) -> T
    ): T = context.contentResolver.openFileDescriptor(
        uri.toUri(),
        "r"
    )?.use { fileDescriptor ->
        AndroidPdfRenderer(fileDescriptor).use(action)
    } ?: error(getString(R.string.something_went_wrong))

    fun AndroidPdfRenderer.safeRenderDpi(
        pageIndex: Int,
        dpi: Float
    ): Bitmap {
        val scale = dpi / 72f

        return try {
            renderPage(pageIndex, scale)
        } catch (t1: Throwable) {
            t1.makeLog("safeRenderDpi")
            System.gc()
            try {
                renderPage(pageIndex, 1f)
            } catch (t2: Throwable) {
                t2.makeLog("safeRenderDpi")
                System.gc()
                renderPage(pageIndex, 0.5f)
            }
        } finally {
            System.gc()
        }
    }

    private fun AndroidPdfRenderer.renderPage(
        pageIndex: Int,
        scale: Float
    ): Bitmap = openPage(pageIndex).use { page ->
        val pageWidth = page.width.coerceAtLeast(1)
        val pageHeight = page.height.coerceAtLeast(1)
        val safeScale = safeScale(
            width = pageWidth.toFloat(),
            height = pageHeight.toFloat(),
            scale = scale
        )

        createBitmap(
            (pageWidth * safeScale).toInt().coerceAtLeast(1),
            (pageHeight * safeScale).toInt().coerceAtLeast(1)
        ).apply {
            eraseColor(WHITE)
            page.render(
                this,
                null,
                AndroidMatrix().apply { setScale(safeScale, safeScale) },
                AndroidPdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
            )
            setHasAlpha(false)
        }
    }

    val AndroidPdfRenderer.pageIndices: List<Int>
        get() = List(pageCount) { it }

    internal fun PDDocument.renderPage(
        renderer: PDFRenderer,
        index: Int,
        scale: Float,
        mode: PdfPageRenderMode
    ): Bitmap {
        val page = getPage(index)
        val box = page.cropBox
        return renderer.renderImage(
            index,
            safeScale(
                width = box.width,
                height = box.height,
                scale = scale * page.userUnit
            ),
            when (mode) {
                PdfPageRenderMode.Transparent -> ImageType.ARGB
                PdfPageRenderMode.Grayscale -> ImageType.GRAY
                PdfPageRenderMode.BlackAndWhite -> ImageType.BINARY
                else -> ImageType.RGB
            }
        )
    }

    private fun safeScale(
        width: Float,
        height: Float,
        scale: Float
    ): Float {
        val dimensionScale = MAX_RENDERED_PDF_PAGE_DIMENSION / max(width, height)
        val pixelScale = sqrt(MAX_RENDERED_PDF_PAGE_PIXELS / (width.toDouble() * height)).toFloat()
        return minOf(scale.coerceAtLeast(0.01f), dimensionScale, pixelScale)
    }

    internal suspend fun PDDocument.save(
        filename: String,
        password: String? = null,
        metadata: PdfMetadata? = PdfMetadata.Empty
    ): String {
        if (metadata != PdfMetadata.Empty) {
            setMetadata(metadata)
        }

        return shareProvider.cacheDataOrThrow(
            filename = filename,
            writeData = {
                save(
                    writeable = it,
                    password = password
                )
            }
        )
    }

    internal fun parseHocrData(hocr: String): HocrData {
        val pageBox = HOCR_PAGE_REGEX.find(hocr)?.let { match ->
            val left = match.groupValues.getOrNull(1)?.toFloatOrNull() ?: return@let null
            val top = match.groupValues.getOrNull(2)?.toFloatOrNull() ?: return@let null
            val right = match.groupValues.getOrNull(3)?.toFloatOrNull() ?: return@let null
            val bottom = match.groupValues.getOrNull(4)?.toFloatOrNull() ?: return@let null
            HocrPageBox(
                width = (right - left).coerceAtLeast(1f),
                height = (bottom - top).coerceAtLeast(1f)
            )
        }

        val words = HOCR_WORD_REGEX
            .findAll(hocr)
            .mapNotNull { match ->
                val left = match.groupValues.getOrNull(1)?.toFloatOrNull() ?: return@mapNotNull null
                val top = match.groupValues.getOrNull(2)?.toFloatOrNull() ?: return@mapNotNull null
                val right =
                    match.groupValues.getOrNull(3)?.toFloatOrNull() ?: return@mapNotNull null
                val bottom =
                    match.groupValues.getOrNull(4)?.toFloatOrNull() ?: return@mapNotNull null
                val rawText = match.groupValues.getOrNull(5).orEmpty()
                val text = HtmlCompat
                    .fromHtml(rawText.replace(HOCR_TAG_REGEX, ""), HtmlCompat.FROM_HTML_MODE_LEGACY)
                    .toString()
                    .trim()
                    .takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null

                HocrWord(
                    left = left,
                    top = top,
                    right = right,
                    bottom = bottom,
                    text = text
                )
            }
            .toList()

        return HocrData(
            pageBox = pageBox,
            words = words
        )
    }

    internal fun String.cleanPdfText(font: PDFont): String {
        val text = replace(PDF_CONTROL_REGEX, "").take(2000)

        return buildString(text.length) {
            var index = 0
            while (index < text.length) {
                val codePoint = text.codePointAt(index)
                if (font.canEncode(codePoint)) appendCodePoint(codePoint)
                index += Character.charCount(codePoint)
            }
        }
    }

    private fun PDFont.canEncode(codePoint: Int): Boolean {
        return runCatching {
            encode(String(Character.toChars(codePoint)))
        }.isSuccess
    }

    private suspend fun prepareImageForPdf(
        uri: String,
        scale: Float
    ): Bitmap? {
        val image = imageGetter.getImage(data = uri) ?: return null
        if (scale == 1f) return image
        return imageScaler.scaleImage(
            image = image,
            width = (image.width * scale).roundToInt().coerceAtLeast(1),
            height = (image.height * scale).roundToInt().coerceAtLeast(1),
            resizeType = ResizeType.Flexible
        ).also { if (it !== image) image.recycle() }
    }

    private suspend fun getPdfImageWidth(
        uri: String,
        scale: Float
    ): Int? {
        val [width, height] = runCatching {
            val input = uri.toUri()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(input)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val rotated = when (bounds.outMimeType) {
                "image/jpeg", "image/webp" -> context.contentResolver.openInputStream(input)?.use {
                    ExifInterface(it).rotationDegrees % 180 != 0
                } ?: return@runCatching null

                "image/png", "image/gif", "image/bmp" -> false
                else -> return@runCatching null
            }
            if (rotated) bounds.outHeight sizeTo bounds.outWidth
            else bounds.outWidth sizeTo bounds.outHeight
        }.getOrNull() ?: imageGetter.getImage(data = uri)?.run {
            (width sizeTo height).also { recycle() }
        } ?: return null

        val target = (max(width, height) * scale).roundToInt().coerceAtLeast(1)
        return if (width >= height) target
        else (target.toLong() * width / height).toInt().coerceAtLeast(1)
    }

    internal suspend fun createPdfFromImages(
        imageUris: List<String>,
        params: PdfCreationParams,
        addTextLayer: (PDPageContentStream.(
            pageIndex: Int,
            pageWidth: Float,
            pageHeight: Float,
            font: PDFont
        ) -> Unit)? = null
    ): String = createPdf { document ->
        val scale = params.preset.value / 100f
        val widths = if (params.scaleDirection == ImageScaleDirection.None) {
            emptyList()
        } else imageUris.map { uri ->
            currentCoroutineContext().ensureActive()
            getPdfImageWidth(
                uri = uri,
                scale = scale
            )
        }
        val targetWidth = params.scaleDirection.targetDimension(widths.filterNotNull())
        val font by lazy { document.defaultFont }

        imageUris.forEachIndexed { index, uri ->
            currentCoroutineContext().ensureActive()
            val canEmbedJpeg = params.quality == 100 && scale == 1f &&
                    (targetWidth == null || targetWidth == widths[index])
            val jpeg = if (canEmbedJpeg) {
                runSuspendCatching {
                    val input = uri.toUri()
                    if (input.mimeType(context) != "image/jpeg") return@runSuspendCatching null
                    context.contentResolver.openInputStream(input)?.use {
                        document.readPdfJpeg(it).takeIf { page ->
                            targetWidth == null || page.width.toInt() == targetWidth
                        }
                    }
                }.onFailure {
                    it.makeLog("createPdf")
                }.getOrNull()
            } else null

            val pageImage = jpeg ?: run {
                val image = prepareImageForPdf(
                    uri = uri,
                    scale = scale
                ) ?: return@forEachIndexed
                val bitmap = if (targetWidth != null && image.width != targetWidth) {
                    imageScaler.scaleImage(
                        image = image,
                        width = targetWidth,
                        height = (targetWidth / image.aspectRatio).toInt().coerceAtLeast(1),
                        imageScaleMode = ImageScaleMode.Bicubic(ScaleColorSpace.SRGB)
                    )
                } else image
                try {
                    PdfPageImage(
                        image = bitmap.asXObject(
                            document = document,
                            quality = params.quality / 100f
                        )
                    )
                } finally {
                    if (bitmap !== image) bitmap.recycle()
                    image.recycle()
                }
            }

            val pageWidth = pageImage.width
            val pageHeight = pageImage.height
            document.createPage(PDPage(PDRectangle(pageWidth, pageHeight))) {
                drawImage(pageImage.image, pageImage.matrix)
                addTextLayer?.invoke(this, index, pageWidth, pageHeight, font)
            }
        }

        if (document.numberOfPages == 0) error("No PDF created")
        shareProvider.cacheData(
            writeData = document::save,
            filename = createTempName(key = "")
        ) ?: error("No PDF created")
    }

    internal fun String.fitPdfWidth(
        font: PDFont,
        fontSize: Float,
        maxWidth: Float
    ): String {
        if (isEmpty()) return this
        if (font.getStringWidth(this) / 1000f * fontSize <= maxWidth) return this

        val suffix = "…"
        var result = this
        while (result.isNotEmpty()) {
            result = result.dropLast(1)
            val candidate = result.trimEnd() + suffix
            if (font.getStringWidth(candidate) / 1000f * fontSize <= maxWidth) {
                return candidate
            }
        }
        return ""
    }

    internal fun createPdfDifferenceBitmap(
        first: Bitmap?,
        second: Bitmap?,
        highlightColor: Int,
        comparisonType: ComparisonType
    ): Bitmap {
        val sourceWidth = max(first?.width ?: 1, second?.width ?: 1)
        val sourceHeight = max(first?.height ?: 1, second?.height ?: 1)
        val scale = min(1f, 1600f / max(sourceWidth, sourceHeight))
        val width = (sourceWidth * scale).roundToInt().coerceAtLeast(1)
        val height = (sourceHeight * scale).roundToInt().coerceAtLeast(1)
        val firstPage = first?.scale(width, height) ?: createBitmap(width, height).apply {
            eraseColor(WHITE)
        }
        val secondPage = second?.scale(width, height) ?: createBitmap(width, height).apply {
            eraseColor(WHITE)
        }

        return ImageDiffTool.highlightDifferences(
            input = firstPage,
            other = secondPage,
            comparisonType = comparisonType,
            highlightColor = highlightColor
        ).highlightedBitmap.apply {
            setHasAlpha(false)
        }
    }

    internal fun BlendingMode.toPdfBlendMode(): BlendMode = when (this) {
        BlendingMode.Multiply -> BlendMode.MULTIPLY
        BlendingMode.Screen -> BlendMode.SCREEN
        BlendingMode.Overlay -> BlendMode.OVERLAY
        BlendingMode.Darken -> BlendMode.DARKEN
        BlendingMode.Lighten -> BlendMode.LIGHTEN
        BlendingMode.ColorDodge -> BlendMode.COLOR_DODGE
        BlendingMode.ColorBurn -> BlendMode.COLOR_BURN
        BlendingMode.Hardlight -> BlendMode.HARD_LIGHT
        BlendingMode.Softlight -> BlendMode.SOFT_LIGHT
        BlendingMode.Difference -> BlendMode.DIFFERENCE
        BlendingMode.Exclusion -> BlendMode.EXCLUSION
        BlendingMode.Hue -> BlendMode.HUE
        BlendingMode.Saturation -> BlendMode.SATURATION
        BlendingMode.Color -> BlendMode.COLOR
        BlendingMode.Luminosity -> BlendMode.LUMINOSITY
        else -> BlendMode.SCREEN
    }

}