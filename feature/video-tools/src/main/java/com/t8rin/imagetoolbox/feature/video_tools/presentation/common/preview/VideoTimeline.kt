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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Pause
import com.t8rin.imagetoolbox.core.resources.icons.PlayArrow
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.value.ValueDialog
import com.t8rin.imagetoolbox.core.ui.widget.value.ValueText
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFrameMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.frameDurationMs
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.gaps
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.range
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.selection
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.sourcePosition
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
internal fun VideoTimeline(
    component: BaseVideoToolComponent<*>,
    playback: VideoPlayback?,
    showPlayback: Boolean
) {
    val info = component.info ?: return
    val params = component.params
    val editRange = params.range != null
    if (!showPlayback && !editRange) return
    val duration = playback?.durationMs ?: info.durationMs
    val range = params.range ?: (params as? VideoParams.Images)?.range?.resolve(info)
    val minimum = info.frameDurationMs.toLong().coerceAtMost(duration)
    val start = range?.startMs ?: 0L
    val end = range?.endMs ?: duration

    fun changeBoundary(isStart: Boolean, time: Long) {
        val current = component.params.range ?: return
        val from = if (isStart) time.coerceIn(0, current.endMs - minimum) else current.startMs
        val to = if (isStart) current.endMs else time.coerceIn(from + minimum, duration)
        component.updateRange(
            VideoRange(
                startMs = from,
                endMs = if (to == duration) 0L else to
            )
        )
        playback?.player?.pause()
        playback?.seek(if (isStart) from else to - minimum)
    }

    Column(
        modifier = Modifier.container(
            shape = ShapeDefaults.extraLarge,
            resultPadding = 12.dp
        )
    ) {
        if (showPlayback) {
            PlaybackControls(
                component = component,
                playback = playback
            )
            VideoFramesStrip(
                component = component,
                playback = playback,
                start = start,
                end = end,
                onBoundaryChange = if (editRange) ::changeBoundary else null
            )
        }
        AnimatedVideoControls(visible = editRange) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoTimeValue(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.start),
                    time = start,
                    range = 0L..end - minimum,
                    onChange = {
                        changeBoundary(
                            isStart = true,
                            time = it
                        )
                    }
                )
                VideoTimeValue(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.end),
                    time = end,
                    range = start + minimum..duration,
                    onChange = {
                        changeBoundary(
                            isStart = false,
                            time = it
                        )
                    }
                )
            }
        }
    }
}

@Composable
internal fun PlaybackControls(
    component: BaseVideoToolComponent<*>,
    playback: VideoPlayback?
) {
    val params = component.params
    val duration = playback?.durationMs ?: component.info?.durationMs ?: return

    fun playbackTime(timeMs: Long): String {
        if (params !is VideoParams.Speed || params.variable) return timeMs.videoTime()
        return (timeMs / params.speed.toDouble()).roundToLong().videoTime()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EnhancedIconButton(
            onClick = { playback?.toggle() },
            enabled = playback != null && (params !is VideoParams.Trim || component.canSave),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            forceMinimumInteractiveComponentSize = false
        ) {
            Icon(if (playback?.playing == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
        }
        val timeModifier = Modifier
            .weight(1f)
            .heightIn(min = 40.dp)
            .container(
                shape = ShapeDefaults.circle,
                color = MaterialTheme.colorScheme.surface
            )
            .wrapContentHeight()
        Text(
            text = playbackTime(playback?.positionMs ?: 0L),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = timeModifier
        )
        Text(
            text = playbackTime(duration),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = timeModifier
        )
    }
}

@Composable
private fun VideoTimeValue(
    title: String,
    time: Long,
    range: LongRange,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ValueText(
        modifier = modifier,
        value = time,
        customText = "$title · ${time.videoTime()}",
        animateValue = false,
        onClick = { expanded = true }
    )
    ValueDialog(
        title = "$title (ms)",
        valueRange = range.first.toFloat()..range.last.toFloat(),
        valueState = time.toString(),
        expanded = expanded,
        onDismiss = { expanded = false },
        onValueUpdate = { onChange(it.roundToLong()) },
        valueTransformation = Float::roundToLong
    )
}

@Composable
private fun VideoFramesStrip(
    component: BaseVideoToolComponent<*>,
    playback: VideoPlayback?,
    start: Long,
    end: Long,
    onBoundaryChange: ((Boolean, Long) -> Unit)?
) {
    val stripModifier = Modifier
        .height(56.dp)
        .fillMaxWidth()
        .clip(ShapeDefaults.extraSmall)
    if (playback == null) {
        Box(stripModifier.shimmer(true))
        return
    }

    val info = component.info ?: return
    val params = component.params
    val playlist = playback.playlist
    val starts = playlist?.starts
    val inputs = if (starts != null) component.uris else {
        remember(playback.reversed, component.selectedUri) {
            listOfNotNull(playback.reversed?.toUri() ?: component.selectedUri)
        }
    }
    val duration = playback.durationMs
    val freeze = params as? VideoParams.Freeze
    val sequence = params as? VideoParams.Sequence
    val analysis = (params as? VideoParams.AudioTimeline)?.analysis
    val frames = remember(inputs) { mutableStateMapOf<Int, ImageBitmap?>() }
    val count = 10
    LaunchedEffect(playback, inputs, duration, starts, freeze?.positionMs) {
        if (params is VideoParams.AudioTimeline) return@LaunchedEffect
        if (playback.loading) {
            snapshotFlow { !playback.loading || (playback.ready && playback.surface == null) }.first { it }
        }
        if (frames.isNotEmpty() && sequence != null) delay(150)
        val samples = List(count) { index ->
            val time = duration * index / count
            playlist?.positionAt(time) ?: (0 to (freeze?.sourcePosition(time) ?: time))
        }
        samples.indices.groupBy { samples[it].first }.forEach { [clip, indices] ->
            runSuspendCatching {
                component.frames(
                    uri = inputs[clip],
                    positions = indices.map { samples[it].second },
                    width = 192,
                    onFrame = { index, bitmap ->
                        frames[indices[index]] = bitmap.asImageBitmap()
                    }
                )
            }.onFailure {
                indices.forEach { index -> if (index !in frames) frames[index] = null }
                AppToastHost.showFailureToast(it)
            }
        }
    }
    val points = remember(params, duration, inputs) {
        when (params) {
            is VideoParams.Split -> params.ranges(info).drop(1).map { it.startMs }
            is VideoParams.MotionPhotoCreator -> listOf(params.positionMs)
            is VideoParams.Images -> if (params.mode == VideoFrameMode.Selected) params.positions else emptyList()
            else -> starts.orEmpty().drop(1)
        }
    }
    val shadedRanges = remember(params, duration) {
        if (params is VideoParams.Trim) {
            val selected = params.selection(duration)
            if (params.remove) selected else selected.gaps(duration)
        } else (params as? VideoParams.Silence)?.cuts
    }
    val color = MaterialTheme.colorScheme.primaryFixed
    val grip = MaterialTheme.colorScheme.onPrimaryFixed
    val handles = onBoundaryChange != null
    val handleSize = 22.dp
    val handleWidth by animateDpAsState(if (handles) handleSize else 0.dp)
    val currentStart by rememberUpdatedState(start)
    val currentEnd by rememberUpdatedState(end)
    val changeBoundary by rememberUpdatedState(onBoundaryChange)

    fun seek(fraction: Float) {
        playback.player.pause()
        playback.seek((duration * fraction.coerceIn(0f, 1f)).roundToLong())
    }

    Box(
        modifier = stripModifier
            .pointerInput(playback, duration, handles) {
                detectTapGestures {
                    val inset = handleWidth.toPx()
                    seek((it.x - inset) / (size.width - 2 * inset))
                    component.selectFrame(playback.positionMs)
                }
            }
            .pointerInput(playback, duration, handles) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val inset = handleWidth.toPx()
                    val width = size.width - 2 * inset
                    val from = currentStart
                    val to = currentEnd
                    val left = abs(down.position.x - (inset / 2 + width * from / duration))
                    val right = abs(down.position.x - (inset * 1.5f + width * to / duration))
                    val draggingHandle = handles && minOf(left, right) <= handleSize.toPx()
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                    } ?: return@awaitEachGesture
                    val isStart = left < right || left == right && drag.position.x < down.position.x

                    fun move(x: Float) {
                        if (draggingHandle) {
                            val delta = ((x - down.position.x) * duration / width).roundToLong()
                            changeBoundary?.invoke(isStart, (if (isStart) from else to) + delta)
                        } else seek((x - inset) / width)
                    }
                    playback.setScrubbing(true)
                    try {
                        move(drag.position.x)
                        horizontalDrag(drag.id) {
                            it.consume()
                            move(it.position.x)
                        }
                    } finally {
                        playback.setScrubbing(false)
                    }
                    if (!draggingHandle) component.selectFrame(playback.positionMs)
                }
            }
            .drawWithContent {
                drawContent()
                val inset = handleWidth.toPx()
                val scale = handleWidth / handleSize
                val width = size.width - 2 * inset
                fun x(time: Long) = inset + width * time / duration
                fun shade(from: Long, to: Long) {
                    val alpha = when {
                        analysis != null -> 0.75f
                        params.range != null && !handles -> 0.6f
                        else -> 0.6f * scale
                    }
                    drawRect(
                        color = grip.copy(alpha = alpha),
                        topLeft = Offset(
                            x = x(from),
                            y = 0f
                        ),
                        size = Size(x(to) - x(from), size.height)
                    )
                }

                fun mark(time: Long, color: Color, width: Float) {
                    drawLine(
                        color,
                        Offset(
                            x = x(time),
                            y = 0f
                        ),
                        Offset(
                            x = x(time),
                            y = size.height
                        ),
                        width
                    )
                }
                if (shadedRanges != null) {
                    shadedRanges.forEach {
                        shade(
                            from = it.startMs,
                            to = it.endMs.takeIf { time -> time > 0 } ?: duration
                        )
                    }
                } else {
                    shade(
                        from = 0,
                        to = start
                    )
                    shade(
                        from = end,
                        to = duration
                    )
                }
                points.forEach {
                    mark(
                        time = it,
                        color = color,
                        width = 2.dp.toPx()
                    )
                }
                val position = playback.positionMs
                val cursor = x(position)
                val outline = 2.dp.toPx()
                if (inset == 0f || minOf(abs(cursor - x(start)), abs(cursor - x(end))) > outline) {
                    mark(
                        time = position,
                        color = grip,
                        width = outline * 2
                    )
                    mark(
                        time = position,
                        color = color,
                        width = outline
                    )
                }
                if (inset > 0f) {
                    val left = x(start)
                    val right = x(end)
                    val border = outline * scale
                    val edge = Size(right - left, border)
                    drawRect(
                        color,
                        Offset(
                            x = left,
                            y = 0f
                        ),
                        edge
                    )
                    drawRect(
                        color,
                        Offset(
                            x = left,
                            y = size.height - border
                        ),
                        edge
                    )

                    fun handle(x: Float, isStart: Boolean) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(
                                x = x,
                                y = 0f
                            ),
                            size = Size(inset, size.height),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRect(
                            color = color,
                            topLeft = Offset(
                                x = if (isStart) x + inset / 2 else x,
                                y = 0f
                            ),
                            size = Size(inset / 2, size.height)
                        )
                        val centerX = x + inset / 2
                        drawLine(
                            color = grip,
                            start = Offset(
                                x = centerX,
                                y = center.y - 9.dp.toPx()
                            ),
                            end = Offset(
                                x = centerX,
                                y = center.y + 9.dp.toPx()
                            ),
                            strokeWidth = 3.dp.toPx() * scale,
                            cap = StrokeCap.Round
                        )
                    }
                    handle(
                        x = left - inset,
                        isStart = true
                    )
                    handle(
                        x = right,
                        isStart = false
                    )
                }
            }
    ) {
        if (analysis != null) {
            val background = MaterialTheme.colorScheme.primaryContainer
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val bars = (size.width / 3.dp.toPx()).toInt().coerceAtLeast(1)
                        val spacing = size.width / bars
                        val heights = FloatArray(bars) { i ->
                            val value = analysis.peak(
                                start = i.toFloat() / bars,
                                end = (i + 1f) / bars
                            )
                            size.height * 0.42f * value.coerceAtLeast(0.025f)
                        }
                        onDrawBehind {
                            drawRect(background)
                            heights.forEachIndexed { index, height ->
                                val x = spacing * (index + 0.5f)
                                drawLine(
                                    color = color,
                                    start = Offset(
                                        x = x,
                                        y = center.y - height
                                    ),
                                    end = Offset(
                                        x = x,
                                        y = center.y + height
                                    ),
                                    strokeWidth = spacing * 0.65f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
            )
            return@Box
        }
        if (frames.isEmpty()) {
            Box(Modifier.matchParentSize().shimmer(true))
            return@Box
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = handleWidth)
                .clip(ShapeDefaults.extraSmall),
            horizontalArrangement = Arrangement.Absolute.Left
        ) {
            repeat(count) { index ->
                val frame = frames[index]
                val modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                if (frame == null) {
                    Box(modifier.shimmer(index !in frames))
                } else {
                    Picture(
                        model = frame,
                        modifier = modifier,
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}