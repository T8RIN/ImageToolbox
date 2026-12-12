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

package com.t8rin.imagetoolbox.feature.recognize.text.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberPrevious
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionEngine
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.screenLogic.RecognizeTextComponent

@Composable
internal fun RecognizeTextDownloadDataDialog(component: RecognizeTextComponent) {
    val downloadData = component.downloadDialogData
    val downloadModel = component.showModelDownloadDialog
    val prompt = when {
        downloadModel && component.recognitionEngine == RecognitionEngine.LaTeX ->
            R.string.latex to stringResource(R.string.download_latex_ocr)

        downloadModel -> R.string.paddle_ocr to stringResource(
            R.string.download_paddle_ocr_description,
            component.paddleOCRModel.englishName
        )

        downloadData.isNotEmpty() -> R.string.no_data to stringResource(
            R.string.download_description,
            downloadData.first().type.displayName,
            downloadData.joinToString(", ") { it.localizedName }
        )

        else -> null
    }
    val previousPrompt = rememberPrevious(prompt) { _, current -> current != null }
    val [title, description] = prompt ?: previousPrompt ?: return

    DownloadLanguageDialog(
        visible = prompt != null,
        canCancelDownload = downloadModel,
        title = title,
        description = description,
        onDownloadRequest = { onProgress ->
            val onComplete = {
                AppToastHost.showConfetti()
                component.startRecognition()
            }
            if (downloadModel) {
                component.downloadRecognitionModel(onProgress, onComplete)
            } else {
                component.downloadTrainData(
                    type = downloadData.first().type,
                    languageCode = downloadData.joinToString("+") { it.languageCode },
                    onProgress = onProgress,
                    onComplete = onComplete
                )
            }
        },
        onDismiss = {
            if (downloadModel) component.clearModelDownloadDialog()
            else component.clearDownloadDialogData()
        }
    )
}
