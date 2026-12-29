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

import android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
import android.media.MediaFormat
import android.os.Looper
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.compose.foundation.AndroidEmbeddedExternalSurface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.effect.MultipleInputVideoGraph
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.ScrubbingModeParameters
import androidx.media3.exoplayer.mediacodec.MediaCodecAdapter
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.transformer.CompositionPlayer
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.ui.utils.animation.animate
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.toDp
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@MainThread
private suspend fun <P : Player> buildPlayer(create: () -> P): P {
    var player: P? = null
    try {
        return withContext(Dispatchers.Default) {
            create().also { player = it }
        }
    } catch (throwable: Throwable) {
        player?.release()
        throw throwable
    }
}

@MainThread
internal suspend fun createVideoPlayer(): ExoPlayer = buildPlayer {
    ExoPlayer.Builder(appContext, videoRenderers())
        .setLooper(Looper.getMainLooper())
        .setScrubbingModeParameters(
            ScrubbingModeParameters.Builder()
                .setDisabledTrackTypes(setOf(C.TRACK_TYPE_METADATA))
                .build()
        )
        .build()
}

private fun videoRenderers(): DefaultRenderersFactory {
    if (!Util.isRunningOnEmulator()) return DefaultRenderersFactory(appContext)
    return object : DefaultRenderersFactory(appContext) {
        override fun getCodecAdapterFactory(): MediaCodecAdapter.Factory {
            val factory = super.getCodecAdapterFactory()
            return MediaCodecAdapter.Factory { config ->
                if (config.format.sampleMimeType == MimeTypes.VIDEO_AV1 &&
                    ColorInfo.isTransferHdr(config.format.colorInfo)
                ) {
                    config.mediaFormat.setInteger(
                        MediaFormat.KEY_COLOR_FORMAT,
                        COLOR_FormatYUV420Flexible
                    )
                }
                factory.createAdapter(config)
            }
        }
    }.setMediaCodecSelector(MediaCodecSelector.PREFER_SOFTWARE)
        .forceDisableMediaCodecAsynchronousQueueing()
}

internal fun VideoParams.createCompositionPlayer(): CompositionPlayer =
    CompositionPlayer.Builder(appContext)
        .setLooper(Looper.getMainLooper())
        .apply {
            if (multiVideo) setVideoGraphFactory(MultipleInputVideoGraph.Factory())
        }
        .experimentalSetEnableReplayableCache(!multiVideo)
        .build()

@Composable
internal fun rememberVideoPlayback(
    component: BaseVideoToolComponent<*>,
    params: VideoParams
): Result<VideoPlayback>? {
    val info = component.info ?: return null
    val uri = component.selectedUri ?: return null
    if (!info.canPreview || !params.previewReady) return null

    val position = rememberSaveable(uri) { mutableLongStateOf(0L) }
    val clips = if (params is VideoParams.Sequence) {
        if (params.clips.size != component.uris.size) return null
        component.uris
    } else null

    val multiVideo = params.multiVideo
    fun attach(player: Player) = VideoPlayback(
        player = player,
        component = component,
        position = position,
        info = info,
        multiVideo = multiVideo
    ).also(player::addListener)

    val state = remember(uri, clips, params.useComposition) {
        mutableStateOf<Result<VideoPlayback>?>(null)
    }
    DisposableEffect(state) {
        onDispose { state.value?.getOrNull()?.release() }
    }

    if (params.useComposition) {
        val active = state.value?.getOrNull()
        val frame by rememberUpdatedState(
            VideoPreviewFrame(
                params = params,
                pausedPositionMs = if (params.usesPlaybackPosition && active?.playing != true) {
                    active?.positionMs ?: position.longValue
                } else null
            )
        )
        LaunchedEffect(active, multiVideo, params.compositionKey) {
            if (active == null) return@LaunchedEffect
            if (multiVideo) {
                snapshotFlow { frame.params }.drop(1).collectLatest {
                    delay(100)
                    active.refreshMultiVideo()
                }
            } else {
                snapshotFlow { frame }.drop(1).collectLatest { active.redraw() }
            }
        }
        val loading = (clips != null || component.uris.size == 1) && component.isImageLoading
        LaunchedEffect(state, multiVideo, params.compositionKey, loading) {
            if (loading) return@LaunchedEffect
            if (active == null) state.value = null
            else if (active.player.playbackState != Player.STATE_IDLE) delay(150)
            runSuspendCatching {
                val composition = component.videoManager.preview(
                    uris = (clips ?: listOf(uri)).map { component.editingUri(it).toString() },
                    info = info,
                    frame = { frame }
                )
                val playback = active ?: attach(
                    buildPlayer(params::createCompositionPlayer)
                ).also {
                    state.value = Result.success(it)
                }
                playback.setComposition(composition)
            }.onFailure { error ->
                val playback = state.value?.getOrNull()
                if (playback == null) {
                    state.value = Result.failure(error)
                    AppToastHost.showFailureToast(error)
                } else playback.onError(error)
            }
        }
    } else {
        LaunchedEffect(state) {
            state.value = runSuspendCatching {
                attach(createVideoPlayer())
            }.onFailure(AppToastHost::showFailureToast)
        }
    }

    val playback = state.value?.getOrNull() ?: return state.value
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        playback.pause()
        playback.cancelRender()
    }

    LaunchedEffect(playback, component.isSaving) {
        if (component.isSaving) playback.pause()
    }

    val player = playback.player
    if (player is ExoPlayer) {
        LaunchedEffect(player, params as? VideoParams.Reverse) {
            playback.clearReverse()
            player.pause()
            if (params is VideoParams.Reverse) position.longValue = 0L
            val input = if (params is VideoParams.Convert) uri else component.editingUri(uri)
            player.setMediaItem(MediaItem.fromUri(input), playback.positionMs)
            player.prepare()
        }
        val muted = component.isMuted
        LaunchedEffect(player, muted) {
            player.volume = if (muted) 0f else 1f
        }
        LaunchedEffect(player, params) {
            if (params is VideoParams.Speed) playback.updateTime(playback.positionMs)
            playback.selectTracks()
        }
    }

    if (params is VideoParams.Reverse && playback.rendering) {
        var progress by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(playback, params) {
            runSuspendCatching {
                playback.renderReverse(
                    uri = component.editingUri(uri),
                    params = params,
                    onProgress = { progress = it }
                )
            }.onFailure(AppToastHost::showFailureToast)
        }
        LoadingDialog(
            visible = true,
            progress = { progress },
            onCancelLoading = playback::cancelRender,
            isForSaving = false
        )
    }

    LaunchedEffect(playback, playback.playing) {
        while (isActive && playback.playing) {
            if (playback.player.isPlaying) playback.updateTime()
            delay(33)
        }
    }
    return state.value
}

@Composable
internal fun Modifier.videoPreviewContainer(): Modifier = this
    .container()
    .padding(4.dp)
    .clip(MaterialTheme.shapes.medium)

@Composable
internal fun VideoPreview(
    playback: VideoPlayback,
    modifier: Modifier = Modifier
        .videoPreviewContainer()
        .transparencyChecker(),
    aspectRatio: Float = playback.outputRatio,
    overlay: @Composable () -> Unit = {}
) {
    Box(
        modifier = modifier.aspectRatio(aspectRatio.animate()),
        contentAlignment = Alignment.Center
    ) {
        key(playback) {
            VideoSurface(playback = playback)
            Spacer(
                Modifier
                    .matchParentSize()
                    .shimmer(playback.loading)
            )
        }
        overlay()
    }
}

@Composable
private fun VideoSurface(playback: VideoPlayback) {
    val screen = LocalScreenSize.current
    val composition = playback.player is CompositionPlayer
    val ratio = if (composition) 1f else playback.ratio
    val width = minOf(screen.widthPx.toFloat(), screen.heightPx * ratio)
    val surfaceSize = IntSize(
        width.roundToInt().coerceAtLeast(1),
        (width / ratio).roundToInt().coerceAtLeast(1)
    )

    AndroidEmbeddedExternalSurface(
        modifier = if (composition) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val frameHeight = maxOf(size.height, size.width / playback.ratio)
                    val side = maxOf(frameHeight, frameHeight * playback.ratio)
                    scaleX = side / surfaceSize.width
                    scaleY = side / surfaceSize.height
                }
                .wrapContentSize(unbounded = true)
                .size(surfaceSize.width.toDp())
        } else Modifier.aspectRatio(ratio.animate()),
        isOpaque = false,
        surfaceSize = surfaceSize
    ) {
        onSurface { surface, width, height ->
            playback.setSurface(
                output = surface,
                width = width,
                height = height
            )
            surface.onChanged { w, h ->
                playback.resizeSurface(
                    output = this,
                    width = w,
                    height = h
                )
            }
            surface.onDestroyed { playback.clearSurface(this) }
        }
    }
}