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
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

internal typealias VideoToolManager = VideoManager<Bitmap, Composition, File>

abstract class BaseVideoToolComponent<P : VideoParams> internal constructor(
    val screen: Screen,
    initialUris: List<Uri>?,
    private val initialParams: P,
    val multiple: Boolean = true,
    private val withRange: (P.(VideoRange) -> P)? = null,
    componentContext: ComponentContext,
    val onGoBack: () -> Unit,
    val onNavigate: (Screen) -> Unit,
    internal val videoManager: VideoToolManager,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext) {

    val initiallyPicked = !initialUris.isNullOrEmpty()
    private val _uris = mutableStateOf<List<Uri>>(emptyList())
    val uris by _uris

    private val _selectedUri = mutableStateOf<Uri?>(null)
    val selectedUri by _selectedUri
    protected val sources = mutableStateMapOf<Uri, VideoInfo>()
    private val prepared = mutableMapOf<Uri, File>()
    private val previews = mutableStateMapOf<Uri, Uri>()
    private val ranges = mutableStateMapOf<Uri, VideoRange>()

    val info: VideoInfo? get() = selectedUri?.let(sources::get)
    open val isMuted: Boolean get() = false

    val losesTracks: Boolean
        get() = extraDataType == ExtraDataType.Video && params !is VideoParams.Mute &&
                params !is VideoParams.MotionPhoto &&
                sources.values.any { it.audioTracks.size > 1 || it.subtitleTracks > 0 }

    val audioTrackCount: Int
        get() = sources.values.map { it.audioTracks.size }.filter { it > 0 }.minOrNull() ?: 0

    internal fun editingUri(uri: Uri): Uri = prepared[uri]?.toUri() ?: uri

    private fun releaseInput(uri: Uri) {
        prepared.remove(uri)?.let(videoManager::releasePreview)
    }

    fun preview(uri: Uri): Uri? =
        if (params is VideoParams.FromAnimation || sources[uri]?.isImage == true) {
            uri
        } else previews[uri]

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
            info = sources[input],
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
        return bitmap?.let { shareProvider.cacheImage(it, ImageInfo(imageFormat = format)) }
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

    internal val output get() = params.output(imageInfo.imageFormat, info)
    val extraDataType: ExtraDataType? get() = output.type
    open val saveMultiple: Boolean get() = uris.size > 1
    protected open val requests: List<List<Uri>> get() = uris.map(::listOf)

    val canSave by derivedStateOf {
        !isImageLoading && info != null && canProcess
    }

    protected open val canProcess: Boolean get() = true

    init {
        doOnDestroy { prepared.keys.toList().forEach(::releaseInput) }
        if (initiallyPicked) loadUris(initialUris.orEmpty())
    }

    open fun setUris(files: List<Uri>) = loadUris(files)

    protected fun loadExtra(block: suspend () -> Unit) {
        if (info == null || isSaving || isImageLoading && extraJob?.isActive != true) return
        _isImageLoading.value = true
        extraJob = componentScope.launch {
            runSuspendCatching { block() }.onFailure(AppToastHost::showFailureToast)
            _isImageLoading.value = false
        }
    }

    private suspend fun loadSource(uri: Uri, animation: Boolean): VideoInfo {
        if (initialParams is VideoParams.MotionPhoto) {
            val [file, motionPhoto] = videoManager.motionVideo(uri.toString())
            prepared[uri] = file
            return videoManager.inspect(file.toUri().toString(), animation = false)
                .copy(motionPhoto = motionPhoto)
        }
        val source = videoManager.inspect(
            uri = uri.toString(),
            animation = animation,
            includeImages = initialParams is VideoParams.AudioToVideo || initialParams is VideoParams.Merge
        )
        currentCoroutineContext().ensureActive()
        require(source.canPreview || initialParams.allowWithoutPreview)
        if (!source.isHdr || !source.canPreview) return source

        val file = runSuspendCatching {
            videoManager.prepareForEditing(uri.toString(), source, initialParams)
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
        previews.keys.retainAll(unique)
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
            val animation = initialParams is VideoParams.FromAnimation
            pending.forEach { uri ->
                runSuspendCatching {
                    sources[uri] = loadSource(uri, animation)
                }.onFailure {
                    releaseInput(uri)
                    AppToastHost.showFailureToast(
                        when {
                            animation -> R.string.video_invalid_animation
                            initialParams is VideoParams.MotionPhoto -> R.string.video_no_motion
                            else -> R.string.video_unsupported
                        }
                    )
                }
            }
            if (items.size > 1 &&
                (initialParams is VideoParams.Volume || initialParams is VideoParams.ExtractAudio)
            ) {
                val silent = sources.filterValues { it.audioTracks.isEmpty() }.keys
                if (silent.isNotEmpty()) {
                    sources.keys.removeAll(silent)
                    AppToastHost.showFailureToast(R.string.video_no_audio)
                }
            }
            _uris.value = uris.filter(sources::containsKey)
            if (selectedUri !in uris) _selectedUri.value = uris.firstOrNull()
            if (uris.isEmpty()) registerChangesCleared()
            _isImageLoading.value = false
            if (!animation && (uris.size > 1 || initialParams is VideoParams.Sequence)) {
                uris.forEach { uri ->
                    if (preview(uri) != null || sources[uri]?.canPreview != true) return@forEach
                    runSuspendCatching {
                        cacheFrame(uri, 0, 240, ImageFormat.Jpg)?.let {
                            previews[uri] = it.toUri()
                        }
                    }
                }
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

    fun updateRange(value: VideoRange) {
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
        createFilename(uri, paramsFor(uri).output(imageInfo.imageFormat, sources[uri]))

    private suspend fun createFilename(
        uri: Uri?,
        format: VideoOutput
    ): String = withContext(ioDispatcher) {
        val base = uri?.filename()?.substringBeforeLast('.')?.substringAfterLast('/').orEmpty()
        val action = screen.simpleName.substringAfter('_')
        "${base}_${action}_${System.currentTimeMillis()}.${format.extension}"
    }

    fun cancelSaving() {
        savingJob?.cancel()
    }

    fun save(oneTimeSaveLocationUri: String?) =
        process(oneTimeSaveLocationUri = oneTimeSaveLocationUri)

    fun share() = process(
        onSuccess = AppToastHost::showConfetti,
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
                            val format = options.output(imageInfo.imageFormat, source)
                            val original = options is VideoParams.MotionPhoto ||
                                    options is VideoParams.ReplaceAudio ||
                                    options is VideoParams.Trim && options.fast
                            videoManager.export(
                                inputs = inputs.map { if (original) it.toString() else editingUri(it).toString() },
                                info = source,
                                params = options,
                                imageInfo = imageInfo,
                                filename = createFilename(uri, format),
                                onProgress = { value ->
                                    updateProgress((index + value) / inputsToProcess.size)
                                },
                                onOutput = { file ->
                                    if (onReady != null) {
                                        files.add(file)
                                    } else {
                                        val target = if (options is VideoParams.MotionPhoto &&
                                            file.extension != "mp4"
                                        ) source.motionPhoto.photoOutput() else format
                                        val result = fileController.move(
                                            sourceUri = shareProvider.getUriForFile(file.absolutePath),
                                            saveTarget = saveTarget(
                                                file.name,
                                                results.size + 1,
                                                target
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
                                AppToastHost.showFailureToast(videoFailure(inputs.first(), it))
                            }
                            updateProgress((index + 1f) / inputsToProcess.size)
                        }
                    }
                    if (onReady != null) {
                        if (files.isEmpty()) return@runSuspendCatching
                        val outputUris = withContext(ioDispatcher) {
                            files.map { shareProvider.getUriForFile(it.absolutePath).toUri() }
                        }
                        currentCoroutineContext().ensureActive()
                        withContext(NonCancellable) {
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

    private suspend fun videoFailure(uri: Uri, cause: Throwable): IOException =
        withContext(ioDispatcher) {
            val name = uri.filename() ?: uri.toString()
            val reason = cause.localizedMessage ?: getString(R.string.processing_failed)
            IOException("$name\n$reason", cause)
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
            updateOrStart(title = getString(screen.title), progress = current)
        }
        _progress.floatValue = current
    }
}