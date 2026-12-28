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

package com.t8rin.imagetoolbox.feature.recognize.text.data

import android.content.Context
import android.graphics.Bitmap
import androidx.core.net.toUri
import com.googlecode.tesseract.android.TessBaseAPI
import com.t8rin.imagetoolbox.core.data.utils.outputStream
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.remote.DownloadManager
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.StorageItem
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.recognize.text.domain.DownloadData
import com.t8rin.imagetoolbox.feature.recognize.text.domain.ImageTextReader
import com.t8rin.imagetoolbox.feature.recognize.text.domain.OCRLanguage
import com.t8rin.imagetoolbox.feature.recognize.text.domain.OcrEngineMode
import com.t8rin.imagetoolbox.feature.recognize.text.domain.PaddleOCRModel
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionData
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionEngine
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionType
import com.t8rin.imagetoolbox.feature.recognize.text.domain.SegmentationMode
import com.t8rin.imagetoolbox.feature.recognize.text.domain.TessConstants
import com.t8rin.imagetoolbox.feature.recognize.text.domain.TessParams
import com.t8rin.imagetoolbox.feature.recognize.text.domain.TextRecognitionResult
import com.t8rin.neural_tools.ocr.PaddleOCR
import com.t8rin.neural_tools.ocr.Pix2TextOcr
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import javax.inject.Inject

internal class AndroidImageTextReader @Inject constructor(
    private val imageGetter: ImageGetter<Bitmap>,
    @ApplicationContext private val context: Context,
    private val shareProvider: ShareProvider,
    private val downloadManager: DownloadManager,
    resourceManager: ResourceManager,
    dispatchersHolder: DispatchersHolder,
    appScope: AppScope,
) : ImageTextReader,
    DispatchersHolder by dispatchersHolder,
    ResourceManager by resourceManager {

    init {
        appScope.launch {
            RecognitionType.entries.forEach {
                File(getPathFromMode(it), "tessdata").mkdirs()
            }
        }
    }

    override suspend fun getTextFromImage(
        type: RecognitionType,
        languageCode: String,
        recognitionEngine: RecognitionEngine,
        paddleOCRModel: PaddleOCRModel,
        segmentationMode: SegmentationMode,
        ocrEngineMode: OcrEngineMode,
        parameters: TessParams,
        model: Any?,
        onProgress: (Int) -> Unit
    ): TextRecognitionResult = withContext(defaultDispatcher) {
        val empty = TextRecognitionResult.Success(RecognitionData.Empty)

        if (model == null) return@withContext empty

        val image = model as? Bitmap ?: (imageGetter.getImage(model) ?: return@withContext empty)

        if (recognitionEngine == RecognitionEngine.LaTeX) {
            if (!Pix2TextOcr.isDownloaded()) return@withContext TextRecognitionResult.NoModelData
            return@withContext runSuspendCatching {
                TextRecognitionResult.Success(
                    RecognitionData(
                        text = Pix2TextOcr.recognize(image),
                        accuracy = null,
                        hocr = ""
                    )
                )
            }.getOrElse { TextRecognitionResult.Error(it) }
        }

        if (recognitionEngine == RecognitionEngine.PaddleOCRv5 || recognitionEngine == RecognitionEngine.PaddleOCRv6) {
            return@withContext runCatching {
                PaddleOCR.recognize(
                    image = image,
                    model = recognitionEngine.toPaddleModel(paddleOCRModel)
                )?.let { result ->
                    TextRecognitionResult.Success(
                        RecognitionData(
                            text = result.text,
                            accuracy = result.accuracy,
                            hocr = result.hocr
                        )
                    )
                } ?: TextRecognitionResult.NoModelData
            }.getOrElse {
                TextRecognitionResult.Error(it)
            }
        }

        val needToDownload = getNeedToDownloadLanguages(type, languageCode)

        if (needToDownload.isNotEmpty()) {
            return@withContext TextRecognitionResult.NoData(needToDownload)
        }

        return@withContext runCatching {
            val api = TessBaseAPI {
                if (isActive) onProgress(it.percent)
                else return@TessBaseAPI
            }.apply {
                val success = init(
                    getPathFromMode(type),
                    languageCode,
                    ocrEngineMode.ordinal
                )
                if (!success) {
                    return@withContext TextRecognitionResult.NoData(
                        getNeedToDownloadLanguages(
                            type = type,
                            languageCode = languageCode
                        )
                    ).also {
                        it.data.forEach { data ->
                            getModelFile(
                                type = type,
                                languageCode = data.languageCode
                            ).delete()
                        }
                    }
                }
                pageSegMode = segmentationMode.ordinal

                parameters.tessParamList.forEach { param ->
                    setVariable(param.key, param.stringValue)
                }
                parameters.tessCustomParams.split("--").forEach { param ->
                    val parts = param.trim().split(' ', limit = 2)
                    if (parts.size == 2) setVariable(parts[0], parts[1].trimStart())
                }

                setImage(image.copy(Bitmap.Config.ARGB_8888, false))
            }

            val hocr = api.getHOCRText(0)

            val text = api.utF8Text

            val accuracy = api.meanConfidence()

            TextRecognitionResult.Success(
                RecognitionData(
                    text = text,
                    accuracy = if (text.isEmpty()) 0 else accuracy,
                    hocr = hocr
                )
            )
        }.let {
            if (it.isSuccess) {
                it.getOrNull()!!
            } else {
                languageCode.split("+").forEach { code ->
                    getModelFile(
                        type = type,
                        languageCode = code
                    ).delete()
                }

                TextRecognitionResult.Error(it.exceptionOrNull()!!)
            }
        }
    }

    override fun isPaddleOCRModelDownloaded(
        model: PaddleOCRModel
    ): Boolean = PaddleOCR.isModelDownloaded(model.toNeural())

    override fun downloadRecognitionModel(
        engine: RecognitionEngine,
        paddleModel: PaddleOCRModel
    ) = when (engine) {
        RecognitionEngine.LaTeX -> Pix2TextOcr.startDownload()
        RecognitionEngine.PaddleOCRv5, RecognitionEngine.PaddleOCRv6 ->
            PaddleOCR.startDownload(engine.toPaddleModel(paddleModel))

        RecognitionEngine.Tesseract -> error("Tesseract uses language training data")
    }.map {
        DownloadProgress(
            currentPercent = it.currentPercent,
            currentTotalSize = it.currentTotalSize
        )
    }

    override fun deletePaddleOCRModel(
        model: PaddleOCRModel
    ) = PaddleOCR.deleteModel(model.toNeural())

    private fun getNeedToDownloadLanguages(
        type: RecognitionType,
        languageCode: String
    ): List<DownloadData> {
        val needToDownload = mutableListOf<DownloadData>()
        languageCode.split("+").filter { it.isNotBlank() }.forEach { code ->
            if (!isLanguageDataExists(type, code)) {
                needToDownload.add(
                    DownloadData(
                        type = type,
                        languageCode = code,
                        name = getDisplayName(code, false),
                        localizedName = getDisplayName(code, true)
                    )
                )
            }
        }
        return needToDownload
    }

    override fun isLanguageDataExists(
        type: RecognitionType,
        languageCode: String
    ): Boolean = getModelFile(
        type = type,
        languageCode = languageCode
    ).exists()

    override suspend fun getStorageItems(): List<StorageItem> = buildList {
        RecognitionType.entries.forEach { type ->
            val variant = getString(
                when (type) {
                    RecognitionType.Fast -> R.string.fast
                    RecognitionType.Standard -> R.string.standard
                    RecognitionType.Best -> R.string.best
                }
            )
            File(getPathFromMode(type), "tessdata").listFiles().orEmpty().forEach { file ->
                if (file.isFile && file.extension == "traineddata") {
                    add(
                        StorageItem(
                            group = StorageItem.Group.Recognition,
                            title = getDisplayName(
                                lang = file.nameWithoutExtension,
                                useDefaultLocale = true
                            ),
                            subtitle = "${getString(R.string.tesseract)} · $variant",
                            size = file.length()
                        ) { file.delete() }
                    )
                }
            }
        }

        PaddleOCRModel.entries.forEach { model ->
            val size = PaddleOCR.installedSize(model.toNeural())
            if (size > 0) {
                add(
                    StorageItem(
                        group = StorageItem.Group.Recognition,
                        title = model.englishName,
                        subtitle = getString(R.string.paddle_ocr),
                        size = size
                    ) { deletePaddleOCRModel(model) }
                )
            }
        }
        add(
            StorageItem(
                group = StorageItem.Group.Recognition,
                title = "Pix2Text",
                subtitle = getString(R.string.latex),
                size = Pix2TextOcr.installedSize,
                delete = Pix2TextOcr::deleteModel
            )
        )
    }

    override suspend fun getLanguages(
        type: RecognitionType
    ): List<OCRLanguage> = withContext(ioDispatcher) {
        val codes = context.resources.getStringArray(R.array.key_ocr_engine_language_value)

        return@withContext codes.mapNotNull { code ->
            val name = getDisplayName(code, false)
            val localizedName = getDisplayName(code, true)
            if (name.isBlank() || localizedName.isBlank()) return@mapNotNull null

            OCRLanguage(
                name = name,
                code = code,
                downloaded = RecognitionType.entries.filter {
                    isLanguageDataExists(
                        type = it,
                        languageCode = code
                    )
                },
                localizedName = localizedName
            )
        }.toList()
    }

    override fun getLanguageForCode(
        code: String
    ): OCRLanguage = OCRLanguage(
        name = getDisplayName(code, false),
        code = code,
        downloaded = RecognitionType.entries.filter {
            isLanguageDataExists(it, code)
        },
        localizedName = getDisplayName(code, true)
    )

    override suspend fun deleteLanguage(
        language: OCRLanguage,
        types: List<RecognitionType>
    ) = withContext(ioDispatcher) {
        types.forEach { type ->
            getModelFile(
                type = type,
                languageCode = language.code
            ).delete()
        }
    }

    override suspend fun downloadTrainingData(
        type: RecognitionType,
        languageCode: String,
        onProgress: (DownloadProgress) -> Unit
    ) {
        val needToDownloadLanguages = getNeedToDownloadLanguages(type, languageCode)

        if (needToDownloadLanguages.isNotEmpty()) {
            downloadTrainingDataImpl(
                type = type,
                needToDownloadLanguages = needToDownloadLanguages,
                onProgress = onProgress
            )
        }
    }

    private suspend fun downloadTrainingDataImpl(
        type: RecognitionType,
        needToDownloadLanguages: List<DownloadData>,
        onProgress: (DownloadProgress) -> Unit
    ) = needToDownloadLanguages.map {
        downloadTrainingDataForCode(
            type = type,
            lang = it.languageCode,
            onProgress = onProgress
        )
    }

    private suspend fun downloadTrainingDataForCode(
        type: RecognitionType,
        lang: String,
        onProgress: (DownloadProgress) -> Unit
    ) {
        channelFlow {
            downloadManager.download(
                url = when (type) {
                    RecognitionType.Best -> TessConstants.TESSERACT_DATA_DOWNLOAD_URL_BEST
                    RecognitionType.Standard -> TessConstants.TESSERACT_DATA_DOWNLOAD_URL_STANDARD
                    RecognitionType.Fast -> TessConstants.TESSERACT_DATA_DOWNLOAD_URL_FAST
                }.format(lang),
                destinationPath = getModelFile(
                    type = type,
                    languageCode = lang
                ).absolutePath,
                onProgress = ::trySend,
                onFinish = { close(it) }
            )
        }.collect { progress ->
            onProgress(progress)
        }
    }

    private fun getPathFromMode(
        type: RecognitionType
    ): String = File(
        File(context.filesDir, "tesseract").apply(File::mkdirs),
        type.displayName
    ).absolutePath

    private fun getModelFile(
        type: RecognitionType,
        languageCode: String
    ) = File(
        "${getPathFromMode(type)}/tessdata",
        TessConstants.LANGUAGE_CODE.format(languageCode)
    )

    private fun getDisplayName(
        lang: String?,
        useDefaultLocale: Boolean
    ): String {
        if (lang.isNullOrEmpty()) {
            return ""
        }

        val locale = Locale.forLanguageTag(
            if (lang.contains("chi_sim")) "zh-CN"
            else if (lang.contains("chi_tra")) "zh-TW"
            else lang.removeSuffix("_vert")
        )
        val name = locale.getDisplayName(
            if (useDefaultLocale) Locale.getDefault()
            else locale
        ).replaceFirstChar { it.uppercase(locale) }

        return if (useDefaultLocale && lang.endsWith("_vert")) {
            "$name · ${getString(R.string.vertical)}"
        } else name
    }

    override suspend fun exportLanguagesToZip(): String? = withContext(ioDispatcher) {
        shareProvider.cacheData(
            filename = "exported_languages.zip",
            writeData = { writeable ->
                writeable.outputStream().createZip { zip ->
                    RecognitionType.entries.forEach { type ->
                        File(getPathFromMode(type), "tessdata").listFiles()?.forEach { file ->
                            zip.putEntry(
                                name = "${type.displayName}/tessdata/${file.name}",
                                input = FileInputStream(file)
                            )
                        }
                    }
                }
            }
        )
    }

    override suspend fun importLanguagesFromUri(
        zipUri: String
    ): Result<Any> = withContext(ioDispatcher) {
        val zipInput = context.contentResolver.openInputStream(
            zipUri.toUri()
        ) ?: return@withContext Result.failure(NullPointerException())

        runCatching {
            zipInput.use { inputStream ->
                ZipInputStream(inputStream).use { zipIn ->
                    var entry: ZipEntry?
                    while (zipIn.nextEntry.also { entry = it } != null) {
                        entry?.let { zipEntry ->
                            val outFile = File(
                                File(context.filesDir, "tesseract").apply(File::mkdirs),
                                zipEntry.name
                            )
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                zipIn.copyTo(fos)
                            }
                            zipIn.closeEntry()
                        }
                    }
                }
            }
        }
    }
}

private fun PaddleOCRModel.toNeural(): PaddleOCR.Model = when (this) {
    PaddleOCRModel.CJK -> PaddleOCR.Model.CJK
    PaddleOCRModel.Korean -> PaddleOCR.Model.Korean
    PaddleOCRModel.Latin -> PaddleOCR.Model.Latin
    PaddleOCRModel.EastSlavic -> PaddleOCR.Model.EastSlavic
    PaddleOCRModel.Thai -> PaddleOCR.Model.Thai
    PaddleOCRModel.Greek -> PaddleOCR.Model.Greek
    PaddleOCRModel.English -> PaddleOCR.Model.English
    PaddleOCRModel.Cyrillic -> PaddleOCR.Model.Cyrillic
    PaddleOCRModel.Arabic -> PaddleOCR.Model.Arabic
    PaddleOCRModel.Devanagari -> PaddleOCR.Model.Devanagari
    PaddleOCRModel.Tamil -> PaddleOCR.Model.Tamil
    PaddleOCRModel.Telugu -> PaddleOCR.Model.Telugu
    PaddleOCRModel.UniversalV6 -> PaddleOCR.Model.UniversalV6
}

private fun RecognitionEngine.toPaddleModel(paddleOCRModel: PaddleOCRModel): PaddleOCR.Model =
    when (this) {
        RecognitionEngine.PaddleOCRv6 -> PaddleOCR.Model.UniversalV6
        else -> paddleOCRModel.toNeural()
    }
