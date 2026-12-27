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

package com.t8rin.imagetoolbox.feature.video_tools.data.export

import android.graphics.Matrix
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItemSequence
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoTransition
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs

internal suspend fun VideoParams.Merge.merge(
    inputs: List<Uri>,
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)?
): Composition.Builder {
    val [width, height] = outputSize(info)
    val playlist = requireNotNull(timeline.playlist)
    val laneCount = if (multiVideo) 2 else 1
    val sequences = List(laneCount) { lane ->
        val indices = lane..clips.lastIndex step laneCount
        val tracks = buildSet {
            add(C.TRACK_TYPE_VIDEO)
            if (!mute && indices.any { clips[it].hasAudio }) add(C.TRACK_TYPE_AUDIO)
        }
        val sequence = EditedMediaItemSequence.Builder(tracks)
        var end = 0L
        for (index in indices) {
            currentCoroutineContext().ensureActive()
            val start = playlist.starts[index]
            if (start > end) sequence.addVideoGap(
                durationMs = start - end,
                width = width,
                height = height
            )
            val clip = clips[index]
            val duration = timeline.clipDuration(index)
            val motion = if (clip.info.isImage && (preview != null || zoom != 0)) {
                SlideZoom(
                    startMs = start,
                    durationMs = duration,
                    getZoom = {
                        (preview?.invoke()?.params as? VideoParams.Merge)?.zoom ?: zoom
                    }
                )
            } else null
            sequence.addItem(
                clip.item(
                    uri = inputs[index],
                    size = presentation(
                        width = width,
                        height = height,
                        crop = crop
                    ),
                    fps = fps,
                    lengthMs = duration,
                    fade = timeline.fade(index),
                    effect = motion
                )
            )
            end = start + duration
        }
        if (end < durationMs) sequence.addVideoGap(
            durationMs = durationMs - end,
            width = width,
            height = height
        )
        sequence.build()
    }
    val composition = sequences.withSoundtrack(
        soundtrack = soundtrack,
        durationMs = durationMs
    )
    if (!multiVideo) return composition

    val visible = StaticOverlaySettings.Builder().build()
    val hidden = StaticOverlaySettings.Builder().setAlphaScale(0f).build()
    val canvas = CanvasSettings(
        size = Size(width, height),
        settings = { lane, timeUs ->
            val [index, time] = playlist.positionAt(timeUs / 1000)
            val entering = lane == index % 2
            val transition = timeline.cuts.getOrNull(index - 1)
            if (transition == null || time >= transition.durationMs) {
                if (entering) visible else hidden
            } else {
                val t = time.toFloat() / transition.durationMs
                val progress = if (transition.smooth) t * t * (3 - 2 * t) else t
                transition.type.placement(
                    front = lane == 0,
                    entering = entering,
                    progress = progress
                )
            }
        }
    )
    return composition.setVideoCompositorSettings(canvas)
}

private fun VideoTransition.Type.placement(
    front: Boolean,
    entering: Boolean,
    progress: Float
): StaticOverlaySettings {
    val settings = StaticOverlaySettings.Builder()
    val distance = if (entering) 1f - progress else -progress
    val opacity = if (entering) progress else 1f - progress
    when (this) {
        VideoTransition.Type.None -> if (!entering) settings.setAlphaScale(0f)
        VideoTransition.Type.Crossfade -> if (front) settings.setAlphaScale(opacity)
        VideoTransition.Type.PushLeft -> settings.setBackgroundFrameAnchor(distance, 0f)
            .setOverlayFrameAnchor(-distance, 0f)

        VideoTransition.Type.PushUp -> settings.setBackgroundFrameAnchor(0f, -distance)
            .setOverlayFrameAnchor(0f, distance)

        VideoTransition.Type.SlideLeft -> if (front) {
            settings.setBackgroundFrameAnchor(distance, 0f).setOverlayFrameAnchor(-distance, 0f)
        }

        VideoTransition.Type.SlideUp -> if (front) {
            settings.setBackgroundFrameAnchor(0f, -distance).setOverlayFrameAnchor(0f, distance)
        }

        VideoTransition.Type.Zoom -> if (front) {
            val scale = 1f - 0.35f * distance
            settings.setScale(scale, scale).setAlphaScale(opacity)
        }

        VideoTransition.Type.Spin -> if (front) {
            val scale = 0.25f + 0.75f * opacity
            settings.setScale(scale, scale)
                .setRotationDegrees(distance * 180f)
                .setAlphaScale(opacity)
        }

        VideoTransition.Type.FadeBlack -> settings.setAlphaScale(
            (opacity * 2f - 1f).coerceAtLeast(
                0f
            )
        )
    }
    return settings.build()
}

private class SlideZoom(
    private val startMs: Long,
    private val durationMs: Long,
    private val getZoom: () -> Int
) : MatrixTransformation {

    private val matrix = Matrix()

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val zoom = getZoom()
        val position = (presentationTimeUs / 1000 - startMs).coerceIn(0, durationMs)
        val fraction = position.toFloat() / durationMs
        val progress = if (zoom > 0) fraction else 1f - fraction
        val scale = 1f + abs(zoom) / 100f * progress * progress * (3 - 2 * progress)
        return matrix.apply { setScale(scale, scale) }
    }
}