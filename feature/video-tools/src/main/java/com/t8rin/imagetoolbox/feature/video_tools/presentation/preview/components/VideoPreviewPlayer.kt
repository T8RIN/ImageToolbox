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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.components

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.AndroidEmbeddedExternalSurface
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Pause
import com.t8rin.imagetoolbox.core.resources.icons.PlayArrow
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageViewerError
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.sliders.M3Slider
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.createVideoPlayer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.showVideoPlaybackError
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

internal interface VideoPreviewPlayer {
    val playing: Boolean
    val size: IntegerSize?

    @Composable
    fun Content(uri: Uri, modifier: Modifier)

    @Composable
    fun PlayButton()

    @Composable
    fun Timeline()

    fun pause()

    companion object {
        @Composable
        fun remember(): VideoPreviewPlayer {
            val position = rememberSaveable { mutableLongStateOf(0L) }
            val preview = remember { VideoPreviewPlayerImpl(position) }
            LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { preview.pause() }
            DisposableEffect(preview) {
                onDispose { preview.release() }
            }
            return preview
        }
    }
}

private class VideoPreviewPlayerImpl(
    position: MutableLongState
) : VideoPreviewPlayer, Player.Listener {

    private var player by mutableStateOf<ExoPlayer?>(null)
    private var videoSize by mutableStateOf<VideoSize?>(null)
    private var loading by mutableStateOf(true)
    private var failed by mutableStateOf(false)
    private val _playing = mutableStateOf(false)
    override val playing by _playing
    private var duration by mutableLongStateOf(0L)
    private var position by position

    override val size: IntegerSize?
        get() = videoSize?.let { IntegerSize(it.width, it.height) }

    @Composable
    override fun Content(uri: Uri, modifier: Modifier) {
        LaunchedEffect(uri) {
            loading = true
            videoSize = null
            failed = false
            if (player != null) position = 0
            duration = 0
            runSuspendCatching {
                val active = player ?: createVideoPlayer().also {
                    player = it
                    it.addListener(this@VideoPreviewPlayerImpl)
                }
                active.pause()
                active.setMediaItem(MediaItem.fromUri(uri), position)
                active.prepare()
            }.onFailure(::onError)
        }

        Box(modifier, contentAlignment = Alignment.Center) {
            if (failed) {
                ImageViewerError()
                return@Box
            }
            val ratio = videoSize?.let { it.width * it.pixelWidthHeightRatio / it.height } ?: 1f
            player?.let { active ->
                AndroidEmbeddedExternalSurface(
                    modifier = Modifier.aspectRatio(ratio),
                    isOpaque = false
                ) {
                    onSurface { surface, _, _ ->
                        active.setVideoSurface(surface)
                        surface.onDestroyed { active.clearVideoSurface(this) }
                    }
                }
            }
            Spacer(
                Modifier
                    .aspectRatio(ratio)
                    .shimmer(loading)
            )
        }
    }

    @Composable
    override fun PlayButton() {
        val active = player ?: return
        if (failed || loading) return

        EnhancedIconButton(
            modifier = Modifier.size(64.dp),
            onClick = {
                if (playing) pause()
                else {
                    if (active.playbackState == Player.STATE_ENDED) active.seekTo(0)
                    active.play()
                }
            },
            containerColor = Color.Black.copy(alpha = 0.5f),
            contentColor = Color.White,
            enableAutoShadowAndBorder = false
        ) {
            AnimatedContent(playing) {
                Icon(
                    imageVector = if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }

    @Composable
    override fun Timeline() {
        val active = player
        var seeking by remember(active, duration) { mutableStateOf(false) }
        LaunchedEffect(active, playing, seeking) {
            if (active == null || seeking) return@LaunchedEffect
            position = active.currentPosition
            while (playing && isActive) {
                delay(33)
                position = active.currentPosition
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .padding(start = 16.dp)
                .heightIn(min = 50.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AutoSizeText(
                text = "${position.videoTime(false)} / ${duration.videoTime(false)}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
            M3Slider(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 32.dp),
                value = position.toFloat() / duration.coerceAtLeast(1L),
                valueRange = 0f..1f,
                onValueChange = {
                    seeking = true
                    position = (it * duration).toLong()
                },
                onValueChangeFinished = {
                    active?.seekTo(position)
                    seeking = false
                },
                enabled = duration > 0 && !failed,
                steps = 0,
                drawContainer = false,
                interactionSource = remember { MutableInteractionSource() },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(0.3f)
                )
            )
        }
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (videoSize.height > 0 && videoSize.width > 0) {
            this.videoSize = videoSize
        }
    }

    override fun onRenderedFirstFrame() {
        loading = false
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        val active = player ?: return
        duration = active.duration.coerceAtLeast(0L)
        if (playbackState == Player.STATE_ENDED) pause()
        if (playbackState == Player.STATE_READY && !active.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO)) {
            pause()
            failed = true
            AppToastHost.showFailureToast(R.string.video_unsupported)
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        _playing.value = playWhenReady
    }

    override fun onPlayerError(error: PlaybackException) = onError(error)

    private fun onError(error: Throwable) {
        pause()
        failed = true
        showVideoPlaybackError(error)
    }

    override fun pause() {
        player?.let {
            it.pause()
            position = it.currentPosition
        }
    }

    fun release() {
        player?.removeListener(this)
        player?.release()
    }
}