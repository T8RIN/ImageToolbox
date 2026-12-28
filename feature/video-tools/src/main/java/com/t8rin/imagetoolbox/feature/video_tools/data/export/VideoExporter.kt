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

@file:OptIn(UnstableApi::class, ExperimentalApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.export

import android.graphics.Bitmap
import android.media.MediaCodecInfo
import android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
import android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
import android.media.MediaExtractor
import android.media.metrics.LogSessionId
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.Effect
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.SpeedParameters
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.Clock
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.effect.Crop
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.muxer.Mp4Muxer
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Codec
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultAssetLoaderFactory
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.EncoderSelector
import androidx.media3.transformer.EncoderUtil
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.AndroidVideoCapabilities
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioAssetLoader
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioDuration
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.copyAudio
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.extractPcm
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.soundEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.soundtrackEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.audioMimeType
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.muxerFactory
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.dualCropEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.framingEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.resizeEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.stabilization
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.videoSubtitles
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.videoWatermark
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.visualEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.isWebm
import com.t8rin.imagetoolbox.feature.video_tools.data.mimeType
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoBitrateMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoContainer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.cropSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.exportSettings
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.fadeDurationMs
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.frameSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.visualizerInfo
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal class VideoExporter(
    private val watermarkApplier: WatermarkApplier<Bitmap>
) {

    suspend fun export(
        inputs: List<Uri>,
        params: VideoParams,
        output: File,
        source: VideoInfo? = null,
        onProgress: (Float) -> Unit = {}
    ) {
        val input = inputs.first()
        val info = source ?: when (params) {
            is VideoParams.Sequence -> params.clips.firstOrNull()?.info ?: inspect(input)
            is VideoParams.AudioToVideo -> input.imageVideoInfo()
            is VideoParams.Visualizer -> visualizerInfo(requireNotNull(params.analysis).durationMs)
            else -> inspect(input)
        }
        when (params) {
            is VideoParams.ExtractAudio -> {
                require(params.track in info.audioTracks.indices) {
                    getString(R.string.video_no_audio)
                }
                when (params.format) {
                    AudioFormat.Original -> return copyAudio(
                        input = input,
                        params = params,
                        info = info,
                        output = output,
                        onProgress = onProgress
                    )

                    AudioFormat.Flac, AudioFormat.Wav ->
                        return extractPcm(
                            input = input,
                            params = params,
                            durationMs = info.durationMs,
                            output = output,
                            onProgress = onProgress
                        )

                    else -> Unit
                }
            }

            is VideoParams.Volume ->
                require(info.audioTracks.isNotEmpty()) { getString(R.string.video_no_audio) }

            is VideoParams.ReplaceAudio -> requireNotNull(params.audio)
            is VideoParams.Framing -> require(params.canEncode(info)) { getString(R.string.video_unsupported) }
            is VideoParams.Filters -> require(params.ready)
            is VideoParams.Subtitles -> requireNotNull(params.file)
            else -> Unit
        }

        val composition = buildComposition(
            inputs = inputs,
            params = params,
            info = info
        )
        val thread = HandlerThread("VideoExporter").apply { start() }
        try {
            withContext(Handler(thread.looper).asCoroutineDispatcher()) {
                val finished = CompletableDeferred<Unit>()
                val transformer = Transformer.Builder(appContext)
                    .setLooper(thread.looper)
                    .apply { configure(params, info) }
                    .addListener(
                        object : Transformer.Listener {
                            override fun onCompleted(
                                composition: Composition,
                                exportResult: ExportResult
                            ) {
                                val codec = params.exportSettings?.codec
                                if (codec != null && codec.mimeType != exportResult.videoMimeType) {
                                    finished.completeExceptionally(
                                        IOException(getString(R.string.video_unsupported))
                                    )
                                } else finished.complete(Unit)
                            }

                            override fun onError(
                                composition: Composition,
                                exportResult: ExportResult,
                                exportException: ExportException
                            ) {
                                finished.completeExceptionally(exportException)
                            }
                        }
                    ).build()

                transformer.start(composition, output.absolutePath)
                val progressJob = launch {
                    val holder = ProgressHolder()
                    while (isActive) {
                        if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress / 100f)
                        }
                        delay(200)
                    }
                }
                try {
                    finished.await()
                    onProgress(1f)
                } finally {
                    progressJob.cancel()
                    if (!finished.isCompleted) transformer.cancel()
                }
            }
        } finally {
            thread.quitSafely()
        }
        if (params is VideoParams.Metadata) params.writeMetadata(output)
    }

    private suspend fun inspect(uri: Uri) = runInterruptible { uri.videoInfo() }

    suspend fun buildComposition(
        inputs: List<Uri>,
        params: VideoParams,
        info: VideoInfo,
        preview: (() -> VideoPreviewFrame)? = null
    ): Composition {
        val input = inputs.first()
        val hasAudio = info.audioTracks.isNotEmpty()
        if (params is VideoParams.Merge && params.clips.isEmpty()) {
            val clips = inputs.mapIndexed { index, uri ->
                VideoClip(
                    info = if (index == 0) info else inspect(uri),
                    uri = uri.toString()
                )
            }
            return params.copy(clips = clips).mediaComposition(
                inputs = inputs,
                info = info,
                preview = preview
            )
        }
        if (params is VideoParams.Composition) {
            return params.mediaComposition(
                inputs = inputs,
                info = info,
                preview = preview
            )
        }
        if (params is VideoParams.Filters && params.multiVideo) {
            return params.chromaKey(
                uri = input,
                info = info,
                preview = preview
            )
        }

        if (params is VideoParams.Visualizer) {
            return params.visualization(
                input = input,
                info = info,
                preview = preview
            )
        }
        if (params is VideoParams.Cut) {
            val ranges = params.ranges(info.durationMs)
            val transmux = params.fast && ranges.size > 1 &&
                    info.codec in Mp4Muxer.SUPPORTED_VIDEO_SAMPLE_MIME_TYPES &&
                    ranges.all { it.startMs == 0L || input.isKeyFrame(it.startMs) }
            val clips = ranges.map { range ->
                input.item(
                    durationMs = info.durationMs,
                    startUs = range.startMs * 1000,
                    endMs = range.endMs.takeIf { it in 1 until info.durationMs },
                    keyFrame = transmux
                ).build()
            }
            return Composition.Builder(clips.sequence(hasAudio))
                .setTransmuxVideo(transmux)
                .build()
        }

        if (params is VideoParams.ReplaceAudio && params.audio != null) {
            val mix = hasAudio && params.originalVolume > 0f
            val video = input.item(info.durationMs)
                .apply {
                    if (mix) {
                        setVolume(
                            volume = params.originalVolume,
                            pitch = params.originalPitch
                        )
                    }
                }
                .build()
            return Composition.Builder(
                listOf(video).sequence(mix),
                replacementAudio(
                    input = params.audio.toUri(),
                    params = params,
                    durationMs = info.durationMs
                )
            ).setTransmuxVideo(info.codec in Mp4Muxer.SUPPORTED_VIDEO_SAMPLE_MIME_TYPES)
                .build()
        }

        val item = input.item(info.durationMs)
        if (params is VideoParams.Speed && (params.variable || params.speed != 1f)) {
            val speed = object : SpeedProvider {
                override fun getSpeed(timeUs: Long) = params.speedAt(timeUs / 1000)

                override fun getNextSpeedChangeTimeUs(timeUs: Long) =
                    params.nextChange(timeUs / 1000)?.times(1000) ?: C.TIME_UNSET
            }
            item.setSpeed(SpeedParameters(speed, params.keepPitch))
            if (params.variable || params.speed > 1f) {
                item.setFrameRate(info.fps.roundToInt().coerceAtLeast(60))
            }
        }

        val settings = params.exportSettings
        val sampleRate = when {
            params is VideoParams.ExtractAudio && params.format == AudioFormat.Ogg -> 48_000
            params is VideoParams.ExtractAudio -> params.sampleRate
            settings?.opus == true && !settings.mute && hasAudio -> 48_000
            else -> 0
        }
        val audioEffects = if (hasAudio) {
            val durationMs =
                if (params is VideoParams.Fade) info.fadeDurationMs else info.durationMs
            params.audioEffects(
                durationMs = durationMs,
                sampleRate = sampleRate,
                previewParams = preview
            )
        } else emptyList()
        val videoEffects = if (params is VideoParams.Visual && preview != null) {
            params.previewEffects(
                info = info,
                frame = preview
            )
        } else videoEffects(
            input = input,
            params = params,
            info = info,
            preview = preview
        )
        item.setEffects(Effects(audioEffects, videoEffects))

        if (params is VideoParams.ExtractAudio) {
            return Composition.Builder(
                EditedMediaItemSequence.withAudioFrom(listOf(item.build()))
            ).build()
        }

        val mute = params == VideoParams.Mute || settings?.mute == true
        val composition = Composition.Builder(listOf(item.build()).sequence(!mute && hasAudio))
        if (info.isHdr && settings?.toneMapHdr == true) {
            val mode = when {
                GlUtil.isYuvTargetExtensionSupported() ->
                    Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL

                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                    Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_MEDIACODEC

                else -> throw UnsupportedOperationException(getString(R.string.video_unsupported))
            }
            composition.setHdrMode(mode)
        }
        return composition.build()
    }

    private suspend fun videoEffects(
        input: Uri,
        params: VideoParams,
        info: VideoInfo,
        preview: (() -> VideoPreviewFrame)?
    ): List<Effect> = buildList {
        when (params) {
            is VideoParams.Visual -> addAll(params.visualEffects(info))

            is VideoParams.Stabilizer -> add(
                requireNotNull(params.path).stabilization(
                    params = params,
                    info = info,
                    preview = preview
                )
            )

            is VideoParams.Crop -> add(
                Crop(
                    params.left * 2 - 1,
                    params.right * 2 - 1,
                    1 - params.bottom * 2,
                    1 - params.top * 2
                )
            )

            is VideoParams.DualCrop -> add(
                params.dualCropEffect(
                    info = info,
                    preview = preview
                )
            )

            is VideoParams.Resize -> addAll(
                params.resizeEffects(
                    info = info,
                    preview = preview
                )
            )

            is VideoParams.Framing -> add(
                params.framingEffect(
                    info = info,
                    preview = preview
                )
            )

            is VideoParams.Rotate -> {
                val rotation = ScaleAndRotateTransformation.Builder()
                    .setScale(
                        if (params.flipHorizontal) -1f else 1f,
                        if (params.flipVertical) -1f else 1f
                    )
                    .setRotationDegrees(-params.degrees)
                    .build()
                add(rotation)
                params.cropSize(info)?.let { [width, height] ->
                    val size = rotation.configure(info.width, info.height)
                    val x = width.toFloat() / size.width
                    val y = height.toFloat() / size.height
                    add(Crop(-x, x, -y, y))
                }
            }

            is VideoParams.Watermark -> add(
                watermarkApplier.videoWatermark(
                    input = input,
                    info = info,
                    watermark = params,
                    preview = preview
                )
            )

            is VideoParams.Subtitles -> params.file?.let {
                add(it.toUri().videoSubtitles(params))
            }

            else -> params.exportSettings?.let {
                val size = it.frameSize(
                    capabilities = AndroidVideoCapabilities,
                    info = info
                )
                if (size != null) {
                    val [w, h] = size
                    add(
                        Presentation.createForWidthAndHeight(
                            w,
                            h,
                            Presentation.LAYOUT_SCALE_TO_FIT
                        )
                    )
                } else if (it.height > 0) {
                    add(Presentation.createForHeight(it.height))
                }
                if (it.fps > 0 && (info.fps == 0f || info.fps > it.fps)) {
                    add(FrameDropEffect.createDefaultFrameDropEffect(it.fps.toFloat()))
                }
            }
        }
    }

    private fun Uri.isKeyFrame(timeMs: Long): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(appContext, this, null)
            val track = (0 until extractor.trackCount).firstOrNull {
                MediaFormatUtil.isVideoFormat(extractor.getTrackFormat(it))
            } ?: return false
            extractor.selectTrack(track)
            extractor.seekTo(timeMs * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            extractor.sampleTime / 1000 == timeMs
        } catch (_: IOException) {
            false
        } finally {
            extractor.release()
        }
    }

    private fun Transformer.Builder.configure(
        params: VideoParams,
        info: VideoInfo
    ) {
        if (Util.isRunningOnEmulator() && params !is VideoParams.ExtractAudio) {
            val decoder = DefaultDecoderFactory.Builder(appContext)
                .setMediaCodecSelector(MediaCodecSelector.PREFER_SOFTWARE)
                .setEnableDecoderFallback(true)
                .build()
            setAssetLoaderFactory(
                DefaultAssetLoaderFactory(
                    appContext,
                    decoder,
                    Clock.DEFAULT,
                    null
                )
            )
        }
        setMuxerFactory(params.muxerFactory(info.durationMs))
        val encoder = DefaultEncoderFactory.Builder(appContext)
        val settings = params.exportSettings
        if (settings != null) {
            val videoMime = settings.codec.mimeType
            setVideoMimeType(videoMime)
            setPortraitEncodingEnabled(settings.codec.container != VideoContainer.Mp4)
            if (!settings.mute && info.audioTracks.isNotEmpty()) {
                setAudioMimeType(if (settings.opus) MimeTypes.AUDIO_OPUS else MimeTypes.AUDIO_AAC)
            }
            val bitrate =
                if (params is VideoParams.Compress) params.targetBitrate(info) else settings.bitrate
            val video = VideoEncoderSettings.Builder()
            if (bitrate > 0) video.setBitrate(bitrate * 1000)
            if (settings.keyframeInterval > 0) {
                video.setiFrameIntervalSeconds(settings.keyframeInterval.toFloat())
            }
            if (!info.isHdr || settings.toneMapHdr) {
                settings.profile?.let { profile ->
                    video.setEncodingProfileLevel(profile.id, profile.level)
                }
            }
            when (settings.bitrateMode) {
                VideoBitrateMode.Cbr -> video.setBitrateMode(BITRATE_MODE_CBR)
                VideoBitrateMode.Vbr -> video.setBitrateMode(BITRATE_MODE_VBR)
                VideoBitrateMode.Auto -> {
                    val encoders = EncoderSelector.DEFAULT.selectEncoderInfos(videoMime)
                    if (bitrate > 0 && encoders.isNotEmpty() && encoders.all {
                            EncoderUtil.isBitrateModeSupported(it, videoMime, BITRATE_MODE_CBR)
                        }
                    ) {
                        video.setBitrateMode(BITRATE_MODE_CBR)
                    }
                }
            }
            encoder.setRequestedVideoEncoderSettings(video.build())
        }

        when (params) {
            is VideoParams.Trim -> experimentalSetTrimOptimizationEnabled(params.fast)
            is VideoParams.Silence -> {
                setAssetLoaderFactory(audioAssetLoader(params.track))
                setAudioMimeType(MimeTypes.AUDIO_AAC)
            }

            is VideoParams.Visualizer -> {
                setVideoMimeType(MimeTypes.VIDEO_H264)
                setAudioMimeType(MimeTypes.AUDIO_AAC)
            }

            is VideoParams.ExtractAudio -> {
                setAssetLoaderFactory(audioAssetLoader(params.track))
                setAudioMimeType(params.audioMimeType)
            }

            is VideoParams.Fade -> if (params.audioFade.isEnabled && info.audioTracks.isNotEmpty()) {
                setAudioMimeType(MimeTypes.AUDIO_AAC)
            }

            is VideoParams.Volume, is VideoParams.ReplaceAudio,
            is VideoParams.Speed, is VideoParams.Merge -> {
                setAudioMimeType(MimeTypes.AUDIO_AAC)
            }

            else -> Unit
        }

        val audioBitrate = (params as? VideoParams.ExtractAudio)?.bitrate ?: settings?.audioBitrate
        val adts = params is VideoParams.ExtractAudio && params.format == AudioFormat.Aac
        if (audioBitrate != null) {
            val audio = AudioEncoderSettings.Builder()
            if (audioBitrate > 0) audio.setBitrate(audioBitrate * 1000)
            if (adts) audio.setProfile(MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            encoder.setRequestedAudioEncoderSettings(audio.build())
        }
        val factory = encoder.build()
        setEncoderFactory(object : Codec.EncoderFactory by factory {
            override fun isVideoFormatSupported(format: Format) =
                factory.isVideoFormatSupported(format)

            override fun audioNeedsEncoding() = factory.audioNeedsEncoding()

            override fun videoNeedsEncoding(): Boolean {
                if (params is VideoParams.Silence) return true
                if (params is VideoParams.Trim && !params.fast) {
                    if (params.intervals.isNotEmpty()) return true
                    val end = if (params.remove) params.range.startMs else params.range.endMs
                    if (end in 1 until info.durationMs) return true
                }
                if (settings?.codec?.isWebm == true && info.rotation != 0) return true
                return factory.videoNeedsEncoding()
            }

            override fun createForVideoEncoding(
                format: Format,
                logSessionId: LogSessionId?
            ): Codec {
                val mime = format.sampleMimeType
                if (settings == null && mime != null && !ColorInfo.isTransferHdr(format.colorInfo) &&
                    !format.supportsSize(mime)
                ) {
                    val fallback = listOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_H265)
                        .firstOrNull { it != mime && format.supportsSize(it) }
                    if (fallback != null) {
                        val output = format.buildUpon().setSampleMimeType(fallback).build()
                        return factory.createForVideoEncoding(output, logSessionId)
                    }
                }
                return factory.createForVideoEncoding(format, logSessionId)
            }
        })
    }
}

private fun VideoParams.Framing.canEncode(info: VideoInfo): Boolean {
    if (aspectRatio !is DomainAspectRatio.Custom) return true
    val [width, height] = outputSize(info)
    val longSide = maxOf(width, height)
    val shortSide = minOf(width, height)
    return aspectRatio.value in 2f / longSide..longSide / 2f && setOf(info.codec, MimeTypes.VIDEO_H264, MimeTypes.VIDEO_H265).any { mime ->
        EncoderSelector.DEFAULT.selectEncoderInfos(mime).any {
            EncoderUtil.getSupportedResolution(it, mime, longSide, shortSide) != null
        }
    }
}

private fun Format.supportsSize(mime: String): Boolean =
    EncoderSelector.DEFAULT.selectEncoderInfos(mime).any {
        it.getCapabilitiesForType(mime).videoCapabilities?.isSizeSupported(width, height) == true
    }

internal fun List<EditedMediaItem>.sequence(audio: Boolean): EditedMediaItemSequence =
    if (audio) EditedMediaItemSequence.withAudioAndVideoFrom(this)
    else EditedMediaItemSequence.withVideoFrom(this)

internal fun Uri.item(
    durationMs: Long,
    startUs: Long = 0,
    endMs: Long? = null,
    keyFrame: Boolean = false
): EditedMediaItem.Builder {
    val clip = MediaItem.ClippingConfiguration.Builder()
        .setStartPositionUs(startUs)
        .setStartsAtKeyFrame(keyFrame)
        .apply { if (endMs != null) setEndPositionMs(endMs) }
        .build()
    val item = MediaItem.Builder().setUri(this).setClippingConfiguration(clip).build()
    return EditedMediaItem.Builder(item).setDurationUs(durationMs * 1000)
}

internal suspend fun replacementAudio(
    input: Uri,
    params: VideoParams.ReplaceAudio,
    durationMs: Long
): EditedMediaItemSequence {
    val audioDurationMs = params.audioDurationMs.takeIf { it > 0 }
        ?: runInterruptible { input.audioDuration() }
    val builder = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
    val delayMs = params.offsetMs.coerceAtLeast(0)
    val skipMs = (-params.offsetMs).coerceAtLeast(0)
    require(delayMs < durationMs && skipMs < audioDurationMs)
    if (delayMs > 0) builder.addGap(delayMs * 1000)

    val lengthMs = if (params.loop) durationMs - delayMs
    else minOf(durationMs - delayMs, audioDurationMs - skipMs)
    var startMs = skipMs
    var elapsedMs = 0L
    while (elapsedMs < lengthMs) {
        currentCoroutineContext().ensureActive()
        val endMs = minOf(startMs + lengthMs - elapsedMs, audioDurationMs)
        val audio = params.soundtrackEffects(
            durationMs = lengthMs,
            elapsedMs = elapsedMs
        )
        builder.addItem(
            input.item(
                durationMs = audioDurationMs,
                startUs = startMs * 1000,
                endMs = endMs
            )
                .setEffects(Effects(audio, emptyList()))
                .build()
        )
        elapsedMs += endMs - startMs
        startMs = 0
    }
    return builder.build()
}

internal fun EditedMediaItem.Builder.setVolume(
    volume: Float,
    pitch: Int = 0
): EditedMediaItem.Builder = setEffects(
    Effects(
        soundEffects(
            volume = volume,
            pitch = pitch
        ),
        emptyList()
    )
)