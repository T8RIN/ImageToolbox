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

@file:Suppress("FunctionName")

package com.t8rin.imagetoolbox.feature.recognize.text.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.cropper.model.AspectRatio
import com.t8rin.cropper.model.OutlineType
import com.t8rin.cropper.model.RectCropShape
import com.t8rin.cropper.settings.CropDefaults
import com.t8rin.cropper.settings.CropOutlineProperty
import com.t8rin.imagetoolbox.core.data.utils.asDomain
import com.t8rin.imagetoolbox.core.data.utils.toCoil
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ImageTransformer
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.MetadataTag
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.model.FileSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenameSelectionData
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.onSuccess
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggle
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.filters.domain.FilterProvider
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Language
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.SearchablePdfPage
import com.t8rin.imagetoolbox.feature.recognize.text.domain.DownloadData
import com.t8rin.imagetoolbox.feature.recognize.text.domain.ImageTextReader
import com.t8rin.imagetoolbox.feature.recognize.text.domain.OCRLanguage
import com.t8rin.imagetoolbox.feature.recognize.text.domain.OcrEngineMode
import com.t8rin.imagetoolbox.feature.recognize.text.domain.PaddleOCRModel
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionData
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionEngine
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionType
import com.t8rin.imagetoolbox.feature.recognize.text.domain.SegmentationMode
import com.t8rin.imagetoolbox.feature.recognize.text.domain.TessParams
import com.t8rin.imagetoolbox.feature.recognize.text.domain.TextRecognitionResult
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.RecognizeTextContent
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.RecognizeTextScreen
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.components.UiDownloadData
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.components.toUi
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt
import coil3.transform.Transformation as CoilTransformation

class RecognizeTextComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: RecognizeTextScreen,
    @Assisted onGoBack: () -> Unit,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageTextReader: ImageTextReader,
    private val settingsManager: SettingsManager,
    private val imageTransformer: ImageTransformer<Bitmap>,
    private val filterProvider: FilterProvider<Bitmap>,
    private val imageScaler: ImageScaler<Bitmap>,
    private val shareProvider: ShareProvider,
    private val fileController: FileController,
    private val pdfManager: PdfManager,
    private val filenameCreator: FilenameCreator,
    resourceManager: ResourceManager,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ResourceManager by resourceManager, ScreenComponent {

    val initialType get() = screen.type

    init {
        debounce {
            initialType?.let(::updateType)
        }
    }

    private val _segmentationMode: MutableState<SegmentationMode> =
        mutableStateOf(SegmentationMode.PSM_AUTO_OSD)
    val segmentationMode by _segmentationMode

    private val _ocrEngineMode: MutableState<OcrEngineMode> = mutableStateOf(OcrEngineMode.DEFAULT)
    val ocrEngineMode by _ocrEngineMode

    private val _recognitionEngine: MutableState<RecognitionEngine> =
        mutableStateOf(RecognitionEngine.Tesseract)
    val recognitionEngine by _recognitionEngine

    private val _paddleOCRModel: MutableState<PaddleOCRModel> =
        mutableStateOf(PaddleOCRModel.CJK)

    val paddleOCRModel: PaddleOCRModel
        get() = if (recognitionEngine == RecognitionEngine.PaddleOCRv6) {
            PaddleOCRModel.UniversalV6
        } else {
            _paddleOCRModel.value
        }

    private val _paddleOCRModelsUpdateKey = mutableIntStateOf(0)
    val paddleOCRModelsUpdateKey by _paddleOCRModelsUpdateKey

    private val _params: MutableState<TessParams> = mutableStateOf(TessParams.Default)
    val params by _params

    private val _selectedLanguages = mutableStateOf(listOf(OCRLanguage.Default))
    val selectedLanguages by _selectedLanguages

    private var isRecognitionTypeSet = false
    private val _recognitionType = mutableStateOf(RecognitionType.Standard)
    val recognitionType by _recognitionType

    private val _type = mutableStateOf<RecognizeTextScreen.Type?>(null)
    val type by _type

    val uris: List<Uri>
        get() = when (val target = type) {
            is RecognizeTextScreen.Type.WriteToFile -> target.uris ?: emptyList()
            is RecognizeTextScreen.Type.WriteToMetadata -> target.uris ?: emptyList()
            is RecognizeTextScreen.Type.WriteToSearchablePdf -> target.uris ?: emptyList()
            else -> emptyList()
        }

    val onGoBack: () -> Unit = {
        if (type == null) onGoBack()
        else {
            if (type is RecognizeTextScreen.Type.Extraction) {
                clearExtraction()
            } else {
                _recognitionData.update { null }
            }
            _type.update { null }
        }
    }

    private val _recognitionData = mutableStateOf<RecognitionData?>(null)
    val recognitionData by _recognitionData

    private val _imageTextPreview = mutableStateOf<ImageTextPreview?>(null)
    internal val imageTextPreview: ImageTextPreview?
        get() = _imageTextPreview.value?.takeIf {
            it.filters == filtersAdded && it.hocr == recognitionData?.hocr
        }

    val text: String? get() = recognitionData?.text?.takeIf { it.isNotEmpty() }

    private val _editedText = mutableStateOf(text)
    val editedText by _editedText

    private val _textLoadingProgress: MutableState<Int> = mutableIntStateOf(-1)
    val textLoadingProgress by _textLoadingProgress

    private val _languages: MutableState<List<OCRLanguage>> = mutableStateOf(emptyList())
    val languages by _languages

    private val contrastFilterInstance = createUiFilter(Filter.Contrast::class)

    private val sharpenFilterInstance = createUiFilter(Filter.Sharpen::class)

    private val thresholdFilterInstance = createUiFilter(Filter.Threshold::class)

    private val filtersOrder = listOf(
        contrastFilterInstance,
        sharpenFilterInstance,
        thresholdFilterInstance
    )

    private val _filtersAdded: MutableState<List<Filter<*>>> = mutableStateOf(emptyList())
    val filtersAdded by _filtersAdded

    private val internalBitmap: MutableState<Bitmap?> = mutableStateOf(null)

    private val _previewBitmap: MutableState<Bitmap?> = mutableStateOf(null)
    val previewBitmap: Bitmap? by _previewBitmap

    private val _originalImage = mutableStateOf<OriginalImage?>(null)
    internal val originalImage by _originalImage
    private var imageLoadingJob: Job? by smartJob()

    val currentImageUri: Uri?
        get() = (type as? RecognizeTextScreen.Type.Extraction)?.uri

    private val _rotation: MutableState<Float> = mutableFloatStateOf(0f)

    private val _isFlipped: MutableState<Boolean> = mutableStateOf(false)

    private val _selectedAspectRatio: MutableState<DomainAspectRatio> =
        mutableStateOf(DomainAspectRatio.Free)
    val selectedAspectRatio by _selectedAspectRatio

    private val _cropProperties = mutableStateOf(
        CropDefaults.properties(
            cropOutlineProperty = CropOutlineProperty(
                OutlineType.Rect,
                RectCropShape(
                    id = 0,
                    title = OutlineType.Rect.name
                )
            )
        )
    )
    val cropProperties by _cropProperties

    private val _isExporting: MutableState<Boolean> = mutableStateOf(false)
    val isExporting by _isExporting

    private val _done: MutableState<Int> = mutableIntStateOf(0)
    val done by _done

    private val _left: MutableState<Int> = mutableIntStateOf(-1)
    val left by _left

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving by _isSaving

    private var languagesJob: Job? by smartJob {
        _isExporting.update { false }
    }

    val isTextLoading: Boolean
        get() = textLoadingProgress in 0..100

    private var loadingJob: Job? by smartJob()

    private val _selectionSheetData = mutableStateOf(emptyList<Uri>())
    val selectionSheetData by _selectionSheetData

    private val _downloadDialogData = mutableStateOf<List<UiDownloadData>>(emptyList())
    val downloadDialogData by _downloadDialogData

    private val _showModelDownloadDialog = mutableStateOf(false)
    val showModelDownloadDialog by _showModelDownloadDialog

    private val _downloadProgress = mutableStateOf<DownloadProgress?>(null)
    val downloadProgress by _downloadProgress

    private var downloadJob: Job? by smartJob()

    fun cancelDownload() {
        downloadJob = null
        clearDownloadDialog()
    }

    private fun clearDownloadDialog() {
        _downloadProgress.update { null }
        _downloadDialogData.update { emptyList() }
        _showModelDownloadDialog.update { false }
    }

    fun showSelectionTypeSheet(uris: List<Uri>) {
        _selectionSheetData.update { uris }
    }

    fun hideSelectionTypeSheet() {
        _selectionSheetData.update { emptyList() }
    }

    private fun loadLanguages(
        onComplete: suspend () -> Unit = {}
    ) {
        loadingJob = componentScope.launch {
            delay(200L)
            if (!isRecognitionTypeSet) {
                _recognitionType.update {
                    RecognitionType.entries[settingsManager.getSettingsState().initialOcrMode]
                }
                isRecognitionTypeSet = true
            }
            val data = imageTextReader.getLanguages(recognitionType)
            _selectedLanguages.update { ocrLanguages ->
                ocrLanguages.toMutableList().also { oldList ->
                    data.forEach { ocrLanguage ->
                        ocrLanguages.indexOfFirst {
                            it.code == ocrLanguage.code
                        }.takeIf { it != -1 }?.let { index ->
                            oldList[index] = ocrLanguage
                        }
                    }
                }.ifEmpty {
                    listOf(OCRLanguage.Default)
                }
            }
            _languages.update { data }
            onComplete()
        }
    }

    init {
        loadLanguages()
        componentScope.launch {
            _recognitionEngine.update {
                RecognitionEngine.entries.getOrElse(
                    index = settingsManager.getSettingsState().initialOcrEngine
                ) {
                    RecognitionEngine.Tesseract
                }
            }
            _paddleOCRModel.update {
                PaddleOCRModel.entries.getOrElse(
                    index = settingsManager.getSettingsState().initialPaddleOcrModel
                ) {
                    PaddleOCRModel.CJK
                }
            }
            val languageCodes = settingsManager
                .getSettingsState()
                .initialOcrCodes
                .filter { it.isNotBlank() }
                .map(imageTextReader::getLanguageForCode)
            _selectedLanguages.update {
                languageCodes.ifEmpty { listOf(OCRLanguage.Default) }
            }
        }
    }

    fun getTransformations(): List<CoilTransformation> = filtersOrder.filter {
        it in filtersAdded
    }.map {
        filterProvider.filterToTransformation(it).toCoil()
    }

    fun updateType(
        type: RecognizeTextScreen.Type?
    ) {
        if (type == null) return
        if (this.type is RecognizeTextScreen.Type.Extraction ||
            type is RecognizeTextScreen.Type.Extraction
        ) {
            clearExtraction()
        }
        _type.update { type }
        val uri = (type as? RecognizeTextScreen.Type.Extraction)?.uri ?: return

        loadExtractionImage(uri) { bitmap ->
            val size = uri.imageSize() ?: IntegerSize(bitmap.width, bitmap.height)
            val orientedSize = if ((size.width > size.height) != (bitmap.width > bitmap.height)) {
                IntegerSize(size.height, size.width)
            } else {
                size
            }
            _originalImage.update { OriginalImage(uri, orientedSize) }
            setCropAspectRatio(selectedAspectRatio, cropProperties.aspectRatio)
        }
    }

    private fun clearExtraction() {
        imageLoadingJob = null
        _isImageLoading.value = false
        _originalImage.update { null }
        updateBitmapInternal(null)
        clearRecognition()
    }

    private fun clearRecognition() {
        recognitionJob = null
        _imageTextPreview.update { null }
        _recognitionData.update { null }
        _editedText.update { null }
    }

    fun save(
        oneTimeSaveLocationUri: String?
    ) {
        recognitionJob = componentScope.launch {
            delay(400)
            _isSaving.update { true }
            _done.update { 0 }
            when (type) {
                is RecognizeTextScreen.Type.WriteToFile -> {
                    val txtString = StringBuilder()

                    _left.update { uris.size }

                    uris.forEach { uri ->
                        if (!uri.readText().appendToStringBuilder(
                                builder = txtString,
                                uri = uri,
                                onRequestDownload = { data ->
                                    _downloadDialogData.update { data.map(DownloadData::toUi) }
                                }
                            )
                        ) return@launch
                        _done.update { it + 1 }
                    }

                    parseSaveResults(
                        listOf(
                            fileController.save(
                                saveTarget = TxtSaveTarget(
                                    txtBytes = txtString.toString().toByteArray()
                                ),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            ).onSuccess(::registerSave)
                        )
                    )
                }

                is RecognizeTextScreen.Type.WriteToMetadata -> {
                    val results = mutableListOf<SaveResult>()

                    _left.update { uris.size }

                    uris.forEach { uri ->
                        runSuspendCatching {
                            imageGetter.getImage(uri.toString())
                        }.getOrNull()?.let { data ->
                            val txtString = when (val result = data.image.readText()) {
                                is TextRecognitionResult.Error -> {
                                    results.add(SaveResult.Error.Exception(result.throwable))
                                    return@let
                                }

                                is TextRecognitionResult.NoData -> {
                                    _downloadDialogData.update { result.data.map(DownloadData::toUi) }
                                    return@launch
                                }

                                is TextRecognitionResult.NoModelData -> {
                                    _showModelDownloadDialog.update { true }
                                    return@launch
                                }

                                is TextRecognitionResult.Success -> {
                                    result.data.text.ifEmpty { getString(R.string.picture_has_no_text) }
                                }
                            }

                            results.add(
                                fileController.save(
                                    ImageSaveTarget(
                                        imageInfo = data.imageInfo,
                                        originalUri = uri.toString(),
                                        sequenceNumber = null,
                                        metadata = data.metadata?.apply {
                                            setAttribute(
                                                MetadataTag.UserComment,
                                                txtString.takeIf { it.isNotEmpty() }
                                            )
                                        },
                                        data = ByteArray(0),
                                        readFromUriInsteadOfData = true
                                    ),
                                    keepOriginalMetadata = false,
                                    oneTimeSaveLocationUri = oneTimeSaveLocationUri
                                )
                            )
                        }
                        _done.update { it + 1 }
                    }

                    parseSaveResults(results.onSuccess(::registerSave))
                }

                else -> return@launch
            }
        }.apply {
            invokeOnCompletion {
                _isSaving.update { false }
            }
        }
    }

    fun getFilenameSelectionData(): FilenameSelectionData? = FilenameSelectionData(
        mimeType = MimeType.Txt,
        extension = "txt"
    ).takeIf { type is RecognizeTextScreen.Type.WriteToFile }

    private fun TxtSaveTarget(
        txtBytes: ByteArray
    ): SaveTarget = FileSaveTarget(
        originalUri = "",
        filename = filenameCreator.constructImageFilename(
            ImageSaveTarget(
                imageInfo = ImageInfo(),
                originalUri = "",
                sequenceNumber = null,
                metadata = null,
                data = ByteArray(0),
                extension = "txt"
            ),
            oneTimePrefix = "OCR_images(${uris.size})",
            forceNotAddSizeInFilename = true
        ),
        data = txtBytes,
        mimeType = MimeType.Txt,
        extension = "txt"
    )

    fun removeUri(uri: Uri) {
        when (type) {
            is RecognizeTextScreen.Type.WriteToFile -> {
                updateType(
                    type = RecognizeTextScreen.Type.WriteToFile(uris - uri)
                )
            }

            is RecognizeTextScreen.Type.WriteToMetadata -> {
                updateType(
                    type = RecognizeTextScreen.Type.WriteToMetadata(uris - uri),
                )
            }

            is RecognizeTextScreen.Type.WriteToSearchablePdf -> {
                updateType(
                    type = RecognizeTextScreen.Type.WriteToSearchablePdf(uris - uri),
                )
            }

            else -> Unit
        }
    }

    private fun loadExtractionImage(
        uri: Uri,
        onLoaded: (Bitmap) -> Unit
    ) {
        _isImageLoading.value = true
        imageLoadingJob = componentScope.launch {
            try {
                val bitmap = loadImagePreview(uri) ?: return@launch
                ensureActive()
                onLoaded(bitmap)
                updateBitmapInternal(bitmap)
            } finally {
                if (isActive) _isImageLoading.value = false
            }
        }
    }

    private fun updateBitmapInternal(bitmap: Bitmap?) {
        internalBitmap.update { bitmap }
        _previewBitmap.update { bitmap }
    }

    fun updateImageUriAfterEditing(uri: Uri) {
        if (originalImage == null) return
        loadExtractionImage(uri) {
            clearRecognition()
            _type.update { RecognizeTextScreen.Type.Extraction(uri) }
        }
    }

    private var recognitionJob: Job? by smartJob {
        _textLoadingProgress.update { -1 }
        _isSaving.update { false }
    }

    fun startRecognition() {
        val type = type as? RecognizeTextScreen.Type.Extraction ?: return
        _imageTextPreview.update { null }
        recognitionJob = componentScope.launch {
            delay(400L)
            val source = previewBitmap
            val filters = filtersAdded
            (source ?: type.uri)?.let { image ->
                val bitmap = image.prepareOcrImage()
                val result = readTextFromBitmap(bitmap)
                ensureActive()
                when (result) {
                    is TextRecognitionResult.Error -> {
                        AppToastHost.showFailureToast(result.throwable)
                    }

                    is TextRecognitionResult.NoData -> {
                        _downloadDialogData.update { result.data.map(DownloadData::toUi) }
                    }

                    is TextRecognitionResult.NoModelData -> {
                        _showModelDownloadDialog.update { true }
                    }

                    is TextRecognitionResult.Success -> {
                        _recognitionData.update { result.data }
                        _editedText.update { text }
                        if (source != null && bitmap != null &&
                            result.data.text.isNotBlank() && result.data.hocr.isNotBlank()
                        ) {
                            _imageTextPreview.update {
                                ImageTextPreview(
                                    source = source,
                                    filters = filters,
                                    bitmap = bitmap,
                                    hocr = result.data.hocr
                                )
                            }
                        }
                    }
                }
            }
            _textLoadingProgress.update { -1 }
        }
        _textLoadingProgress.update { 0 }
    }

    fun setRecognitionType(recognitionType: RecognitionType) {
        _recognitionType.update { recognitionType }
        componentScope.launch {
            settingsManager.setInitialOcrMode(recognitionType.ordinal)
        }
        loadLanguages()
        startRecognition()
    }

    fun setRecognitionEngine(recognitionEngine: RecognitionEngine) {
        if (_recognitionEngine.value == recognitionEngine) return

        cancelDownload()
        _recognitionEngine.update { recognitionEngine }
        componentScope.launch {
            settingsManager.setInitialOcrEngine(recognitionEngine.ordinal)
        }
        _recognitionData.update { null }
        _editedText.update { null }
        startRecognition()
    }

    fun setPaddleOCRModel(model: PaddleOCRModel) {
        cancelDownload()
        _paddleOCRModel.update { model }
        componentScope.launch {
            settingsManager.setInitialPaddleOcrModel(model.ordinal)
        }
        _recognitionData.update { null }
        _editedText.update { null }
        startRecognition()
    }

    fun isPaddleOCRModelDownloaded(model: PaddleOCRModel): Boolean =
        imageTextReader.isPaddleOCRModelDownloaded(model)

    fun deletePaddleOCRModel(model: PaddleOCRModel) {
        imageTextReader.deletePaddleOCRModel(model)
        _paddleOCRModelsUpdateKey.update { it + 1 }
        if (model == paddleOCRModel) {
            _recognitionData.update { null }
            _editedText.update { null }
        }
    }

    fun downloadRecognitionData() {
        if (downloadJob?.isActive == true) return

        val languages = downloadDialogData
        val downloadModel = showModelDownloadDialog
        if (!downloadModel && languages.isEmpty()) return

        val engine = recognitionEngine
        val model = paddleOCRModel

        downloadJob = componentScope.launch {
            _downloadProgress.update { DownloadProgress(0f, 0L) }
            val onProgress: (DownloadProgress) -> Unit = { progress ->
                _downloadProgress.update { progress }
            }
            runSuspendCatching {
                if (downloadModel) {
                    imageTextReader.downloadRecognitionModel(engine, model).collect(onProgress)
                    ensureActive()
                    if (engine != RecognitionEngine.LaTeX) {
                        _paddleOCRModelsUpdateKey.update { it + 1 }
                    }
                } else {
                    imageTextReader.downloadTrainingData(
                        type = languages.first().type,
                        languageCode = languages.joinToString("+") { it.languageCode },
                        onProgress = onProgress
                    )
                    ensureActive()
                    loadLanguages {
                        settingsManager.setInitialOCRLanguageCodes(
                            selectedLanguages.filter {
                                it.downloaded.isNotEmpty()
                            }.map { it.code }.ifEmpty {
                                listOf(OCRLanguage.Default.code)
                            }
                        )
                    }
                }
            }.onSuccess {
                AppToastHost.showConfetti()
                startRecognition()
            }.onFailure(AppToastHost::showFailureToast)
            clearDownloadDialog()
        }
    }

    fun onLanguagesSelected(ocrLanguages: List<OCRLanguage>) {
        componentScope.launch {
            settingsManager.setInitialOCRLanguageCodes(
                ocrLanguages.filter {
                    it.downloaded.isNotEmpty() && it.code.isNotBlank()
                }.map { it.code }.ifEmpty {
                    listOf(OCRLanguage.Default.code)
                }
            )
        }
        _selectedLanguages.update {
            ocrLanguages.ifEmpty {
                listOf(OCRLanguage.Default)
            }
        }
        _recognitionData.update { null }
        _editedText.update { null }
        recognitionJob?.cancel()
        _textLoadingProgress.update { -1 }
    }

    fun setSegmentationMode(segmentationMode: SegmentationMode) {
        _segmentationMode.update { segmentationMode }
        startRecognition()
    }

    fun deleteLanguage(
        language: OCRLanguage,
        types: List<RecognitionType>
    ) {
        componentScope.launch {
            imageTextReader.deleteLanguage(language, types)
            onLanguagesSelected(selectedLanguages - language)
            val availableTypes = language.downloaded - types.toSet()
            availableTypes.firstOrNull()?.let(::setRecognitionType) ?: loadLanguages()
            startRecognition()
        }
    }

    fun rotateBitmapLeft() {
        _rotation.update { it - 90f }
        debouncedImageCalculation {
            checkBitmapAndUpdate()
        }
    }

    fun rotateBitmapRight() {
        _rotation.update { it + 90f }
        debouncedImageCalculation {
            checkBitmapAndUpdate()
        }
    }

    fun flipImage() {
        _isFlipped.update { !it }
        debouncedImageCalculation {
            checkBitmapAndUpdate()
        }
    }

    private suspend fun checkBitmapAndUpdate() {
        val bitmap = internalBitmap.value ?: return
        val transformed = imageTransformer.flip(
            image = imageTransformer.rotate(
                image = bitmap,
                degrees = _rotation.value
            ),
            isFlipped = _isFlipped.value
        )
        if (internalBitmap.value === bitmap) {
            _previewBitmap.value = transformed
        }
    }

    fun setCropAspectRatio(
        domainAspectRatio: DomainAspectRatio,
        aspectRatio: AspectRatio
    ) {
        _cropProperties.update { properties ->
            properties.copy(
                aspectRatio = aspectRatio.takeIf {
                    domainAspectRatio != DomainAspectRatio.Original
                } ?: originalImage?.size?.let {
                    AspectRatio(it.width.toFloat() / it.height)
                } ?: aspectRatio,
                fixedAspectRatio = domainAspectRatio != DomainAspectRatio.Free
            )
        }
        _selectedAspectRatio.update { domainAspectRatio }
    }

    fun setCropMask(cropOutlineProperty: CropOutlineProperty) {
        _cropProperties.update { it.copy(cropOutlineProperty = cropOutlineProperty) }
    }

    suspend fun loadImage(uri: Uri): Bitmap? = imageGetter.getImage(data = uri)

    suspend fun loadImagePreview(uri: Uri): Bitmap? {
        val targetSize = uri.imageSize()?.safePreviewSize()
        val preview = if (targetSize != null) {
            imageGetter.getImage(
                data = uri,
                size = targetSize
            )
        } else {
            imageGetter.getImage(
                uri = uri.toString(),
                originalSize = false,
                onFailure = AppToastHost::showFailureToast
            )?.image
        }

        return imageScaler.scaleUntilCanShow(preview)
    }

    private fun IntegerSize.safePreviewSize(): IntegerSize {
        var targetWidth = width
        var targetHeight = height

        while (targetWidth * targetHeight * 4L >= MAX_PREVIEW_SIZE) {
            targetWidth = (targetWidth * 0.85f).roundToInt().coerceAtLeast(1)
            targetHeight = (targetHeight * 0.85f).roundToInt().coerceAtLeast(1)
        }

        return IntegerSize(
            width = targetWidth,
            height = targetHeight
        )
    }

    fun toggleContrastFilter() {
        _filtersAdded.update {
            it.toggle(contrastFilterInstance)
        }
    }

    fun toggleThresholdFilter() {
        _filtersAdded.update {
            it.toggle(thresholdFilterInstance)
        }
    }

    fun toggleSharpnessFilter() {
        _filtersAdded.update {
            it.toggle(sharpenFilterInstance)
        }
    }

    fun setOcrEngineMode(mode: OcrEngineMode) {
        _ocrEngineMode.update { mode }
        startRecognition()
    }

    fun shareEditedText() {
        editedText?.let {
            shareProvider.shareText(
                value = it,
                onComplete = AppToastHost::showConfetti
            )
        }
    }

    fun updateEditedText(text: String) {
        _editedText.update { text }
    }

    fun shareData() {
        recognitionJob = componentScope.launch {
            delay(400)
            _isSaving.update { true }
            _done.update { 0 }
            when (type) {
                is RecognizeTextScreen.Type.WriteToFile -> {
                    val txtString = StringBuilder()

                    _left.update { uris.size }

                    uris.forEach { uri ->
                        uri.readText().also { result ->
                            if (!result.appendToStringBuilder(
                                    builder = txtString,
                                    uri = uri,
                                    onRequestDownload = { data ->
                                        _downloadDialogData.update { data.map(DownloadData::toUi) }
                                    }
                                )
                            ) return@launch
                            _done.update { it + 1 }
                        }
                    }

                    val saveTarget = TxtSaveTarget(
                        txtBytes = txtString.toString().toByteArray()
                    )

                    shareProvider.shareByteArray(
                        byteArray = saveTarget.data,
                        filename = saveTarget.filename ?: "",
                        onComplete = AppToastHost::showConfetti
                    )
                }

                is RecognizeTextScreen.Type.WriteToMetadata -> {
                    val cachedUris = mutableListOf<String>()
                    val errors = mutableListOf<SaveResult.Error>()

                    _left.update { uris.size }

                    uris.forEach { uri ->
                        runSuspendCatching {
                            imageGetter.getImage(uri.toString())
                        }.getOrNull()?.let { data ->
                            data.image.readText().also { result ->
                                val txtString = when (result) {
                                    is TextRecognitionResult.Error -> {
                                        errors.add(SaveResult.Error.Exception(result.throwable))
                                        return@also
                                    }

                                    is TextRecognitionResult.NoData -> {
                                        _downloadDialogData.update { result.data.map(DownloadData::toUi) }
                                        return@launch
                                    }

                                    is TextRecognitionResult.NoModelData -> {
                                        _showModelDownloadDialog.update { true }
                                        return@launch
                                    }

                                    is TextRecognitionResult.Success -> {
                                        result.data.text.ifEmpty { getString(R.string.picture_has_no_text) }
                                    }
                                }

                                val exif = data.metadata?.apply {
                                    setAttribute(
                                        MetadataTag.UserComment,
                                        txtString.takeIf { it.isNotEmpty() }
                                    )
                                }

                                shareProvider.cacheData(
                                    writeData = { w ->
                                        w.writeBytes(
                                            fileController.readBytes(uri.toString())
                                        )
                                    },
                                    filename = filenameCreator.constructImageFilename(
                                        saveTarget = ImageSaveTarget(
                                            imageInfo = data.imageInfo.copy(originalUri = uri.toString()),
                                            originalUri = uri.toString(),
                                            metadata = exif,
                                            sequenceNumber = null,
                                            data = ByteArray(0)
                                        )
                                    )
                                )?.let { uri ->
                                    fileController.writeMetadata(
                                        imageUri = uri,
                                        metadata = exif
                                    )

                                    cachedUris.add(uri)
                                }

                            }
                        }
                        _done.update { it + 1 }
                    }

                    if (errors.isNotEmpty()) parseSaveResults(errors)
                    shareProvider.shareUris(cachedUris)
                }

                is RecognizeTextScreen.Type.WriteToSearchablePdf -> {
                    val pdfUri = createSearchablePdfUri(
                        onRequestDownload = { data ->
                            _downloadDialogData.update { data.map(DownloadData::toUi) }
                        }
                    ) ?: return@launch

                    shareProvider.shareUri(
                        uri = pdfUri,
                        type = MimeType.Pdf,
                        onComplete = AppToastHost::showConfetti
                    )
                }

                else -> return@launch
            }
        }.apply {
            invokeOnCompletion {
                _isSaving.update { false }
            }
        }
    }

    private inline fun TextRecognitionResult.appendToStringBuilder(
        builder: StringBuilder,
        uri: Uri,
        onRequestDownload: (List<DownloadData>) -> Unit
    ): Boolean {
        when (this) {
            is TextRecognitionResult.Error -> {
                builder.apply {
                    append("${done + 1} - ")
                    append("[${filenameCreator.getFilename(uri.toString())}]")
                    append("\n\n")
                    append(throwable.message)
                    append("\n\n")
                }
                return true
            }

            is TextRecognitionResult.NoData -> {
                onRequestDownload(data)
                return false
            }

            is TextRecognitionResult.NoModelData -> {
                _showModelDownloadDialog.update { true }
                return false
            }

            is TextRecognitionResult.Success -> {
                builder.apply {
                    append("${done + 1} - ")
                    append("[${filenameCreator.getFilename(uri.toString())}]")
                    data.accuracy?.let { append(" ").append(getString(R.string.accuracy, it)) }
                    append("\n\n")
                    append(data.text.ifEmpty { getString(R.string.picture_has_no_text) })
                    append("\n\n")
                }
                return true
            }
        }
    }

    fun exportLanguagesTo(uri: Uri) {
        languagesJob = componentScope.launch {
            _isExporting.value = true
            imageTextReader.exportLanguagesToZip()?.let { zipUri ->
                fileController.transferBytes(
                    fromUri = zipUri,
                    toUri = uri.toString()
                ).also(::parseFileSaveResult).onSuccess(::registerSave)
            }
            _isExporting.value = false
        }
    }

    fun generateExportFilename(): String = "image_toolbox_ocr_languages_${timestamp()}.zip"

    fun generateTextFilename(): String = "OCR_${timestamp()}.txt"

    fun generateSearchablePdfFilename(): String = "OCR_searchable_${timestamp()}.pdf"

    fun importLanguagesFrom(
        uri: Uri,
        onFailure: (Throwable) -> Unit
    ) {
        languagesJob = componentScope.launch {
            _isExporting.value = true
            imageTextReader.importLanguagesFromUri(uri.toString())
                .onSuccess {
                    loadLanguages {
                        AppToastHost.showConfetti()
                        AppToastHost.showToast(
                            message = getString(R.string.languages_imported),
                            icon = Icons.Rounded.Language
                        )
                        startRecognition()
                    }
                }
                .onFailure(onFailure)
            _isExporting.value = false
        }
    }

    fun saveContentToTxt(uri: Uri) {
        recognitionData?.text?.takeIf { it.isNotEmpty() }?.let { data ->
            componentScope.launch {
                fileController.writeBytes(
                    uri = uri.toString(),
                    block = {
                        it.writeBytes(data.encodeToByteArray())
                    }
                ).also(::parseFileSaveResult).onSuccess(::registerSave)
            }
        }
    }

    fun saveSearchablePdfTo(uri: Uri) {
        recognitionJob = componentScope.launch {
            _isSaving.update { true }
            val pdfUri = createSearchablePdfUri(
                onRequestDownload = { data ->
                    _downloadDialogData.update { data.map(DownloadData::toUi) }
                }
            ) ?: return@launch
            fileController.transferBytes(
                fromUri = pdfUri,
                toUri = uri.toString()
            ).also(::parseFileSaveResult).onSuccess(::registerSave)
        }.apply {
            invokeOnCompletion {
                _isSaving.update { false }
            }
        }
    }

    fun updateParams(newParams: TessParams) {
        _params.update { newParams }
        startRecognition()
    }

    fun cancelSaving() {
        recognitionJob?.cancel()
        recognitionJob = null
        _isSaving.update { false }
    }

    private suspend fun createSearchablePdfUri(
        onRequestDownload: (List<DownloadData>) -> Unit
    ): String? {
        val pages = mutableListOf<SearchablePdfPage>()
        _left.update { uris.size }
        _done.update { 0 }

        uris.forEachIndexed { index, uri ->
            val data = when (val result = uri.readText()) {
                is TextRecognitionResult.Error -> {
                    AppToastHost.showFailureToast(result.throwable)
                    return null
                }

                is TextRecognitionResult.NoData -> {
                    onRequestDownload(result.data)
                    return null
                }

                is TextRecognitionResult.NoModelData -> {
                    _showModelDownloadDialog.update { true }
                    return null
                }

                is TextRecognitionResult.Success -> result.data
            }
            pages.add(
                SearchablePdfPage(
                    imageUri = uri.toString(),
                    text = data.text,
                    hocr = data.hocr
                )
            )
            _done.update { index + 1 }
        }

        return pdfManager.createSearchablePdf(
            pages = pages
        )
    }

    private suspend fun Any.prepareOcrImage(): Bitmap? = imageGetter.getImage(this)?.let { bitmap ->
        imageTransformer.transform(
            transformations = getTransformations().map(CoilTransformation::asDomain),
            image = bitmap
        )
    }

    private suspend fun Any.readText(): TextRecognitionResult =
        readTextFromBitmap(prepareOcrImage()).also {
            _textLoadingProgress.update { -1 }
        }

    private suspend fun readTextFromBitmap(bitmap: Bitmap?): TextRecognitionResult =
        imageTextReader.getTextFromImage(
            type = recognitionType,
            languageCode = selectedLanguages.joinToString("+") { it.code },
            recognitionEngine = recognitionEngine,
            paddleOCRModel = paddleOCRModel,
            segmentationMode = segmentationMode,
            model = bitmap,
            parameters = params,
            ocrEngineMode = ocrEngineMode,
            onProgress = { progress ->
                _textLoadingProgress.update { progress }
            }
        )

    private companion object {
        const val MAX_PREVIEW_SIZE = 3096L * 3096L * 3L
    }

    internal data class ImageTextPreview(
        val source: Bitmap,
        val filters: List<Filter<*>>,
        val bitmap: Bitmap,
        val hocr: String
    )

    internal data class OriginalImage(
        val uri: Uri,
        val size: IntegerSize
    )

    override fun assistantContext() =
        RecognizeTextScreen(type).assistantContext(
            uris.ifEmpty { listOfNotNull(currentImageUri) },
            "mode" to type?.title?.let(appContext::getString)
        )

    @Composable
    override fun Content() = RecognizeTextContent(this)

}
