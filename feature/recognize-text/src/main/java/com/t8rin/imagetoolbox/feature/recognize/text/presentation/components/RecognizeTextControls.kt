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

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.CameraAlt
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.Image
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.ui.theme.mixedContainer
import com.t8rin.imagetoolbox.core.ui.theme.onMixedContainer
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.ImagePickerMode
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.localImagePickerMode
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.controls.ImageTransformBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedCircularProgressIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.LinkPreviewList
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionEngine
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.RecognizeTextScreen
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.screenLogic.RecognizeTextComponent

@Composable
internal fun RecognizeTextControls(
    component: RecognizeTextComponent,
    onShowCropper: () -> Unit,
    onShowImageText: (() -> Unit)?
) {
    val type = component.type
    val isExtraction = type is RecognizeTextScreen.Type.Extraction
    val isLatex = component.recognitionEngine == RecognitionEngine.LaTeX
    val imagePickerMode = localImagePickerMode(Picker.Single)

    val editedText = component.editedText

    val captureImageLauncher = rememberImagePicker(ImagePickerMode.CameraCapture) { list ->
        component.updateType(
            type = RecognizeTextScreen.Type.Extraction(list.firstOrNull())
        )
    }

    val captureImage = captureImageLauncher::pickImage

    val exportLanguagesPicker = rememberFileCreator(
        mimeType = MimeType.Zip,
        onSuccess = component::exportLanguagesTo
    )

    val importLanguagesPicker = rememberFilePicker(
        mimeType = MimeType.Zip,
        onSuccess = { uri: Uri ->
            component.importLanguagesFrom(
                uri = uri,
                onFailure = AppToastHost::showFailureToast
            )
        }
    )

    val onExportLanguages: () -> Unit = {
        exportLanguagesPicker.make(component.generateExportFilename())
    }

    val onImportLanguages: () -> Unit = importLanguagesPicker::pickFile

    if (isExtraction) {
        ImageTransformBar(
            onRotateLeft = component::rotateBitmapLeft,
            onFlip = component::flipImage,
            onRotateRight = component::rotateBitmapRight
        ) {
            if (imagePickerMode != ImagePickerMode.CameraCapture) {
                EnhancedIconButton(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = captureImage
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.camera)
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            EnhancedIconButton(
                containerColor = MaterialTheme.colorScheme.mixedContainer,
                contentColor = MaterialTheme.colorScheme.onMixedContainer,
                onClick = onShowCropper
            ) {
                Icon(
                    imageVector = Icons.Rounded.CropSmall,
                    contentDescription = stringResource(R.string.crop)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        val isLoading = component.isTextLoading
        AnimatedVisibility(
            visible = !isLatex && (isLoading || onShowImageText != null)
        ) {
            PreferenceItemOverload(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                title = stringResource(R.string.select_text),
                subtitle = stringResource(R.string.select_text_sub),
                onClick = onShowImageText?.takeUnless { isLoading },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = ShapeDefaults.extraLarge,
                startIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null
                    )
                },
                endIcon = {
                    AnimatedContent(targetState = isLoading) { loading ->
                        if (loading) {
                            EnhancedCircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(Icons.Outlined.SelectAll, null)
                        }
                    }
                }
            )
        }
    }
    FilterSelectionBar(
        addedFilters = component.filtersAdded,
        onContrastClick = component::toggleContrastFilter,
        onThresholdClick = component::toggleThresholdFilter,
        onSharpnessClick = component::toggleSharpnessFilter
    )
    Spacer(modifier = Modifier.height(16.dp))
    RecognitionEngineSelector(
        value = component.recognitionEngine,
        onValueChange = component::setRecognitionEngine
    )
    AnimatedVisibility(
        visible = component.recognitionEngine == RecognitionEngine.PaddleOCRv5,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            PaddleOCRModelSelector(
                value = component.paddleOCRModel,
                updateKey = component.paddleOCRModelsUpdateKey,
                isDownloaded = component::isPaddleOCRModelDownloaded,
                onValueChange = component::setPaddleOCRModel,
                onDeleteModel = component::deletePaddleOCRModel
            )
        }
    }
    AnimatedVisibility(
        visible = component.recognitionEngine == RecognitionEngine.Tesseract,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            RecognizeLanguageSelector(
                currentRecognitionType = component.recognitionType,
                value = component.selectedLanguages,
                availableLanguages = component.languages,
                onValueChange = { codeList, recognitionType ->
                    component.onLanguagesSelected(codeList)
                    component.setRecognitionType(recognitionType)
                    component.startRecognition()
                },
                onDeleteLanguage = { language, types ->
                    component.deleteLanguage(
                        language = language,
                        types = types
                    )
                },
                onImportLanguages = onImportLanguages,
                onExportLanguages = onExportLanguages
            )
        }
    }
    if (isExtraction) {
        LinkPreviewList(
            text = editedText ?: "",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        OCRTextPreviewItem(
            text = editedText,
            onTextEdit = { newText ->
                if (editedText != null) {
                    component.updateEditedText(newText)
                }
            },
            isLoading = component.isTextLoading,
            loadingProgress = component.textLoadingProgress,
            accuracy = component.recognitionData?.accuracy,
            isLatex = isLatex
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    AnimatedVisibility(
        visible = component.recognitionEngine == RecognitionEngine.Tesseract,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            RecognitionTypeSelector(
                value = component.recognitionType,
                onValueChange = component::setRecognitionType
            )
            Spacer(modifier = Modifier.height(8.dp))
            ModelTypeSelector(
                value = component.segmentationMode,
                onValueChange = component::setSegmentationMode
            )
            Spacer(modifier = Modifier.height(8.dp))
            OcrEngineModeSelector(
                value = component.ocrEngineMode,
                onValueChange = component::setOcrEngineMode
            )
            Spacer(modifier = Modifier.height(8.dp))
            TessParamsSelector(
                value = component.params,
                onValueChange = component::updateParams,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
