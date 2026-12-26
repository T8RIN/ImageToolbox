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

import android.net.Uri
import android.view.Surface
import androidx.annotation.OptIn
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPlaylist
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.contains
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.exportSettings
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.frameSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.range
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import java.io.File

internal class VideoPlayback(
    player: Player,
    private val component: BaseVideoToolComponent<*>,
    private val position: MutableLongState,
    private val info: VideoInfo,
    private val multiVideo: Boolean
) : Player.Listener {
    private val _player = mutableStateOf(player)
    val player by _player

    val positionMs: Long
        get() = position.longValue.coerceAtMost(durationMs - 1)
    val playlist by derivedStateOf {
        val settings = component.params
        if (settings is VideoParams.Merge && settings.clips.isNotEmpty()) {
            VideoPlaylist(settings.clips.map { it.durationMs })
        } else null
    }

    private val _loading = mutableStateOf(true)
    val loading by _loading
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
            val size = settings.frameSize(component.videoManager.capabilities, info) ?: return ratio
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
        val trim = component.params as? VideoParams.Trim
        if (trim != null && component.canSave) trim.ranges(durationMs) else emptyList()
    }

    private var compositionRatio = ratio
    private var multiVideoComposition: Composition? = null
    private var scrubbing = false
    private var renderJob: Job? = null
    private var surface: Surface? = null
    private var surfaceSize = Size.ZERO

    fun setComposition(composition: Composition) {
        val effects = composition.sequences.first().editedMediaItems.first().effects.videoEffects
        val size = effects.fold(Size(info.width, info.height)) { size, effect ->
            if (effect is GlMatrixTransformation) effect.configure(size.width, size.height)
            else size
        }
        val [width, height] = when (val params = component.params) {
            is VideoParams.Sequence -> params.outputSize(info)
            is VideoParams.AudioToVideo -> params.outputSize(info)
            else -> size.width to size.height
        }
        compositionRatio = width.toFloat() / height
        val player = if (multiVideoComposition != null) {
            replaceCompositionPlayer()
        } else player as CompositionPlayer
        if (multiVideo) multiVideoComposition = composition
        player.setComposition(composition, positionMs)
        player.prepare()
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
        surface = output
        val player = player
        if (player is CompositionPlayer) {
            surfaceSize = Size(width, height)
            player.setVideoSurface(output, surfaceSize)
            if (!loading && !player.playWhenReady && player.playbackState == Player.STATE_READY) {
                if (multiVideo) seek(positionMs) else player.experimentalRedrawLastFrame()
            }
        } else {
            player.setVideoSurface(output)
        }
    }

    fun resizeSurface(output: Surface, width: Int, height: Int) {
        if (surface === output && player is CompositionPlayer &&
            (width != surfaceSize.width || height != surfaceSize.height)
        ) {
            setSurface(output, width, height)
        }
    }

    fun clearSurface(output: Surface) {
        if (surface !== output) return
        surface = null
        player.clearVideoSurface(output)
    }

    private fun releasePlayer() {
        player.removeListener(this)
        surface?.let(player::clearVideoSurface)
        player.release()
    }

    fun release() {
        releasePlayer()
        surface = null
        multiVideoComposition = null
        clearReverse()
    }

    override fun onRenderedFirstFrame() {
        _loading.value = false
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (player is ExoPlayer && videoSize.width > 0 && videoSize.height > 0) {
            _ratio.floatValue = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        _playing.value = playWhenReady
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        val player = player
        if (playbackState == Player.STATE_ENDED) {
            player.pause()
            seek(0)
        } else if (playbackState == Player.STATE_READY && player is CompositionPlayer) {
            _ratio.floatValue = compositionRatio
            redraw()
        }
    }

    fun redraw() {
        val player = player
        if (player is CompositionPlayer && !multiVideo && surface != null &&
            !player.playWhenReady && player.playbackState == Player.STATE_READY
        ) {
            player.experimentalRedrawLastFrame()
        }
    }

    override fun onPlayerError(error: PlaybackException) = onError(error)

    fun onError(error: Throwable) {
        player.pause()
        _loading.value = false
        when ((error as? PlaybackException)?.errorCode) {
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> AppToastHost.showFailureToast(
                R.string.video_unsupported
            )

            else -> AppToastHost.showFailureToast(error)
        }
    }

    override fun onTracksChanged(tracks: Tracks) {
        selectAudioTrack()
    }

    fun selectAudioTrack() {
        val params = component.params as? VideoParams.ExtractAudio ?: return
        val group = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
            .getOrNull(params.track) ?: return
        if (!group.isSelected) {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                .build()
        }
    }

    fun setScrubbing(enabled: Boolean) {
        if (enabled) player.pause()
        when (val player = player) {
            is ExoPlayer -> player.isScrubbingModeEnabled = enabled
            is CompositionPlayer -> if (multiVideo) {
                scrubbing = enabled
                if (!enabled) seek(positionMs)
            } else player.isScrubbingModeEnabled = enabled
        }
    }

    fun seek(timeMs: Long) {
        position.longValue = timeMs.coerceIn(0, durationMs - 1)
        if (scrubbing) return
        if (multiVideo) multiVideoComposition?.let(::setComposition)
        else player.seekTo(positionMs)
    }

    fun toggle() {
        when {
            player.playWhenReady -> {
                player.pause()
                position.longValue = currentPosition
            }

            component.params is VideoParams.Reverse && reversed == null -> _rendering.value = true
            else -> {
                if (player.playerError != null) {
                    _loading.value = true
                    player.prepare()
                }
                updateTime(positionMs)
                player.play()
            }
        }
    }

    private val currentPosition: Long
        get() = player.currentPosition

    fun updateTime(timeMs: Long = currentPosition) {
        val params = component.params
        val range = params.range
        if (params is VideoParams.Speed) {
            val speed = params.speedAt(timeMs)
            val pitch = if (params.keepPitch) 1f else speed
            if (player.playbackParameters.speed != speed || player.playbackParameters.pitch != pitch) {
                player.playbackParameters = PlaybackParameters(speed, pitch)
            }
        } else if (range != null && params !is VideoParams.Watermark && params !is VideoParams.Blur) {
            val end = range.endMs
            if (params is VideoParams.Trim) {
                val intervals = trimRanges
                if (intervals.none { timeMs in it }) {
                    val next = intervals.firstOrNull { it.startMs > timeMs }
                    if (next == null) player.pause()
                    seek(next?.startMs ?: intervals.firstOrNull()?.startMs ?: 0L)
                    return
                }
            } else if (timeMs < range.startMs || timeMs >= end - 1) {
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
            val rendered = component.videoManager.inspect(file.toUri().toString(), false)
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