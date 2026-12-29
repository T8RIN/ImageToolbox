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

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.imagetoolbox.core.utils.mimeType
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.analyzeAudio
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioDuration
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.lookupTable
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.readLookupBitmap
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.readCubeLut
import com.t8rin.imagetoolbox.feature.video_tools.data.export.VideoExporter
import com.t8rin.imagetoolbox.feature.video_tools.data.export.createMotionPhoto
import com.t8rin.imagetoolbox.feature.video_tools.data.export.fromAnimation
import com.t8rin.imagetoolbox.feature.video_tools.data.export.motionCoverSize
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.ContactSheet
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.FramesConverter
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.ReverseVideo
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.animationInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.prepareAnimation
import com.t8rin.imagetoolbox.feature.video_tools.data.input.cameraPath
import com.t8rin.imagetoolbox.feature.video_tools.data.input.copyPart
import com.t8rin.imagetoolbox.feature.video_tools.data.input.extractMotionVideo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.extractSubtitles
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoFrame
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoInfoOrNull
import com.t8rin.imagetoolbox.feature.video_tools.data.input.maxMediaBufferSize
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.repair.repairVideo
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoManager
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.CameraPath
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCapabilities
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoExportParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.photoOutput
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext

@OptIn(UnstableApi::class)
internal class AndroidVideoManager @Inject constructor(
    private val appScope: AppScope,
    private val fileController: FileController,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    watermarkApplier: WatermarkApplier<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : VideoManager<Bitmap, Composition, File>, DispatchersHolder by dispatchersHolder {

    override val capabilities: VideoCapabilities = AndroidVideoCapabilities

    private val exporter = VideoExporter(watermarkApplier)

    override suspend fun inspect(
        uri: String,
        animation: Boolean,
        includeImages: Boolean
    ): VideoInfo = withContext(ioDispatcher) {
        val input = uri.toUri()
        if (animation) return@withContext input.animationInfo()
        if (includeImages && input.mimeType()?.startsWith("video/") != true) {
            input.imageVideoInfoOrNull()?.let { return@withContext it }
        }
        runInterruptible {
            input.videoInfo().copy(sizeBytes = fileController.getSize(uri) ?: 0)
        }.also {
            require(it.width > 0 && it.height > 0 && it.durationMs > 0) {
                getString(R.string.video_unsupported)
            }
        }
    }

    override suspend fun prepareAnimation(uri: String) = uri.toUri().prepareAnimation()

    override suspend fun motionVideo(uri: String) = cacheVideoPreview(
        dispatcher = ioDispatcher,
        write = { folder ->
            val file = File(folder, "motion.mp4")
            file to uri.toUri().extractMotionVideo(file)
        }
    )

    override suspend fun repair(
        uri: String,
        reference: String?,
        onProgress: (Float) -> Unit
    ) = cacheVideoPreview(
        dispatcher = ioDispatcher,
        write = { folder ->
            val file = File(folder, "repaired.mp4")
            uri.toUri().repairVideo(reference?.toUri(), file, onProgress)
            file to inspect(file.toUri().toString(), animation = false)
        }
    )

    override suspend fun cacheFrame(image: Bitmap, format: ImageFormat): File =
        cacheVideoPreview(
            dispatcher = ioDispatcher,
            write = { folder ->
                val file = File(folder, "frame.${format.extension}")
                val info = ImageInfo(imageFormat = format)
                file.writeBytes(imageCompressor.compressAndTransform(image, info))
                file
            }
        )

    override suspend fun cameraPath(
        uri: String,
        onProgress: (Float) -> Unit
    ): CameraPath = withContext(defaultDispatcher) {
        uri.toUri().cameraPath(onProgress)
    }

    override suspend fun prepareForEditing(
        uri: String,
        info: VideoInfo,
        params: VideoParams
    ): File? {
        when (params.hdr) {
            VideoParams.Hdr.Original -> return null
            VideoParams.Hdr.Auto -> if (!FramesConverter.useBitmapForHdr) return null
            VideoParams.Hdr.ConvertToSdr -> Unit
        }
        return cacheVideoPreview(
            dispatcher = ioDispatcher,
            write = { folder ->
                val input = uri.toUri()
                val name = input.filename()?.substringAfterLast('/')?.substringBeforeLast('.')
                val file = File(folder, "${name ?: "video"}.mp4")
                if (FramesConverter.useBitmapForHdr) {
                    FramesConverter.toSdr(
                        input = input,
                        info = info,
                        output = file
                    )
                } else {
                    exporter.export(
                        inputs = listOf(input),
                        params = VideoParams.Convert(VideoExportParams(toneMapHdr = true)),
                        output = file,
                        source = info
                    )
                }
                file
            }
        )
    }

    override fun releaseFiles(files: List<File>) {
        appScope.launch(ioDispatcher) {
            files.forEach { it.delete() }
            files.mapNotNull { it.parentFile }.distinct().forEach { it.delete() }
        }
    }

    override suspend fun readLut(
        uri: String,
        type: VideoFilter.Type
    ): VideoParams.Filters.Lut = withContext(ioDispatcher) {
        require((fileController.getSize(uri) ?: 0) <= maxMediaBufferSize()) {
            getString(R.string.file_is_too_large)
        }
        val table = runSuspendCatching {
            if (type == VideoFilter.Type.LUT512x512) {
                uri.readLookupBitmap().lookupTable()
            } else {
                val stream = checkNotNull(appContext.contentResolver.openInputStream(uri.toUri()))
                stream.reader().use { it.readCubeLut() }
            }
        }.getOrElse {
            error(getString(R.string.file_is_corrupted_or_unsupported))
        }
        VideoParams.Filters.Lut(
            path = uri,
            table = table
        )
    }

    override suspend fun audioDuration(uri: String): Long = runInterruptible(ioDispatcher) {
        uri.toUri().audioDuration()
    }

    override suspend fun analyzeAudio(
        uri: String,
        durationMs: Long,
        track: Int,
        visualize: Boolean,
        onProgress: (Float) -> Unit
    ) = withContext(ioDispatcher) {
        uri.toUri().analyzeAudio(
            durationMs = durationMs,
            track = track,
            visualize = visualize,
            onProgress = onProgress
        )
    }

    override suspend fun frameTimes(uri: String): List<Long> = withContext(ioDispatcher) {
        FramesConverter.frameTimes(uri.toUri())
    }

    override suspend fun frames(
        uri: String,
        info: VideoInfo?,
        positions: List<Long>,
        width: Int,
        timestamps: List<Long>?,
        onFrame: (Int, Bitmap) -> Unit
    ) = withContext(ioDispatcher) {
        if (info?.isImage == true) {
            val frame = uri.toUri().imageVideoFrame(
                info = info,
                size = width
            )
            positions.indices.forEach { onFrame(it, frame) }
        } else {
            FramesConverter.previews(
                input = uri.toUri(),
                positions = positions,
                size = width,
                timestamps = timestamps,
                source = info,
                onFrame = onFrame
            )
        }
    }

    override suspend fun preview(
        uris: List<String>,
        info: VideoInfo,
        frame: () -> VideoPreviewFrame
    ): Composition = withContext(ioDispatcher) {
        exporter.buildComposition(
            inputs = uris.map(String::toUri),
            params = frame().params,
            info = info,
            preview = frame
        )
    }

    override suspend fun contactSheetFrames(
        uri: String,
        info: VideoInfo,
        params: VideoParams.ContactSheet,
        size: Int
    ): List<Pair<Long, Bitmap>> = withContext(ioDispatcher) {
        val height = minOf(
            size / params.rows,
            size / params.columns * info.height / info.width
        ).coerceAtLeast(1)
        buildList {
            FramesConverter.contactSheetFrames(
                input = uri.toUri(),
                info = info,
                params = params,
                height = height,
                onFrame = { _, time, frame ->
                    add(time to frame)
                }
            )
        }
    }

    override suspend fun contactSheet(
        info: VideoInfo,
        params: VideoParams.ContactSheet,
        frames: List<Pair<Long, Bitmap>>,
        size: Int
    ): Bitmap = withContext(ioDispatcher) {
        val sheet = ContactSheet(
            info = info,
            params = params,
            maxSize = size
        )
        frames.forEachIndexed { index, [time, frame] ->
            currentCoroutineContext().ensureActive()
            sheet.draw(index, time, frame)
        }
        sheet.bitmap
    }

    override suspend fun export(
        inputs: List<String>,
        info: VideoInfo,
        params: VideoParams,
        imageInfo: ImageInfo,
        filename: String,
        onProgress: (Float) -> Unit,
        onOutput: suspend (File) -> Unit
    ) = withContext(ioDispatcher) {
        val uris = inputs.map(String::toUri)
        val input = uris.first()
        val folder = File(appContext.cacheDir, "cache/${UUID.randomUUID()}")
        check(folder.mkdirs())
        val output = File(folder, filename)
        var completed = false

        suspend fun publish(file: File) {
            currentCoroutineContext().ensureActive()
            check(file.length() > 0) { getString(R.string.error_while_saving) }
            onOutput(file)
        }

        fun numberedFile(index: Int) = File(
            folder,
            "${output.nameWithoutExtension}_${
                (index + 1).toString().padStart(3, '0')
            }.${output.extension}"
        )

        try {
            when (params) {
                VideoParams.Repair -> {
                    input.copyPart(
                        start = 0,
                        size = info.sizeBytes,
                        output = output,
                        onProgress = onProgress
                    )
                    publish(output)
                }

                is VideoParams.MotionPhotoCreator -> {
                    val cover = params.cover?.toUri()?.let { uri ->
                        val limit = maxMediaBufferSize()
                        val size = uri.imageSize().motionCoverSize(limit)
                        val image = requireNotNull(
                            imageGetter.getImage(
                                data = uri,
                                size = size
                            )
                        )
                        require(image.allocationByteCount <= limit) { getString(R.string.oom_description) }
                        image
                    }
                    exporter.createMotionPhoto(
                        input = input,
                        info = info,
                        cover = cover,
                        positionMs = params.positionMs,
                        output = output,
                        onProgress = onProgress
                    )
                    publish(output)
                }

                is VideoParams.MotionPhoto -> {
                    val motion = requireNotNull(info.motionPhoto)
                    if (params.part != VideoParams.MotionPhoto.Part.Video) {
                        val photo = File(
                            folder,
                            "${output.nameWithoutExtension}.${motion.photoOutput().extension}"
                        )
                        input.copyPart(
                            start = motion.photoStart,
                            size = motion.photoSize,
                            output = photo
                        )
                        publish(photo)
                    }
                    if (params.part != VideoParams.MotionPhoto.Part.Photo) {
                        input.copyPart(
                            start = motion.videoStart,
                            size = motion.videoSize,
                            output = output
                        )
                        publish(output)
                    }
                }

                is VideoParams.ExtractSubtitles -> {
                    input.extractSubtitles(
                        params = params,
                        output = output,
                        durationMs = info.durationMs,
                        onProgress = onProgress
                    )
                    publish(output)
                }

                is VideoParams.FromAnimation -> {
                    exporter.fromAnimation(
                        input = input,
                        info = info,
                        params = params,
                        output = output,
                        onProgress = onProgress
                    )
                    publish(output)
                }

                is VideoParams.Split -> {
                    val source = if (info.isHdr) inspect(
                        uri = inputs.first(),
                        animation = false
                    ) else info
                    val ranges = params.ranges(info)
                    ranges.forEachIndexed { index, range ->
                        ensureActive()
                        val file = numberedFile(index)
                        exporter.export(
                            inputs = uris,
                            params = VideoParams.Trim(range),
                            output = file,
                            source = source,
                            onProgress = { onProgress((index + it) / ranges.size) }
                        )
                        publish(file)
                    }
                }

                is VideoParams.Images, is VideoParams.ContactSheet,
                is VideoParams.ToAnimation -> {
                    var index = 0
                    FramesConverter.convert(
                        input = input,
                        info = info,
                        params = params,
                        output = output,
                        onProgress = onProgress,
                        onImage = { image, _ ->
                            val file =
                                if (params is VideoParams.Images) numberedFile(index++) else output
                            file.writeBytes(
                                imageCompressor.compress(
                                    image,
                                    imageInfo.imageFormat,
                                    imageInfo.quality
                                )
                            )
                            publish(file)
                        }
                    )
                    if (params is VideoParams.ToAnimation) {
                        publish(output)
                    }
                }

                else -> {
                    when (params) {
                        is VideoParams.Reverse -> {
                            ReverseVideo.export(
                                input = input,
                                params = params,
                                output = output,
                                onProgress = onProgress
                            )
                        }

                        is VideoParams.Silence if info.isHdr && FramesConverter.useBitmapForHdr -> {
                            val video = File.createTempFile("sdr_", ".mp4", folder)
                            FramesConverter.toSdr(
                                input = input,
                                info = info,
                                output = video,
                                track = params.track
                            )
                            exporter.export(
                                inputs = listOf(video.toUri()),
                                params = params.copy(track = 0),
                                output = output,
                                onProgress = onProgress
                            )
                            video.delete()
                        }

                        else -> {
                            exporter.export(
                                inputs = uris,
                                params = params,
                                output = output,
                                source = info.takeUnless { it.isHdr && !params.exportOriginal },
                                onProgress = onProgress
                            )
                        }
                    }
                    publish(output)
                }
            }
            completed = true
        } finally {
            if (!completed) folder.deleteRecursively()
            else if (folder.list()?.isEmpty() == true) folder.delete()
        }
    }
}

internal suspend fun <T> cacheVideoPreview(
    dispatcher: CoroutineContext,
    write: suspend (File) -> T
): T {
    var folder: File? = null
    try {
        return withContext(dispatcher) {
            val directory = File(appContext.cacheDir, "cache/${UUID.randomUUID()}")
            check(directory.mkdirs())
            folder = directory
            write(directory)
        }
    } catch (throwable: Throwable) {
        folder?.deleteRecursively()
        throw throwable
    }
}