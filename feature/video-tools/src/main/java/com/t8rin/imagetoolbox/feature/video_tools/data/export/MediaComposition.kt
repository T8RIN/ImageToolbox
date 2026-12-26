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
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.soundEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.AnimatedSticker
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPlaylist
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs
import kotlin.math.roundToInt

internal suspend fun VideoParams.mediaComposition(
    inputs: List<Uri>,
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)? = null
): Composition {
    val builder = when (this) {
        is VideoParams.Overlay -> overlay(inputs.first(), info)
        is VideoParams.Collage -> collage(inputs, info)
        is VideoParams.Freeze -> freeze(inputs.first(), info)
        is VideoParams.AudioToVideo -> {
            val [width, height] = outputSize(info)
            val uri = inputs.first()
            val cover = VideoClip(info, uri.toString(), durationMs)
                .item(uri, presentation(width, height), fps)
            listOf(cover).sequence(false).withSoundtrack(soundtrack, durationMs)
        }

        is VideoParams.Merge -> {
            val [width, height] = outputSize(info)
            val items = inputs.mapIndexed { index, uri ->
                currentCoroutineContext().ensureActive()
                clips[index].item(uri, presentation(width, height, crop), fps)
            }
            val audio = !mute && clips.any { it.hasAudio }
            val composition = items.sequence(audio).withSoundtrack(soundtrack, durationMs)
            if ((preview != null || zoom != 0) && clips.any { it.info.isImage }) {
                val motion = SlideZoom(clips) {
                    (preview?.invoke()?.params as? VideoParams.Merge)?.zoom ?: zoom
                }
                composition.setEffects(Effects(emptyList(), listOf(motion)))
            }
            composition
        }

        else -> error("Unsupported composition: $this")
    }
    if (info.isHdr || this is VideoParams.Sequence && clips.any { it.info.isHdr } ||
        this is VideoParams.Overlay && this.info?.isHdr == true
    ) {
        builder.setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
    }
    return builder.build()
}

private suspend fun EditedMediaItemSequence.withSoundtrack(
    soundtrack: VideoParams.ReplaceAudio,
    durationMs: Long
): Composition.Builder {
    val audio = soundtrack.audio?.toUri() ?: return Composition.Builder(this)
    return Composition.Builder(this, replacementAudio(audio, soundtrack, durationMs))
}

private fun Uri.imageItem(durationMs: Long, fps: Int, mimeType: String): EditedMediaItem.Builder {
    val item = MediaItem.Builder()
        .setUri(this)
        .setMimeType(mimeType.takeIf { it.isNotEmpty() })
        .setImageDurationMs(durationMs)
        .build()
    return EditedMediaItem.Builder(item)
        .setDurationUs(durationMs * 1000)
        .setFrameRate(fps)
}

private fun presentation(width: Int, height: Int, crop: Boolean = false) =
    Presentation.createForWidthAndHeight(
        width,
        height,
        if (crop) Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP else Presentation.LAYOUT_SCALE_TO_FIT
    )

private fun VideoClip.item(
    uri: Uri,
    size: Presentation,
    fps: Int,
    lengthMs: Long = durationMs
): EditedMediaItem {
    val builder = if (info.isImage) {
        uri.imageItem(lengthMs, fps.takeIf { it > 0 } ?: 30, info.codec)
    } else {
        uri.item(info.durationMs, endMs = lengthMs.takeIf { it < info.durationMs })
    }
    val video = buildList {
        if (info.isFlipped) {
            val horizontal = info.rotation % 180 == 0
            val flip = ScaleAndRotateTransformation.Builder()
                .setScale(if (horizontal) -1f else 1f, if (horizontal) 1f else -1f)
                .build()
            add(flip)
        }
        add(size)
        if (!info.isImage && fps > 0 && (info.fps == 0f || info.fps > fps)) {
            add(FrameDropEffect.createDefaultFrameDropEffect(fps.toFloat()))
        }
    }
    return builder.setEffects(Effects(soundEffects(volume, pitch = 0), video)).build()
}

private fun VideoParams.Freeze.freeze(uri: Uri, info: VideoInfo): Composition.Builder {
    val still = image?.toUri()
    val items = buildList {
        if (still == null) {
            add(uri.item(info.durationMs).build())
        } else {
            if (positionMs > 0) add(uri.item(info.durationMs, endMs = positionMs).build())
            val fps = info.fps.takeIf { it >= 1f }?.roundToInt() ?: 30
            add(still.imageItem(durationMs, fps, MimeTypes.IMAGE_PNG).build())
            if (positionMs < info.durationMs) {
                add(uri.item(info.durationMs, startUs = positionMs * 1000).build())
            }
        }
    }
    return Composition.Builder(items.sequence(info.audioTracks.isNotEmpty()))
}

private fun VideoParams.Collage.collage(
    inputs: List<Uri>,
    info: VideoInfo
): Composition.Builder {
    val [width, height] = outputSize(info)
    val cols = columns.coerceIn(1, inputs.size)
    val rows = (inputs.size + cols - 1) / cols
    val cellWidth = (width.toFloat() / cols).roundToInt().coerceAtLeast(1)
    val cellHeight = (height.toFloat() / rows).roundToInt().coerceAtLeast(1)
    val duration = durationMs
    val sequences = inputs.mapIndexed { index, uri ->
        val clip = clips[index]
        val size = presentation(cellWidth, cellHeight, crop)
        listOf(clip.item(uri, size, fps, duration)).sequence(!mute && clip.hasAudio)
    }
    if (!multiVideo) return Composition.Builder(sequences)

    val tiles = List(inputs.size) { index ->
        val row = index / cols
        val rowSize = minOf(cols, inputs.size - row * cols)
        StaticOverlaySettings.Builder()
            .setBackgroundFrameAnchor(
                (2f * (index % cols) + 1 - rowSize) / cols,
                1 - (2f * row + 1) / rows
            )
            .setScale(width.toFloat() / (cols * cellWidth), height.toFloat() / (rows * cellHeight))
            .build()
    }
    return Composition.Builder(sequences)
        .setVideoCompositorSettings(CanvasSettings(Size(width, height)) { id, _ -> tiles[id] })
}

private suspend fun VideoParams.Overlay.overlay(uri: Uri, main: VideoInfo): Composition.Builder {
    val audio = main.audioTracks.isNotEmpty() && originalVolume > 0f
    val base = uri.item(main.durationMs).setVolume(originalVolume).build()
    val background = listOf(base).sequence(audio)
    val source = info ?: return Composition.Builder(background)
    val input = video?.toUri() ?: return Composition.Builder(background)
    val start = startMs.coerceIn(0, main.durationMs - 1)
    val remaining = main.durationMs - start
    val maximum = if (animation) remaining else minOf(source.durationMs, remaining)
    val length = durationMs.takeIf { it in 1..maximum } ?: maximum
    val end = start + length
    if (animation) {
        val sticker = AnimatedSticker.create(input, source, start, end) { width, height ->
            placement(main, width, height)
        }
        val effects =
            Effects(soundEffects(originalVolume, 0), listOf(OverlayEffect(listOf(sticker))))
        val item = uri.item(main.durationMs).setEffects(effects).build()
        return Composition.Builder(listOf(item).sequence(audio))
    }
    val tracks = buildSet {
        add(C.TRACK_TYPE_VIDEO)
        if (volume > 0f && source.audioTracks.isNotEmpty()) add(C.TRACK_TYPE_AUDIO)
    }
    val overlay = EditedMediaItemSequence.Builder(tracks).apply {
        if (start > 0) addGap(start * 1000)
        addItem(
            input.item(source.durationMs, endMs = length.takeIf { it < source.durationMs })
                .setVolume(volume)
                .build()
        )
        if (end < main.durationMs) addGap((main.durationMs - end) * 1000)
    }.build()

    val visible = placement(main, source.width, source.height)
    val hidden = StaticOverlaySettings.Builder().setAlphaScale(0f).build()
    val normal = StaticOverlaySettings.Builder().build()
    val settings = CanvasSettings(Size(main.width, main.height)) { id, timeUs ->
        when {
            id != 0 -> normal
            timeUs / 1000 in start until end -> visible
            else -> hidden
        }
    }
    return Composition.Builder(overlay, background).setVideoCompositorSettings(settings)
}

private fun VideoParams.Overlay.placement(
    main: VideoInfo,
    width: Int,
    height: Int
): StaticOverlaySettings {
    val factor = minOf(main.width.toFloat() / width, main.height.toFloat() / height) * scale / 100
    return StaticOverlaySettings.Builder()
        .setScale(factor, factor)
        .setAlphaScale(opacity / 100f)
        .setBackgroundFrameAnchor(
            (1 - factor * width / main.width) * x / 100,
            (1 - factor * height / main.height) * y / 100
        )
        .build()
}

private class SlideZoom(
    private val clips: List<VideoClip>,
    private val getZoom: () -> Int
) : MatrixTransformation {

    private val matrix = Matrix()
    private val playlist = VideoPlaylist(clips.map { it.durationMs })

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val [index, position] = playlist.positionAt(presentationTimeUs / 1000)
        val clip = clips[index]
        if (!clip.info.isImage) return matrix.apply { reset() }
        val zoom = getZoom()
        val fraction = position.toFloat() / clip.durationMs
        val progress = if (zoom > 0) fraction else 1f - fraction
        val scale = 1f + abs(zoom) / 100f * progress * progress * (3 - 2 * progress)
        return matrix.apply { setScale(scale, scale) }
    }
}

private class CanvasSettings(
    private val size: Size,
    private val settings: (Int, Long) -> OverlaySettings
) : VideoCompositorSettings {

    override fun getOutputSize(inputSizes: List<Size>): Size = size

    override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings =
        settings(inputId, presentationTimeUs)
}