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

import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.soundEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filterEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.AnimatedSticker
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import kotlin.math.roundToInt

internal suspend fun VideoParams.Composition.mediaComposition(
    inputs: List<Uri>,
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)? = null
): Composition {
    val builder = when (this) {
        is VideoParams.Overlay -> overlay(
            uri = inputs.first(),
            main = info
        )

        is VideoParams.Collage -> collage(
            inputs = inputs,
            info = info
        )

        is VideoParams.Merge -> merge(
            inputs = inputs,
            info = info,
            preview = preview
        )

        is VideoParams.Freeze -> freeze(
            uri = inputs.first(),
            info = info
        )
        is VideoParams.AudioToVideo -> {
            val [width, height] = outputSize(info)
            val uri = inputs.first()
            val cover = VideoClip(
                info = info,
                uri = uri.toString(),
                durationMs = durationMs
            )
                .item(
                    uri = uri,
                    size = presentation(
                        width = width,
                        height = height
                    ),
                    fps = fps
                )
            val video = listOf(cover).sequence(false)
            listOf(video).withSoundtrack(
                soundtrack = soundtrack,
                durationMs = durationMs
            )
        }
    }
    if (info.isHdr || hasHdrInput) {
        builder.setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
    }
    return builder.build()
}

internal suspend fun List<EditedMediaItemSequence>.withSoundtrack(
    soundtrack: VideoParams.ReplaceAudio,
    durationMs: Long
): Composition.Builder {
    val audio = soundtrack.audio?.toUri() ?: return Composition.Builder(this)
    return Composition.Builder(
        this + replacementAudio(
            input = audio,
            params = soundtrack,
            durationMs = durationMs
        )
    )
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

internal fun presentation(width: Int, height: Int, crop: Boolean = false) =
    Presentation.createForWidthAndHeight(
        width,
        height,
        if (crop) Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP else Presentation.LAYOUT_SCALE_TO_FIT
    )

internal fun EditedMediaItemSequence.Builder.addVideoGap(
    durationMs: Long,
    width: Int,
    height: Int
) {
    val gap = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_VIDEO))
        .addGap(durationMs * 1000)
        .build()
        .editedMediaItems.single()
    addItem(
        gap.buildUpon()
            .setEffects(
                Effects(
                    emptyList(),
                    listOf(
                        presentation(
                            width = width,
                            height = height
                        )
                    )
                )
            )
            .build()
    )
}

internal fun VideoClip.item(
    uri: Uri,
    size: Presentation,
    fps: Int,
    lengthMs: Long = durationMs,
    fade: VideoFade = VideoFade(),
    effect: Effect? = null
): EditedMediaItem {
    val builder = if (info.isImage) {
        uri.imageItem(
            durationMs = lengthMs,
            fps = fps.takeIf { it > 0 } ?: 30,
            mimeType = info.codec
        )
    } else {
        uri.item(
            durationMs = info.durationMs,
            endMs = lengthMs.takeIf { it < info.durationMs }
        )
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
        if (effect != null) add(effect)
        if (!info.isImage && fps > 0 && (info.fps == 0f || info.fps > fps)) {
            add(FrameDropEffect.createDefaultFrameDropEffect(fps.toFloat()))
        }
    }
    val audio = soundEffects(
        volume = volume,
        pitch = 0,
        fade = fade,
        durationMs = lengthMs
    )
    return builder.setEffects(Effects(audio, video)).build()
}

internal fun VideoParams.Filters.chromaKey(
    uri: Uri,
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)?
): Composition {
    val key = filters[backgroundIndex] as VideoFilter.ChromaKey
    val source = requireNotNull(background)
    val before = filterEffects(
        info = info,
        preview = preview,
        indices = 0..backgroundIndex
    )
    val after = filterEffects(
        info = info,
        preview = preview,
        indices = backgroundIndex + 1..filters.lastIndex
    )
    val item = uri.item(info.durationMs).setEffects(Effects(emptyList(), before)).build()
    val foreground = listOf(item).sequence(info.audioTracks.isNotEmpty())
    val loop = !source.info.isImage && source.durationMs < info.durationMs
    val backdrop = source.item(
        uri = source.uri.toUri(),
        size = presentation(
            width = info.width,
            height = info.height,
            crop = key.value.crop
        ),
        fps = info.fps.roundToInt(),
        lengthMs = if (loop) source.durationMs else info.durationMs
    )
    val behind = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_VIDEO))
        .addItem(backdrop)
        .setIsLooping(loop)
        .build()
    val builder = Composition.Builder(foreground, behind)
        .setEffects(Effects(emptyList(), after))
    if (info.isHdr || source.info.isHdr) {
        builder.setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
    }
    return builder.build()
}

private fun VideoParams.Freeze.freeze(uri: Uri, info: VideoInfo): Composition.Builder {
    val still = image?.toUri()
    val items = buildList {
        if (still == null) {
            add(uri.item(info.durationMs).build())
        } else {
            if (positionMs > 0) add(
                uri.item(
                    durationMs = info.durationMs,
                    endMs = positionMs
                ).build()
            )
            val fps = info.fps.takeIf { it >= 1f }?.roundToInt() ?: 30
            add(
                still.imageItem(
                    durationMs = durationMs,
                    fps = fps,
                    mimeType = MimeTypes.IMAGE_PNG
                ).build()
            )
            if (positionMs < info.durationMs) {
                add(
                    uri.item(
                        durationMs = info.durationMs,
                        startUs = positionMs * 1000
                    ).build()
                )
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
        val size = presentation(
            width = cellWidth,
            height = cellHeight,
            crop = crop
        )
        listOf(
            clip.item(
                uri = uri,
                size = size,
                fps = fps,
                lengthMs = duration
            )
        ).sequence(!mute && clip.hasAudio)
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
        .setVideoCompositorSettings(
            CanvasSettings(
                size = Size(width, height),
                settings = { id, _ -> tiles[id] }
            )
        )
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
        val sticker = AnimatedSticker.create(
            input = input,
            info = source,
            startMs = start,
            endMs = end,
            placement = { width, height ->
                placement(main, width, height)
            }
        )
        val effects =
            Effects(
                soundEffects(
                    volume = originalVolume,
                    pitch = 0
                ),
                listOf(OverlayEffect(listOf(sticker)))
            )
        val item = uri.item(main.durationMs).setEffects(effects).build()
        return Composition.Builder(listOf(item).sequence(audio))
    }
    val tracks = buildSet {
        add(C.TRACK_TYPE_VIDEO)
        if (volume > 0f && source.audioTracks.isNotEmpty()) add(C.TRACK_TYPE_AUDIO)
    }
    val overlay = EditedMediaItemSequence.Builder(tracks).apply {
        if (start > 0) addVideoGap(
            durationMs = start,
            width = source.width,
            height = source.height
        )
        addItem(
            input.item(source.durationMs, endMs = length.takeIf { it < source.durationMs })
                .setVolume(volume)
                .build()
        )
        if (end < main.durationMs) addVideoGap(
            durationMs = main.durationMs - end,
            width = source.width,
            height = source.height
        )
    }.build()

    val visible = placement(main, source.width, source.height)
    val hidden = StaticOverlaySettings.Builder().setAlphaScale(0f).build()
    val normal = StaticOverlaySettings.Builder().build()
    val settings = CanvasSettings(
        size = Size(main.width, main.height),
        settings = { id, timeUs ->
            when {
                id != 0 -> normal
                timeUs / 1000 in start until end -> visible
                else -> hidden
            }
        }
    )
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

internal class CanvasSettings(
    private val size: Size,
    private val settings: (Int, Long) -> OverlaySettings
) : VideoCompositorSettings {

    override fun getOutputSize(inputSizes: List<Size>): Size = size

    override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings =
        settings(inputId, presentationTimeUs)
}