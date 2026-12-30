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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.ocr.screenLogic

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.ocr.OCRPdfToolContent
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.RecognizeTextScreen
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class OCRPdfToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: PdfToolsScreen.OCR,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    pdfManager: PdfManager,
    fileController: FileController,
    shareProvider: ShareProvider,
    dispatchersHolder: DispatchersHolder
) : BatchPdfToolComponent(
    initialUris = screen.uris,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext,
    pdfManager = pdfManager,
    shareProvider = shareProvider,
    fileController = fileController
) {
    override val extraDataType: ExtraDataType = ExtraDataType.File
    override val mimeType: MimeType.Single = MimeType.Txt
    private val sharedNames = mutableMapOf<String, Int>()

    override fun createFilename(uri: Uri?): String =
        "${uri?.filename()?.substringBeforeLast('.') ?: timestamp()}_extracted.txt"

    fun navigateToOcr() {
        processPdfs(
            process = pdfManager::extractPagesFromPdf,
            onSuccess = { results ->
                val pages = results.flatten().map(String::toUri)
                onNavigate(
                    RecognizeTextScreen(RecognizeTextScreen.Type.WriteToFile(pages))
                )
            },
            onFailure = {
                AppToastHost.showFailureToast(it)
                if (uris.size == 1) {
                    replaceUris(emptyList())
                }
            }
        )
    }

    override suspend fun savePdf(input: String, output: Uri): SaveResult {
        val processed = stripText(input)
        return fileController.writeBytes(
            uri = output.toString(),
            block = {
                it.writeBytes(processed)
            }
        )
    }

    override suspend fun processPdf(uri: String): String {
        if (done == 0) sharedNames.clear()
        val processed = stripText(uri)
        val filename = createFilename(uri.toUri())
        val count = (sharedNames[filename] ?: 0) + 1
        return shareProvider.cacheDataOrThrow(
            filename = if (count == 1) filename else "${filename.removeSuffix(".txt")} ($count).txt",
            writeData = {
                it.writeBytes(processed)
            }
        ).also { sharedNames[filename] = count }
    }

    private suspend fun stripText(uri: String): ByteArray = pdfManager.stripText(
        uri = uri
    ).mapIndexed { index, text ->
        "--- ${getString(R.string.page)} ${index + 1} ---\n$text\n\n"
    }.joinToString("").encodeToByteArray()

    @Composable
    override fun Content() = OCRPdfToolContent(this)
}