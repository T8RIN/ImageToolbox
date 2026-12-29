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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview

import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Surface
import androidx.annotation.OptIn
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.GlMatrixTransformation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.CompositionPlayer
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.exportSettings
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.frameSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.layout
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.previewStartMs
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.range
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.roundToInt

internal class VideoPlayback(
    player: Player,
    private val component: BaseVideoToolComponent<*>,
    private val position: MutableLongState,
    private val info: VideoInfo,
    private var multiVideo: Boolean
) : Player.Listener, DispatchersHolder by component {
    private val _player = mutableStateOf(player)
    val player by _player

    val positionMs: Long
        get() = position.longValue.coerceAtMost(durationMs - 1)
    val playlist by derivedStateOf {
        (component.params as? VideoParams.Sequence)?.playlist
    }

    private val _loading = mutableStateOf(true)
    val loading by _loading

    private val _ready = mutableStateOf(false)
    val ready by _ready

    private val _playing = mutableStateOf(false)
    val playing by _playing

    private val _ratio = mutableFloatStateOf(info.width.toFloat() / info.height)
    val ratio by _ratio

    private val _rendering = mutableStateOf(false)
    val rendering by _rendering

    private val _reversed = mutableStateOf<File?>(null)
    val reversed by _reversed

    private val _renderedDurationMs = mutableLongStateOf(0L)

    val outputRatio: Float
        get() {
            val settings = component.params.exportSettings ?: return ratio
            val size = settings.frameSize(
                capabilities = component.videoManager.capabilities,
                info = info
            ) ?: return ratio
            return size.first.toFloat() / size.second
        }

    val durationMs: Long
        get() = when (val params = component.params) {
            is VideoParams.Sequence -> playlist?.durationMs ?: params.durationMs.coerceAtLeast(1L)
            is VideoParams.AudioToVideo -> params.durationMs
            is VideoParams.Freeze -> info.durationMs + if (params.image == null) 0 else params.durationMs
            else -> _renderedDurationMs.longValue.takeIf { it > 0 } ?: info.durationMs
        }

    private val trimRanges by derivedStateOf {
        val params = component.params as? VideoParams.Cut ?: return@derivedStateOf emptyList()
        val enabled = when (params) {
            is VideoParams.Trim -> component.canSave
            is VideoParams.Silence -> params.skipInPreview && params.canCut
        }
        if (enabled) params.ranges(durationMs) else emptyList()
    }

    private var compositionRatio = ratio
    private var multiVideoComposition: Composition? = null
    private var scrubbing = false
    private var scrubSeekMs: Long? = null
    private var pendingPreview: LongRange? = null
    private var previewEndMs: Long? = null
    private var renderJob: Job? = null

    private val _surface = mutableStateOf<Surface?>(null)
    val surface by _surface

    private var surfaceSize = Size.ZERO

    fun setComposition(composition: Composition) {
        scrubSeekMs = null
        compositionRatio = composition.previewRatio(
            params = component.params,
            info = info
        )
        val nextMultiVideo = component.params.multiVideo
        val player = if (multiVideoComposition != null || multiVideo != nextMultiVideo) {
            replaceCompositionPlayer()
        } else player as CompositionPlayer
        multiVideo = nextMultiVideo
        multiVideoComposition = composition.takeIf { multiVideo }
        val range = pendingPreview
        pendingPreview = null
        if (range != null) position.longValue = range.first
        player.setComposition(
            composition,
            component.params.previewStartMs(
                info = info,
                positionMs = positionMs,
                durationMs = durationMs
            )
        )
        player.prepare()
        if (range != null && !component.isSaving) playUntil(range.last)
    }

    private fun replaceCompositionPlayer(): CompositionPlayer {
        val resume = player.playWhenReady
        releasePlayer()
        val replacement = component.params.createCompositionPlayer()
        _player.value = replacement
        replacement.addListener(this)
        surface?.let { replacement.setVideoSurface(it, surfaceSize) }
        replacement.playWhenReady = resume
        return replacement
    }

    fun setSurface(output: Surface, width: Int, height: Int) {
        _surface.value = output
        val player = player
        if (player is CompositionPlayer) {
            surfaceSize = Size(width, height)
            player.setVideoSurface(output, surfaceSize)
            if (previewEndMs != null && !component.isSaving) {
                player.play()
            } else if (!loading && !player.playWhenReady && player.playbackState == Player.STATE_READY) {
                if (multiVideo) refreshMultiVideo() else player.experimentalRedrawLastFrame()
            }
        } else {
            player.setVideoSurface(output)
        }
    }

    fun resizeSurface(output: Surface, width: Int, height: Int) {
        if (surface === output && player is CompositionPlayer &&
            (width != surfaceSize.width || height != surfaceSize.height)
        ) {
            setSurface(
                output = output,
                width = width,
                height = height
            )
        }
    }

    fun clearSurface(output: Surface) {
        if (surface !== output) return
        _surface.value = null
        player.clearVideoSurface(output)
    }

    suspend fun filterFrame(size: Int): Bitmap? {
        val surface = surface ?: return null
        val ratio = ratio
        return withContext(defaultDispatcher) {
            if (!surface.isValid) return@withContext null
            val preview = createBitmap(size, size)
            val result = suspendCancellableCoroutine<Int> { continuation ->
                try {
                    PixelCopy.request(
                        surface,
                        preview,
                        { continuation.resume(it) },
                        Handler(Looper.getMainLooper())
                    )
                } catch (_: IllegalArgumentException) {
                    continuation.resume(PixelCopy.ERROR_SOURCE_INVALID)
                }
            }
            if (result != PixelCopy.SUCCESS) return@withContext null

            val width = (size * ratio).roundToInt().coerceIn(1, size)
            val height = (size / ratio).roundToInt().coerceIn(1, size)
            Bitmap.createBitmap(preview, (size - width) / 2, (size - height) / 2, width, height)
        }
    }

    private fun releasePlayer() {
        player.removeListener(this)
        surface?.let(player::clearVideoSurface)
        player.release()
    }

    fun release() {
        releasePlayer()
        _surface.value = null
        multiVideoComposition = null
        clearReverse()
    }

    override fun onRenderedFirstFrame() {
        _loading.value = false
        val rendered = scrubSeekMs ?: return
        scrubSeekMs = null
        if (rendered != positionMs) seek(positionMs)
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (player is ExoPlayer && videoSize.width > 0 && videoSize.height > 0) {
            _ratio.floatValue = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        _playing.value = playWhenReady
        if (!playWhenReady) previewEndMs = null
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        _ready.value = playbackState == Player.STATE_READY
        val player = player
        if (playbackState == Player.STATE_ENDED) {
            val preview = previewEndMs != null
            player.pause()
            if (preview) position.longValue = durationMs - 1 else seek(0)
        } else if (playbackState == Player.STATE_READY && player is CompositionPlayer) {
            _ratio.floatValue = compositionRatio
            redraw()
        }
    }

    fun refreshMultiVideo() {
        if (!playing && pendingPreview == null) seek(positionMs)
    }

    fun redraw() {
        val player = player
        if (player is CompositionPlayer && !multiVideo && !scrubbing && surface != null &&
            !player.playWhenReady && player.playbackState == Player.STATE_READY
        ) {
            player.experimentalRedrawLastFrame()
        }
    }

    override fun onPlayerError(error: PlaybackException) = onError(error)

    fun onError(error: Throwable) {
        scrubSeekMs = null
        pause()
        _loading.value = false
        showVideoPlaybackError(error)
    }

    override fun onTracksChanged(tracks: Tracks) {
        selectTracks()
    }

    fun selectTracks() {
        val track = when (val params = component.params) {
            is VideoParams.ExtractAudio -> params.track
            is VideoParams.Silence -> params.track
            else -> return
        }
        val group = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
            .getOrNull(track) ?: return
        val selection = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
            .build()
        if (selection != player.trackSelectionParameters) player.trackSelectionParameters =
            selection
    }

    fun setScrubbing(enabled: Boolean) {
        if (enabled) player.pause()
        when (val player = player) {
            is ExoPlayer -> player.isScrubbingModeEnabled = enabled
            is CompositionPlayer -> {
                scrubbing = enabled
                if (enabled) return
                val requested = scrubSeekMs
                scrubSeekMs = null
                if (multiVideo || requested != null && requested != positionMs) seek(positionMs)
                else redraw()
            }
        }
    }

    fun preview(range: LongRange, waitForComposition: Boolean = false) {
        if (waitForComposition || pendingPreview != null) {
            pause()
            pendingPreview = range
        } else {
            seek(range.first)
            playUntil(range.last)
        }
    }

    fun cancelPreview() {
        pendingPreview = null
        if (previewEndMs != null) pause()
    }

    fun pause() {
        pendingPreview = null
        previewEndMs = null
        player.pause()
    }

    private fun playUntil(endMs: Long) {
        previewEndMs = endMs
        if (surface != null) player.play()
    }

    fun seek(timeMs: Long) {
        pendingPreview = null
        previewEndMs = null
        position.longValue = timeMs.coerceIn(0, durationMs - 1)
        if (multiVideo != component.params.multiVideo || scrubSeekMs != null) return
        if (multiVideo) {
            if (!scrubbing) multiVideoComposition?.let(::setComposition)
        } else {
            if (scrubbing) scrubSeekMs = positionMs
            player.seekTo(positionMs)
        }
    }

    fun toggle() {
        pendingPreview = null
        previewEndMs = null
        when {
            player.playWhenReady -> {
                player.pause()
                position.longValue = currentPosition
                component.selectFrame(positionMs)
            }

            component.params is VideoParams.Reverse && reversed == null -> _rendering.value = true
            else -> {
                if (player.playerError != null) {
                    _loading.value = true
                    player.prepare()
                }
                if (player.playbackState == Player.STATE_ENDED ||
                    positionMs > component.params.previewStartMs(
                        info = info,
                        positionMs = positionMs,
                        durationMs = durationMs
                    )
                ) {
                    seek(0)
                }
                updateTime(positionMs)
                player.play()
            }
        }
    }

    private val currentPosition: Long
        get() = player.currentPosition

    fun updateTime(timeMs: Long = currentPosition) {
        if (timeMs >= (previewEndMs ?: Long.MAX_VALUE)) player.pause()
        val params = component.params
        val range = params.range
        if (params is VideoParams.Speed) {
            val speed = params.speedAt(timeMs)
            val pitch = if (params.keepPitch) 1f else speed
            if (player.playbackParameters.speed != speed || player.playbackParameters.pitch != pitch) {
                player.playbackParameters = PlaybackParameters(speed, pitch)
            }
        } else if (params is VideoParams.Merge && multiVideo && playing) {
            params.timeline.videoStartBetween(
                previousMs = positionMs,
                timeMs = timeMs
            )?.let { start ->
                position.longValue = start
                multiVideoComposition?.let(::setComposition)
                return
            }
        } else if (params is VideoParams.Cut) {
            val intervals = trimRanges
            val index = intervals.binarySearch {
                when {
                    it.startMs > timeMs -> 1
                    it.endMs in 1..timeMs -> -1
                    else -> 0
                }
            }
            if (index < 0 && intervals.isNotEmpty()) {
                val next = intervals.getOrNull(-index - 1)
                if (next == null) player.pause()
                seek(next?.startMs ?: intervals.first().startMs)
                return
            }
        } else if (range != null && !params.usesPlaybackPosition) {
            val end = range.endMs
            if (timeMs < range.startMs || timeMs >= end - 1) {
                if (timeMs >= end - 1 && playing) player.pause()
                seek(range.startMs)
                return
            }
        }
        position.longValue = timeMs
    }

    suspend fun renderReverse(uri: Uri, params: VideoParams.Reverse, onProgress: (Float) -> Unit) {
        if (!rendering || renderJob != null) return
        renderJob = currentCoroutineContext().job
        var output: File? = null
        try {
            component.videoManager.export(
                inputs = listOf(uri.toString()),
                info = info,
                params = params,
                imageInfo = component.imageInfo,
                filename = component.createFilename(),
                onProgress = onProgress,
                onOutput = { output = it }
            )
            val file = output ?: return
            val rendered = component.videoManager.inspect(
                uri = file.toUri().toString(),
                animation = false
            )
            _loading.value = true
            player.setMediaItem(MediaItem.fromUri(file.toUri()))
            player.prepare()
            player.play()
            _renderedDurationMs.longValue = rendered.durationMs
            _reversed.value = file
            output = null
        } finally {
            output?.let(component.videoManager::releasePreview)
            renderJob = null
            _rendering.value = false
        }
    }

    fun cancelRender() {
        val job = renderJob
        if (job == null) _rendering.value = false else job.cancel()
    }

    fun clearReverse() {
        cancelRender()
        reversed?.let(component.videoManager::releasePreview)
        _reversed.value = null
        _renderedDurationMs.longValue = 0L
    }
}

internal fun Composition.previewRatio(params: VideoParams, info: VideoInfo): Float {
    val [width, height] = when (params) {
        is VideoParams.Sequence -> params.outputSize(info)
        is VideoParams.DualCrop -> params.layout(info).size
        is VideoParams.Framing -> params.outputSize(info)
        is VideoParams.AudioToVideo -> params.outputSize(info)
        is VideoParams.Overlay -> info.width to info.height
        else -> {
            val effects = sequences.first().editedMediaItems.first().effects.videoEffects
            val size = effects.fold(Size(info.width, info.height)) { size, effect ->
                if (effect is GlMatrixTransformation) effect.configure(size.width, size.height)
                else size
            }
            size.width to size.height
        }
    }
    return width.toFloat() / height
}

internal fun showVideoPlaybackError(error: Throwable) {
    when ((error as? PlaybackException)?.errorCode) {
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> AppToastHost.showFailureToast(
            R.string.video_unsupported
        )

        else -> AppToastHost.showFailureToast(error)
    }
}