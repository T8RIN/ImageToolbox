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

package com.t8rin.crop.advanced.compose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.scale
import androidx.core.net.toUri
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.maxBitmapSize
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import com.t8rin.crop.advanced.callback.BitmapCropCallback
import com.t8rin.crop.advanced.model.ExifInfo
import com.t8rin.crop.advanced.task.BitmapCropTask
import com.t8rin.crop.advanced.task.ColorPreservingCrop
import com.t8rin.crop.advanced.util.BitmapLoadUtils
import com.t8rin.crop.advanced.util.ImageHeaderParser
import com.t8rin.crop.advanced.view.AdvancedCropView
import com.t8rin.crop.advanced.view.OverlayView
import com.t8rin.exif.ExifInterface
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import coil3.size.Size as CoilSize

internal class CropController {
    private val mutex = Mutex()
    private val cacheDirectoryName = UUID.randomUUID().toString()
    private var generation = 0L
    private var currentKey: Any? = null

    private val _session = mutableStateOf<CropSession?>(null)
    val session by _session

    suspend fun loadImage(
        imageModel: Any,
        context: Context,
        onLoadingStateChange: (Boolean) -> Unit
    ) {
        val requestId = mutex.withLock {
            if (currentKey == imageModel && session != null) {
                null
            } else {
                currentKey = imageModel
                session?.cancel()
                _session.value = null
                ++generation
            }
        } ?: return

        onLoadingStateChange(true)
        val previewBitmap = try {
            imageModel.decodePreview(
                context = context,
                maxPreviewSize = BitmapLoadUtils.calculateMaxBitmapSize(context).coerceAtLeast(1)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        if (previewBitmap == null) {
            if (isCurrent(requestId, imageModel)) {
                onLoadingStateChange(false)
            }
            return
        }

        val appContext = context.applicationContext
        val cropDir = withContext(Dispatchers.IO) {
            File(appContext.cacheDir, "crop/$cacheDirectoryName/$requestId")
                .apply(File::mkdirs)
        }
        val sourceFile = File(cropDir, "source_${UUID.randomUUID()}.img")
        val newSession = CropSession(
            id = requestId,
            key = imageModel,
            previewBitmap = previewBitmap,
            source = DeferredCropSource(
                imageModel = imageModel,
                previewBitmap = previewBitmap,
                context = appContext,
                cropDir = cropDir,
                targetFile = sourceFile
            ),
            outputUri = appContext.newCropOutputFile().toUri()
        )

        val accepted = mutex.withLock {
            if (generation == requestId && currentKey == imageModel) {
                _session.value = newSession
                true
            } else false
        }
        if (accepted) {
            newSession.source.start()
        } else {
            newSession.source.cancel()
        }
    }

    suspend fun clear() = mutex.withLock {
        invalidate()
    }

    fun invalidate() {
        generation++
        currentKey = null
        session?.cancel()
        _session.value = null
    }

    fun isCurrent(target: CropSession): Boolean = session?.id == target.id

    private suspend fun isCurrent(requestId: Long, imageModel: Any): Boolean = mutex.withLock {
        generation == requestId && currentKey == imageModel
    }

}

internal data class CropSession(
    val id: Long,
    val key: Any,
    val previewBitmap: Bitmap,
    val source: DeferredCropSource,
    val outputUri: Uri
) {
    @Volatile
    var cropTask: BitmapCropTask? = null

    fun cancel() {
        cropTask?.cancel()
        cropTask = null
        source.cancel()
    }

    fun sourceAspectRatio(isSideways: Boolean): Float {
        val width = previewBitmap.width.toFloat()
        val height = previewBitmap.height.toFloat()
        return if (isSideways) height / width else width / height
    }
}

internal data class PreparedCropSource(
    val uri: Uri,
    val exifInfo: ExifInfo
)

internal class DeferredCropSource(
    private val imageModel: Any,
    private val previewBitmap: Bitmap,
    private val context: Context,
    private val cropDir: File,
    private val targetFile: File
) {
    private val retryMutex = Mutex()
    private val cleanupLock = Any()
    private var activePreparations = 0
    private var cleanupRequested = false
    private var cleanedUp = false
    private var preparedSource: PreparedCropSource? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val preparation = scope.async(
        start = CoroutineStart.LAZY
    ) {
        prepareSource()?.also { preparedSource = it }
    }

    fun start() {
        preparation.start()
    }

    fun cancel() {
        preparation.cancel()
        requestCleanup()
    }

    suspend fun await(): PreparedCropSource? {
        preparation.await()?.let { return it }
        return retryMutex.withLock {
            preparedSource ?: prepareSource()?.also { preparedSource = it }
        }
    }

    private suspend fun prepareSource(): PreparedCropSource? {
        if (!beginPreparation()) return null
        return try {
            imageModel.prepareCropSource(
                context = context,
                cropDir = cropDir,
                targetFile = targetFile,
                previewBitmap = previewBitmap
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            finishPreparation()
        }
    }

    private fun beginPreparation(): Boolean = synchronized(cleanupLock) {
        if (cleanupRequested) return@synchronized false
        activePreparations++
        true
    }

    private fun finishPreparation() {
        val cleanNow = synchronized(cleanupLock) {
            activePreparations--
            cleanupRequested && activePreparations == 0 && !cleanedUp
        }
        if (cleanNow) cleanUp()
    }

    private fun requestCleanup() {
        val cleanNow = synchronized(cleanupLock) {
            cleanupRequested = true
            activePreparations == 0 && !cleanedUp
        }
        if (cleanNow) cleanUp()
    }

    private fun cleanUp() {
        val shouldClean = synchronized(cleanupLock) {
            if (cleanedUp) false else {
                cleanedUp = true
                true
            }
        }
        if (shouldClean) {
            scope.launch {
                cropDir.deleteRecursively()
            }
        }
    }
}

private suspend fun Any.decodePreview(
    context: Context,
    maxPreviewSize: Int
): Bitmap? {
    if (this is Bitmap) {
        return withContext(Dispatchers.Default) {
            scaledDownTo(maxPreviewSize)
        }
    }
    if (this !is Uri && this !is File && this !is String) return null

    return context.imageLoader.execute(
        ImageRequest.Builder(context)
            .data(this)
            .size(maxPreviewSize)
            .scale(Scale.FIT)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
    ).image?.toBitmap()
}

private fun Bitmap.scaledDownTo(maxSize: Int): Bitmap {
    val largestSide = max(width, height)
    if (largestSide <= maxSize) return this

    val scale = maxSize / largestSide.toFloat()
    return this.scale(
        (width * scale).roundToInt().coerceAtLeast(1),
        (height * scale).roundToInt().coerceAtLeast(1)
    )
}

private suspend fun Any.prepareCropSource(
    context: Context,
    cropDir: File,
    targetFile: File,
    previewBitmap: Bitmap
): PreparedCropSource? = withContext(Dispatchers.IO) {
    val partFile = File(cropDir, "${targetFile.name}.part")
    partFile.delete()
    targetFile.delete()

    val exifInfo = when (this@prepareCropSource) {
        is Bitmap -> {
            if (!writePngTo(partFile)) return@withContext null
            ExifInfo()
        }

        is Uri -> toCropSource(context, cropDir, partFile, previewBitmap) ?: return@withContext null
        is File -> toUri().toCropSource(context, cropDir, partFile, previewBitmap)
            ?: return@withContext null

        is String -> toUri().toCropSource(context, cropDir, partFile, previewBitmap)
            ?: return@withContext null

        else -> return@withContext null
    }

    if (!partFile.hasDecodableBounds() || partFile.length() == 0L) return@withContext null
    if (!partFile.renameTo(targetFile)) {
        partFile.copyTo(targetFile, overwrite = true)
        partFile.delete()
    }
    if (!targetFile.hasDecodableBounds() || targetFile.length() == 0L) return@withContext null

    PreparedCropSource(targetFile.toUri(), exifInfo)
}

private suspend fun Uri.toCropSource(
    context: Context,
    cropDir: File,
    sourceFile: File,
    previewBitmap: Bitmap
): ExifInfo? {
    val originalFile = copyOriginalTo(context, cropDir)

    return try {
        if (originalFile?.hasDecodableBounds(previewBitmap) == true) {
            if (!originalFile.renameTo(sourceFile)) {
                originalFile.copyTo(sourceFile, overwrite = true)
            }
            return context.readExifInfo(sourceFile.toUri())
        }

        val bitmap = context.imageLoader.execute(
            ImageRequest.Builder(context)
                .data(originalFile?.toUri() ?: this)
                .size(CoilSize.ORIGINAL)
                .maxBitmapSize(CoilSize.ORIGINAL)
                .allowHardware(false)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .build()
        ).image?.toBitmap() ?: return null
        val written = try {
            bitmap.writePngTo(sourceFile)
        } finally {
            bitmap.recycle()
        }
        if (!written) return null

        if (originalFile != null) {
            try {
                ImageHeaderParser.copyIccProfileToPng(originalFile.path, sourceFile.path)
            } catch (e: IOException) {
                e.makeLog("AdvancedCrop", Logger.Level.Warn) { "Cannot copy image color profile" }
            }
        }

        ExifInfo()
    } finally {
        originalFile?.delete()
    }
}

private fun File.canDecodeRegion(previewBitmap: Bitmap?): Boolean {
    val decoder = runCatching {
        BitmapLoadUtils.openRegionDecoder(absolutePath)
    }.getOrNull() ?: return false

    return try {
        val width = decoder.width
        val height = decoder.height

        if (width <= 0 || height <= 0) return false

        val testWidth = minOf(width, 32)
        val testHeight = minOf(height, 32)

        decoder.decodeRegion(
            Rect(0, 0, testWidth, testHeight),
            BitmapFactory.Options().apply {
                inPreferredConfig = ColorPreservingCrop.preferredConfig(previewBitmap)
                inScaled = false
            }
        )?.let { bitmap ->
            try {
                previewBitmap == null || ColorPreservingCrop.preservesColorInfo(
                    bitmap,
                    previewBitmap
                )
            } finally {
                bitmap.recycle()
            }
        } ?: false
    } catch (_: Throwable) {
        false
    } finally {
        decoder.recycle()
    }
}

private suspend fun Uri.copyOriginalTo(context: Context, cropDir: File): File? {
    val file = withContext(Dispatchers.IO) {
        File.createTempFile("source_", context.extensionFor(this@copyOriginalTo), cropDir)
    }
    return try {
        val input = context.contentResolver.openInputStream(this)
        if (input == null) {
            file.delete()
            return null
        }
        input.use {
            file.outputStream().buffered(64 * 1024).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                }
            }
        }
        file
    } catch (e: CancellationException) {
        file.delete()
        throw e
    } catch (_: Exception) {
        file.delete()
        null
    }
}

private fun Context.newCropOutputFile(): File {
    return File(cacheDir, "crop_results")
        .apply(File::mkdirs)
        .let { File(it, "${UUID.randomUUID()}_out.png") }
}

private fun Bitmap.writePngTo(file: File): Boolean {
    return file.outputStream().use {
        compress(Bitmap.CompressFormat.PNG, 100, it)
    }
}

private fun File.hasDecodableBounds(previewBitmap: Bitmap? = null): Boolean {
    val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(absolutePath, options)
    return options.outWidth > 0 && options.outHeight > 0 && canDecodeRegion(previewBitmap)
}

private fun Context.extensionFor(uri: Uri): String {
    val extension = if (uri.scheme == "content") {
        MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(contentResolver.getType(uri))
    } else {
        MimeTypeMap.getFileExtensionFromUrl(uri.toString())
    }?.takeIf { it.isNotBlank() }

    return extension?.let { ".$it" } ?: ".tmp"
}

private fun Context.readExifInfo(uri: Uri): ExifInfo {
    val orientation = runCatching {
        contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrNull() ?: BitmapLoadUtils.getExifOrientation(this, uri)
    return ExifInfo(orientation)
}

@Composable
internal fun AdvancedCropImpl(
    controller: CropController,
    imageModel: Any?,
    rotationAngle: Float,
    targetRotation: Int,
    isFlippedHorizontally: Boolean,
    aspectRatio: Float?,
    modifier: Modifier = Modifier,
    isOverlayDraggable: Boolean = false,
    isChangingValues: Boolean = false,
    wrapCropBoundsTrigger: Int = 0,
    wrapCropBoundsAnimated: Boolean = true,
    resetZoomTrigger: Int = 0,
    gridLinesCount: Int = 2,
    topPadding: Dp = Dp.Unspecified,
    bottomPadding: Dp = Dp.Unspecified,
    startPadding: Dp = Dp.Unspecified,
    endPadding: Dp = Dp.Unspecified,
    croppingTrigger: Boolean,
    gridColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    handlesColor: Color = MaterialTheme.colorScheme.primaryFixed,
    oneFingerZoom: Boolean = true,
    maxZoom: Float,
    onCropped: (Uri) -> Unit,
    onZoomChange: (Float) -> Unit = {},
    onLoadingStateChange: (Boolean) -> Unit = {},
    onViewLoaded: (AdvancedCropView) -> Unit = {},
    onViewChanged: (AdvancedCropView?) -> Unit = {},
    onTransformationStart: () -> Unit = {},
    onTransformationEnd: () -> Unit = {}
) {
    val context = LocalContext.current
    val session = controller.session
    val isSourceSideways = abs(targetRotation) % 180 == 90

    val onCropped by rememberUpdatedState(onCropped)
    val currentImageModel by rememberUpdatedState(imageModel)
    val onZoomChange by rememberUpdatedState(onZoomChange)
    val onLoadingStateChange by rememberUpdatedState(onLoadingStateChange)
    val currentOnViewLoaded by rememberUpdatedState(onViewLoaded)
    val currentOnViewChanged by rememberUpdatedState(onViewChanged)
    val currentOnTransformationStart by rememberUpdatedState(onTransformationStart)
    val currentOnTransformationEnd by rememberUpdatedState(onTransformationEnd)

    DisposableEffect(controller) {
        onDispose {
            controller.invalidate()
        }
    }

    LaunchedEffect(imageModel) {
        if (imageModel == null) {
            controller.clear()
            onLoadingStateChange(false)
        } else {
            controller.loadImage(
                imageModel = imageModel,
                context = context,
                onLoadingStateChange = onLoadingStateChange
            )
        }
    }

    AnimatedContent(
        targetState = session,
        transitionSpec = {
            fadeIn() togetherWith fadeOut() using SizeTransform(false)
        }
    ) { targetSession ->
        if (targetSession != null) {
            val resolvedAspectRatio = aspectRatio
                ?: targetSession.sourceAspectRatio(isSourceSideways)

            var viewInstance by remember(targetSession.id) {
                mutableStateOf<AdvancedCropView?>(null)
            }
            var viewLoadVersion by remember(targetSession.id) {
                mutableIntStateOf(0)
            }
            var isCropping by remember(targetSession.id) {
                mutableStateOf(false)
            }
            val appliedResetZoomTrigger = remember(targetSession.id) {
                intArrayOf(resetZoomTrigger)
            }
            val currentViewLoadVersion = viewLoadVersion
            val currentIsCropping by produceState(isCropping) {
                snapshotFlow { isCropping }
                    .collectLatest {
                        if (!it) delay(300.milliseconds)

                        value = it
                    }
            }
            AndroidView(
                modifier = modifier,
                factory = { viewContext ->
                    AdvancedCropView(viewContext).apply {
                        this.onTransformationStart = { currentOnTransformationStart() }
                        this.onTransformationEnd = { currentOnTransformationEnd() }
                        setPadding(
                            bottomPadding = bottomPadding,
                            topPadding = topPadding,
                            startPadding = startPadding,
                            endPadding = endPadding
                        )
                        setBackgroundColor(Color.Transparent.toArgb())
                        // Keep the view hidden until the loaded image has had its saved matrix
                        // and crop frame restored. Otherwise UCrop draws its default state once.
                        alpha = 0f
                        val advancedCropView = this
                        cropImageView.apply {
                            maxScaleMultiplier = maxZoom
                            isOneFingerZoomEnabled = oneFingerZoom
                            sourceRotationDegrees = targetRotation
                            isImageFlipHorizontally = isFlippedHorizontally
                            targetAspectRatio = resolvedAspectRatio
                            onImageLaidOut = {
                                if (controller.isCurrent(targetSession) &&
                                    currentImageModel == targetSession.key &&
                                    !isCropping
                                ) {
                                    viewLoadVersion++
                                    currentOnViewLoaded(advancedCropView)
                                    advancedCropView.transformationTrackingEnabled = true
                                    onZoomChange(currentZoom)
                                    advancedCropView.alpha = 1f
                                    onLoadingStateChange(false)
                                }
                            }
                            onScaleChanged = {
                                if (controller.isCurrent(targetSession) &&
                                    currentImageModel == targetSession.key &&
                                    !isCropping &&
                                    !advancedCropView.restoringState
                                ) {
                                    onZoomChange(currentZoom)
                                }
                            }
                            setImageBitmap(targetSession.previewBitmap)
                        }
                    }.also {
                        viewInstance = it
                        currentOnViewChanged(it)
                    }
                },
                update = {
                    it.cropImageView.apply {
                        isEnabled = !currentIsCropping
                        isOneFingerZoomEnabled = oneFingerZoom
                        maxScaleMultiplier = maxZoom
                        if (currentViewLoadVersion > 0 && !currentIsCropping) {
                            val transformAspectRatio = if (
                                aspectRatio == null &&
                                abs(targetRotation) % 180 ==
                                abs(sourceRotationDegrees) % 180
                            ) {
                                targetAspectRatio
                            } else {
                                resolvedAspectRatio
                            }
                            val resetImage = resetZoomTrigger != appliedResetZoomTrigger[0]
                            applyTargetTransform(
                                rotationAngle,
                                targetRotation,
                                isFlippedHorizontally,
                                transformAspectRatio,
                                isChangingValues,
                                resetImage
                            )
                            if (resetImage) {
                                appliedResetZoomTrigger[0] = resetZoomTrigger
                            }
                        }
                    }
                    it.overlayView.apply {
                        isEnabled = !currentIsCropping
                        setGridStyle(
                            color = gridColor.toArgb(),
                            handleColor = handlesColor.toArgb(),
                            linesCount = gridLinesCount
                        )
                        freestyleCropMode = when {
                            aspectRatio != null -> OverlayView.FREESTYLE_CROP_MODE_DISABLE
                            isOverlayDraggable -> OverlayView.FREESTYLE_CROP_MODE_ENABLE
                            else -> OverlayView.FREESTYLE_CROP_MODE_ENABLE_WITH_PASS_THROUGH
                        }
                    }
                }
            )
            LaunchedEffect(viewInstance, wrapCropBoundsTrigger) {
                if (wrapCropBoundsTrigger > 0) {
                    viewInstance?.cropImageView?.apply {
                        cancelAllAnimations()
                        setImageToWrapCropBounds(wrapCropBoundsAnimated)
                    }
                }
            }
            LaunchedEffect(viewInstance, croppingTrigger, currentViewLoadVersion) {
                if (!croppingTrigger || currentViewLoadVersion == 0 || isCropping) {
                    return@LaunchedEffect
                }

                val cropImageView = viewInstance?.cropImageView
                if (cropImageView == null) {
                    onLoadingStateChange(false)
                    return@LaunchedEffect
                }
                isCropping = true
                cropImageView.prepareForCrop()
                cropImageView.isEnabled = false
                viewInstance?.overlayView?.isEnabled = false
                onLoadingStateChange(true)
                val preparedSource = try {
                    targetSession.source.await()
                } catch (e: CancellationException) {
                    if (controller.isCurrent(targetSession) &&
                        currentImageModel == targetSession.key &&
                        viewInstance?.cropImageView === cropImageView
                    ) {
                        isCropping = false
                        cropImageView.isEnabled = true
                        viewInstance?.overlayView?.isEnabled = true
                        onLoadingStateChange(false)
                    }
                    throw e
                }
                if (!controller.isCurrent(targetSession) ||
                    currentImageModel != targetSession.key ||
                    viewInstance?.cropImageView !== cropImageView
                ) {
                    return@LaunchedEffect
                }
                if (preparedSource == null) {
                    isCropping = false
                    cropImageView.isEnabled = true
                    viewInstance?.overlayView?.isEnabled = true
                    onLoadingStateChange(false)
                    return@LaunchedEffect
                }

                targetSession.cropTask = cropImageView.cropAndSaveImageTask(
                    preparedSource.uri,
                    targetSession.outputUri,
                    preparedSource.exifInfo,
                    object : BitmapCropCallback {
                        override fun onBitmapCropped(
                            resultUri: Uri,
                            offsetX: Int,
                            offsetY: Int,
                            imageWidth: Int,
                            imageHeight: Int
                        ) {
                            targetSession.cropTask = null
                            if (!controller.isCurrent(targetSession) ||
                                currentImageModel != targetSession.key ||
                                viewInstance?.cropImageView !== cropImageView
                            ) return

                            val resultFile = resultUri.path?.let(::File)
                            if (resultFile?.exists() == true && resultFile.length() > 0L) {
                                isCropping = false
                                cropImageView.isEnabled = true
                                viewInstance?.overlayView?.isEnabled = true
                                onLoadingStateChange(false)
                                onCropped(resultUri)
                            } else {
                                onCropFailure(
                                    IOException("Output file was not created: ${resultUri.path}")
                                )
                            }
                        }

                        override fun onCropFailure(t: Throwable) {
                            targetSession.cropTask = null
                            if (controller.isCurrent(targetSession) &&
                                currentImageModel == targetSession.key &&
                                viewInstance?.cropImageView === cropImageView
                            ) {
                                isCropping = false
                                cropImageView.isEnabled = true
                                viewInstance?.overlayView?.isEnabled = true
                                onLoadingStateChange(false)
                            }
                        }
                    },
                    aspectRatio != null
                )
            }
        }
    }
}

internal fun normalizeCropRotation(degrees: Int): Int {
    return ((degrees + 180) % 360 + 360) % 360 - 180
}