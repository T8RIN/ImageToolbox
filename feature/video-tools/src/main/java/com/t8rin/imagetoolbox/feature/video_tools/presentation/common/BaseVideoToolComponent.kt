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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.media3.transformer.Composition
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.model.FileSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveTarget
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoManager
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoOutput
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.output
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.photoOutput
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.range
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.visualizerInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

internal typealias VideoToolManager = VideoManager<Bitmap, Composition, File>

abstract class BaseVideoToolComponent<P : VideoParams> internal constructor(
    override val screen: Screen,
    initialUris: List<Uri>?,
    private val initialParams: P,
    val multiple: Boolean = true,
    private val withRange: (P.(VideoRange) -> P)? = null,
    private val withFrame: (P.(Long) -> P)? = null,
    componentContext: ComponentContext,
    val onGoBack: () -> Unit,
    val onNavigate: (Screen) -> Unit,
    internal val videoManager: VideoToolManager,
    protected val shareProvider: ImageShareProvider<Bitmap>,
    protected val fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    open val initiallyPicked = !initialUris.isNullOrEmpty()
    private val _uris = mutableStateOf<List<Uri>>(emptyList())
    val uris by _uris

    private val _selectedUri = mutableStateOf<Uri?>(null)
    val selectedUri by _selectedUri
    protected val sources = mutableStateMapOf<Uri, VideoInfo>()
    private val prepared = mutableStateMapOf<Uri, File>()
    private val previews = mutableStateMapOf<Uri, File>()
    protected val ranges = mutableStateMapOf<Uri, VideoRange>()

    val info: VideoInfo? get() = selectedUri?.let(sources::get)
    open val isMuted: Boolean get() = false

    val losesTracks: Boolean
        get() = extraDataType == ExtraDataType.Video && !params.keepsTracks &&
                sources.values.any { it.audioTracks.size > 1 || it.subtitleTracks > 0 }

    val audioTrackCount by derivedStateOf {
        sources.values.asSequence().map { it.audioTracks.size }.filter { it > 0 }.minOrNull() ?: 0
    }

    internal fun editingUri(uri: Uri): Uri = prepared[uri]?.toUri() ?: uri

    private fun releaseInput(uri: Uri) {
        prepared.remove(uri)?.let(videoManager::releasePreview)
    }

    fun preview(uri: Uri): Uri? =
        if (params.input == VideoParams.Input.Animation || sources[uri]?.isImage == true) {
            editingUri(uri)
        } else previews[uri]?.toUri()

    fun duration(uri: Uri): Long = sources[uri]?.durationMs ?: 0

    internal suspend fun frames(
        uri: Uri,
        positions: List<Long>,
        width: Int,
        timestamps: List<Long>? = null,
        onFrame: (Int, Bitmap) -> Unit
    ) {
        val input = editingUri(uri)
        videoManager.frames(
            uri = input.toString(),
            info = sources[uri]?.takeIf { input == uri || it.isImage },
            positions = positions,
            width = width,
            timestamps = timestamps,
            onFrame = onFrame
        )
    }

    protected suspend fun cacheFrame(
        uri: Uri,
        positionMs: Long,
        size: Int,
        format: ImageFormat
    ): String? {
        var bitmap: Bitmap? = null
        frames(
            uri = uri,
            positions = listOf(positionMs),
            width = size,
            onFrame = { _, frame -> bitmap = frame }
        )
        val file = videoManager.cacheFrame(
            image = bitmap ?: return null,
            format = format
        )
        if (uri !in sources) {
            videoManager.releasePreview(file)
            return null
        }
        previews.put(uri, file)?.let(videoManager::releasePreview)
        return file.toUri().toString()
    }

    private fun releaseFrame(uri: Uri) {
        previews.remove(uri)?.let(videoManager::releasePreview)
    }

    private val _params = mutableStateOf(initialParams)
    val params by derivedStateOf { paramsFor(selectedUri) }

    private val _imageInfo = mutableStateOf(ImageInfo(imageFormat = ImageFormat.Jpg))
    val imageInfo by _imageInfo

    private val _progress = mutableFloatStateOf(0f)
    val progress by _progress

    private val _isSaving = mutableStateOf(false)
    val isSaving by _isSaving

    private var savingJob: Job? by smartJob()
    private var loadingJob: Job? by smartJob()
    private var extraJob: Job? by smartJob()

    internal val output
        get() = params.output(
            imageFormat = imageInfo.imageFormat,
            info = info
        )
    val extraDataType: ExtraDataType? get() = output.type
    open val saveMultiple: Boolean get() = uris.size > 1
    protected open val requests: List<List<Uri>> get() = uris.map(::listOf)

    val canSave by derivedStateOf {
        !isImageLoading && info != null && canProcess
    }

    protected open val canProcess: Boolean get() = true

    init {
        doOnDestroy {
            val files = prepared.values + previews.values
            if (files.isNotEmpty()) {
                val saving = savingJob
                if (saving == null) videoManager.releaseFiles(files)
                else saving.invokeOnCompletion { videoManager.releaseFiles(files) }
            }
        }
        if (!initialUris.isNullOrEmpty()) loadUris(initialUris)
    }

    open fun setUris(files: List<Uri>) = loadUris(files)

    protected fun setPreparedSource(uri: Uri, file: File, info: VideoInfo) {
        releaseInput(uri)
        prepared[uri] = file
        sources[uri] = info
        _uris.value = listOf(uri)
        _selectedUri.value = uri
        registerChanges()
    }

    protected fun loadExtra(
        requireSource: Boolean = true,
        block: suspend () -> Unit
    ) {
        if (requireSource && info == null) return
        if (isSaving || isImageLoading && extraJob?.isActive != true) return
        _isImageLoading.value = true
        extraJob = componentScope.launch {
            runSuspendCatching { block() }.onFailure(AppToastHost::showFailureToast)
            _isImageLoading.value = false
        }
    }

    private suspend fun loadSource(uri: Uri, animation: Boolean): VideoInfo? {
        if (initialParams.input == VideoParams.Input.Audio) {
            return visualizerInfo(videoManager.audioDuration(uri.toString()))
        }
        if (initialParams is VideoParams.MotionPhoto) {
            val [file, motionPhoto] = videoManager.motionVideo(uri.toString())
            prepared[uri] = file
            return videoManager.inspect(
                uri = file.toUri().toString(),
                animation = false
            )
                .copy(motionPhoto = motionPhoto)
        }
        if (initialParams.input == VideoParams.Input.VideoOrImage) {
            videoManager.prepareAnimation(uri.toString())?.let { [file, info] ->
                prepared[uri] = file
                return info
            }
        }
        val source = videoManager.inspect(
            uri = uri.toString(),
            animation = animation,
            includeImages = initialParams.input.acceptsImages
        )
        currentCoroutineContext().ensureActive()
        if (initialParams.requiresAudio(batch = uris.size > 1) && source.audioTracks.isEmpty()) {
            return null
        }
        require(source.canPreview || initialParams.allowWithoutPreview)
        if (!source.isHdr || !source.canPreview) return source

        val file = runSuspendCatching {
            videoManager.prepareForEditing(
                uri = uri.toString(),
                info = source,
                params = initialParams
            )
        }.getOrElse {
            if (!initialParams.allowWithoutPreview) throw it
            return source.copy(canPreview = false)
        }
        if (file != null) prepared[uri] = file
        return source
    }

    private fun loadUris(files: List<Uri>) {
        if (savingJob?.isCompleted == false) return
        val unique = files.toSet()
        val items = unique.toList()
        if (items == uris) return
        if (unique == uris.toSet()) {
            _uris.value = items
            registerChanges()
            return
        }
        extraJob = null
        loadingJob = null
        val pending = unique - sources.keys
        _isImageLoading.value = pending.isNotEmpty()
        val previous = selectedUri
        (prepared.keys - unique).forEach(::releaseInput)
        sources.keys.retainAll(unique)
        (previews.keys - unique).forEach(::releaseFrame)
        ranges.keys.retainAll(unique)
        _uris.value = items
        _selectedUri.value = previous?.takeIf { it in items } ?: items.firstOrNull()
        if (sources.isEmpty()) _params.value = initialParams
        if (items.isEmpty()) {
            registerChangesCleared()
            return
        }
        registerChanges()
        loadingJob = componentScope.launch {
            val animation = initialParams.input == VideoParams.Input.Animation
            var skippedSilent = false
            pending.forEach { uri ->
                runSuspendCatching {
                    val source = loadSource(
                        uri = uri,
                        animation = animation
                    )
                    if (source == null) skippedSilent = true
                    else sources[uri] = source
                }.onFailure {
                    releaseInput(uri)
                    AppToastHost.showFailureToast(
                        when {
                            animation -> R.string.video_invalid_animation
                            initialParams is VideoParams.MotionPhoto -> R.string.video_no_motion
                            initialParams.input == VideoParams.Input.Audio -> R.string.video_no_audio
                            else -> R.string.video_unsupported
                        }
                    )
                }
            }
            _uris.value = uris.filter(sources::containsKey)
            if (selectedUri !in uris) _selectedUri.value = uris.firstOrNull()
            if (uris.isEmpty()) {
                registerChangesCleared()
                if (skippedSilent) AppToastHost.showFailureToast(R.string.video_no_audio)
            }
            _isImageLoading.value = false
            if (initialParams is VideoParams.Sequence) loadPreviews()
        }
    }

    internal suspend fun loadPreviews() {
        uris.forEach { uri ->
            if (preview(uri) != null || sources[uri]?.canPreview != true) return@forEach
            runSuspendCatching {
                cacheFrame(
                    uri = uri,
                    positionMs = 0,
                    size = 240,
                    format = ImageFormat.Jpg
                )
            }
        }
    }

    fun selectUri(uri: Uri) {
        if (uri in uris) _selectedUri.value = uri
    }

    fun removeUri(uri: Uri) = setUris(uris - uri)

    protected open fun paramsFor(uri: Uri?): P {
        val value = _params.value
        val range = ranges[uri] ?: value.range ?: return value
        val source = sources[uri] ?: return value
        return withRange?.invoke(value, range.resolve(source)) ?: value
    }

    internal fun selectFrame(positionMs: Long) {
        updateParams(withFrame?.invoke(params, positionMs) ?: return)
    }

    open fun updateRange(value: VideoRange) {
        if (multiple) {
            ranges[selectedUri ?: return] = value
        } else {
            _params.value = withRange?.invoke(_params.value, value) ?: return
        }
        registerChanges()
    }

    open fun updateParams(value: P) {
        val range = _params.value.range
        _params.value = if (range != null && withRange != null) value.withRange(range) else value
        registerChanges()
    }

    fun updateImageInfo(value: ImageInfo) {
        _imageInfo.value = value
        registerChanges()
    }

    suspend fun createFilename(uri: Uri? = selectedUri): String =
        createFilename(
            uri = uri,
            format = paramsFor(uri).output(
                imageFormat = imageInfo.imageFormat,
                info = sources[uri]
            )
        )

    private suspend fun createFilename(
        uri: Uri?,
        format: VideoOutput
    ): String {
        val base = uri?.filename()?.substringBeforeLast('.')?.substringAfterLast('/').orEmpty()
        if (params is VideoParams.MotionPhotoCreator) {
            return "${base}_${System.currentTimeMillis()}.MP.${format.extension}"
        }
        val action = screen.simpleName.substringAfter('_')
        return "${base}_${action}_${System.currentTimeMillis()}.${format.extension}"
    }

    fun cancelSaving() {
        savingJob?.cancel()
    }

    fun save(oneTimeSaveLocationUri: String?) =
        process(oneTimeSaveLocationUri = oneTimeSaveLocationUri)

    fun share() = process(
        onSuccess = AppToastHost::showConfetti,
        deliveryContext = defaultDispatcher,
        onReady = { files ->
            if (files.size == 1) {
                shareProvider.shareUri(
                    uri = files.first().toString(),
                    type = output.mime,
                    onComplete = {}
                )
            } else {
                shareProvider.shareUris(files.map(Uri::toString))
            }
        }
    )

    fun prepareForSharing(onReady: (List<Uri>) -> Unit) = process(onReady = { onReady(it) })

    private fun process(
        oneTimeSaveLocationUri: String? = null,
        onSuccess: () -> Unit = {},
        deliveryContext: CoroutineContext = EmptyCoroutineContext,
        onReady: (suspend (List<Uri>) -> Unit)? = null
    ) {
        if (savingJob?.isCompleted == false || !canSave) return
        _progress.floatValue = 0f
        val inputsToProcess = requests
        savingJob = trackProgress {
            _isSaving.value = true
            val files = mutableListOf<File>()
            try {
                runSuspendCatching {
                    val results = mutableListOf<SaveResult>()
                    inputsToProcess.forEachIndexed { index, inputs ->
                        val firstOutput = files.size
                        runSuspendCatching {
                            val uri = inputs.first()
                            val options = paramsFor(uri)
                            val source = sources.getValue(uri)
                            val format = options.output(
                                imageFormat = imageInfo.imageFormat,
                                info = source
                            )
                            videoManager.export(
                                inputs = inputs.map {
                                    if (options.exportOriginal) it.toString() else editingUri(it).toString()
                                },
                                info = source,
                                params = options,
                                imageInfo = imageInfo,
                                filename = createFilename(
                                    uri = uri,
                                    format = format
                                ),
                                onProgress = { value ->
                                    updateProgress((index + value) / inputsToProcess.size)
                                },
                                onOutput = { file ->
                                    if (onReady != null) {
                                        files.add(file)
                                    } else {
                                        val target =
                                            if (options is VideoParams.MotionPhoto && file.extension != "mp4") {
                                                source.motionPhoto.photoOutput()
                                            } else format
                                        val result = fileController.move(
                                            sourceUri = shareProvider.getUriForFile(file.absolutePath),
                                            saveTarget = saveTarget(
                                                filename = file.name,
                                                index = results.size + 1,
                                                format = target
                                            ),
                                            keepOriginalMetadata = false,
                                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                                        )
                                        if (result !is SaveResult.Success) file.delete()
                                        results.add(result)
                                    }
                                }
                            )
                        }.onFailure {
                            if (inputsToProcess.size == 1 && results.isEmpty()) throw it
                            results.add(SaveResult.Error.Exception(it))
                            if (onReady != null) {
                                files.subList(firstOutput, files.size).clear()
                                AppToastHost.showFailureToast(
                                    videoFailure(
                                        uri = inputs.first(),
                                        cause = it
                                    )
                                )
                            }
                            updateProgress((index + 1f) / inputsToProcess.size)
                        }
                    }
                    if (onReady != null) {
                        if (files.isEmpty()) return@runSuspendCatching
                        val outputUris = withContext(ioDispatcher) {
                            files.map { shareProvider.getUriForFile(it.absolutePath).toUri() }
                        }
                        withContext(deliveryContext) {
                            onReady(outputUris)
                            files.clear()
                        }
                    } else {
                        parseSaveResults(results, R.string.failed_to_save_files)
                    }
                    if (results.all { it is SaveResult.Success }) {
                        registerSave()
                        onSuccess()
                    }
                }.onFailure(AppToastHost::showFailureToast)
            } finally {
                if (files.isNotEmpty()) videoManager.releaseFiles(files)
                _isSaving.value = false
            }
        }
    }

    private fun videoFailure(uri: Uri, cause: Throwable): IOException {
        val name = uri.filename() ?: uri.toString()
        val reason = cause.localizedMessage ?: getString(R.string.processing_failed)
        return IOException("$name\n$reason", cause)
    }

    private fun saveTarget(
        filename: String,
        index: Int,
        format: VideoOutput
    ): SaveTarget = when (params) {
        is VideoParams.Images, is VideoParams.ContactSheet -> ImageSaveTarget(
            imageInfo = imageInfo,
            originalUri = "",
            sequenceNumber = index.takeIf { saveMultiple },
            data = byteArrayOf()
        )

        else -> FileSaveTarget(
            originalUri = "",
            filename = filename,
            data = byteArrayOf(),
            mimeType = format.mime,
            extension = format.extension
        )
    }

    private fun KeepAliveService.updateProgress(value: Float) {
        val current = value.coerceIn(0f, 1f)
        if ((progress * 100).toInt() != (current * 100).toInt()) {
            updateOrStart(
                title = getString(screen.title),
                progress = current
            )
        }
        _progress.floatValue = current
    }
}