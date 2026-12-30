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

package com.t8rin.imagetoolbox.feature.audio_cover_extractor.ui.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.onSuccess
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.audio_cover_extractor.domain.AudioCoverRetriever
import com.t8rin.imagetoolbox.feature.audio_cover_extractor.domain.model.AudioCoverResult
import com.t8rin.imagetoolbox.feature.audio_cover_extractor.ui.AudioCoverExtractorContent
import com.t8rin.imagetoolbox.feature.audio_cover_extractor.ui.AudioCoverExtractorScreen
import com.t8rin.imagetoolbox.feature.audio_cover_extractor.ui.components.AudioWithCover
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class AudioCoverExtractorComponent @AssistedInject constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: AudioCoverExtractorScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val fileController: FileController,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val audioCoverRetriever: AudioCoverRetriever,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    val initialUris get() = screen.uris

    init {
        debounce {
            initialUris?.let(::updateCovers)
        }
    }

    private val _covers: MutableState<List<AudioWithCover>> = mutableStateOf(emptyList())
    val covers by _covers

    private val _done: MutableState<Int> = mutableIntStateOf(0)
    val done by _done

    private val _left: MutableState<Int> = mutableIntStateOf(-1)
    val left by _left

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving: Boolean by _isSaving

    private val _imageFormat: MutableState<ImageFormat> = mutableStateOf(ImageFormat.Png.Lossless)
    val imageFormat by _imageFormat

    private val _quality: MutableState<Quality> = mutableStateOf(Quality.Base())
    val quality by _quality

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    private val loadingJobs = mutableMapOf<Uri, Job>()
    private val loadingPermits = Semaphore(2)

    private fun Bitmap.imageInfo() = ImageInfo(
        width = width,
        height = height,
        quality = quality,
        imageFormat = imageFormat
    )

    fun updateCovers(uris: List<Uri>) {
        loadingJobs.values.toList().forEach(Job::cancel)
        loadingJobs.clear()
        _covers.value = emptyList()
        addCovers(uris)
    }

    fun addCovers(uris: List<Uri>) {
        _covers.update { covers ->
            val existingUris = covers.mapTo(mutableSetOf()) { it.audioUri }
            covers.map { if (it.imageCoverUri == null) it.copy(isLoading = true) else it } +
                    uris.filter(existingUris::add).map { uri ->
                        AudioWithCover(audioUri = uri, imageCoverUri = null, isLoading = true)
                    }
        }

        covers.filter { it.imageCoverUri == null && it.audioUri !in loadingJobs }
            .forEach { cover ->
                val audioUri = cover.audioUri
                loadingJobs[audioUri] = componentScope.launch(uiDispatcher) {
                    try {
                        val result = runSuspendCatching {
                            loadingPermits.withPermit {
                                audioCoverRetriever.loadCover(audioUri.toString())
                            }
                        }.getOrNull() as? AudioCoverResult.Success
                        ensureActive()
                        _covers.update { covers ->
                            covers.map {
                                if (it.audioUri == audioUri) {
                                    it.copy(
                                        imageCoverUri = result?.coverUri?.toUri(),
                                        isLoading = false
                                    )
                                } else it
                            }
                        }
                    } finally {
                        loadingJobs.remove(audioUri, coroutineContext.job)
                    }
                }
            }
    }

    fun performSharing(onComplete: () -> Unit) {
        cacheImages { uris ->
            if (uris.isEmpty()) return@cacheImages
            componentScope.launch {
                shareProvider.shareUris(uris.map(Uri::toString))
                onComplete()
            }
        }
    }

    fun cacheImages(
        onComplete: (List<Uri>) -> Unit
    ) {
        savingJob = trackProgress {
            _isSaving.update { true }

            val targetUris = covers.mapNotNull { it.imageCoverUri?.toString() }

            _done.update { 0 }
            _left.update { targetUris.size }

            val list = targetUris.mapNotNull { uri ->
                imageGetter.getImage(data = uri)?.let { image ->
                    shareProvider.cacheImage(
                        image = image,
                        imageInfo = image.imageInfo()
                    )?.toUri()
                }.also {
                    _done.value += 1
                    updateProgress(
                        done = done,
                        total = left
                    )
                }
            }

            _isSaving.update { false }

            onComplete(list)
        }
    }

    fun removeCover(coverUri: Uri) {
        _covers.update { list ->
            list.filter { cover ->
                val remove = cover.imageCoverUri == coverUri || cover.audioUri == coverUri
                if (remove) loadingJobs.remove(cover.audioUri)?.cancel()
                !remove
            }
        }
    }

    fun save(
        oneTimeSaveLocationUri: String?
    ) {
        savingJob = trackProgress {
            val results = mutableListOf<SaveResult>()
            val coverUris = covers.mapNotNull { it.imageCoverUri?.toString() }
            _done.value = 0
            _left.value = coverUris.size

            coverUris.forEach { coverUri ->
                runSuspendCatching {
                    imageGetter.getImage(data = coverUri)
                }.getOrNull()?.let { bitmap ->
                    results.add(
                        fileController.save(
                            saveTarget = ImageSaveTarget(
                                imageInfo = bitmap.imageInfo(),
                                metadata = null,
                                originalUri = coverUri,
                                sequenceNumber = _done.value + 1,
                                data = imageCompressor.compressAndTransform(
                                    image = bitmap,
                                    imageInfo = bitmap.imageInfo()
                                )
                            ),
                            keepOriginalMetadata = false,
                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                        )
                    )
                } ?: results.add(
                    SaveResult.Error.Exception(Throwable())
                )

                _done.value += 1
                updateProgress(
                    done = done,
                    total = left
                )
            }

            parseSaveResults(results.onSuccess(::registerSave))
            _isSaving.value = false
        }
    }

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _isSaving.value = false
    }

    fun setQuality(quality: Quality) {
        _quality.update { quality }
    }

    fun setImageFormat(imageFormat: ImageFormat) {
        _imageFormat.update { imageFormat }
    }

    fun getFormatForFilenameSelection(): ImageFormat? = imageFormat.takeIf {
        covers.size == 1
    }

    override fun assistantContext() = screen.assistantContext(
        covers.map { it.audioUri },
        "imageFormat" to imageFormat.title,
        "quality" to quality.qualityValue,
        "isSaving" to isSaving
    )

    @Composable
    override fun Content() = AudioCoverExtractorContent(this)
}