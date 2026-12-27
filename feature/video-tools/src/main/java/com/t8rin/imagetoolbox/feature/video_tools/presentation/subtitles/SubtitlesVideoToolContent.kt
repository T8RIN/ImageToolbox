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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.subtitles

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AlignVerticalCenter
import com.t8rin.imagetoolbox.core.resources.icons.BackgroundColor
import com.t8rin.imagetoolbox.core.resources.icons.BorderColor
import com.t8rin.imagetoolbox.core.resources.icons.BorderStyle
import com.t8rin.imagetoolbox.core.resources.icons.ClosedCaptionAdd
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.TextFields
import com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerOutline
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiFont
import com.t8rin.imagetoolbox.core.ui.theme.inverseByLuma
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.FontSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.OffsetSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.subtitles.screenLogic.SubtitlesVideoToolComponent
import kotlin.math.roundToInt

@Composable
fun SubtitlesVideoToolContent(
    component: SubtitlesVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val picker = rememberFilePicker(onSuccess = component::selectSubtitles)
            Column {
                PreferenceItem(
                    title = stringResource(R.string.video_pick_subtitles),
                    subtitle = component.filename ?: "SRT, VTT, SSA, ASS",
                    startIcon = Icons.Outlined.ClosedCaptionAdd,
                    endIcon = Icons.Rounded.MiniEdit,
                    onClick = picker::pickFile,
                    shape = ShapeDefaults.extraLarge,
                    modifier = Modifier.fillMaxWidth()
                )
                AnimatedVideoControls(visible = params.file != null) {
                    OffsetSelector(
                        value = params.offsetMs,
                        range = -info.durationMs.toInt()..info.durationMs.toInt(),
                        onChange = { component.updateParams(params.copy(offsetMs = it)) }
                    )
                    FontSelector(
                        value = params.font.toUiFont(),
                        onValueChange = { component.updateParams(params.copy(font = it.type)) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = ShapeDefaults.extraLarge
                    )
                    VideoIntSlider(
                        title = stringResource(R.string.font_size),
                        icon = Icons.Rounded.TextFields,
                        value = (params.size * 100).roundToInt(),
                        range = 1..30,
                        suffix = "%",
                        onChange = { component.updateParams(params.copy(size = it / 100f)) }
                    )
                    VideoIntSlider(
                        title = stringResource(R.string.video_y_position),
                        icon = Icons.Rounded.AlignVerticalCenter,
                        value = (params.y * 100).roundToInt(),
                        range = 0..100,
                        suffix = "%",
                        onChange = { component.updateParams(params.copy(y = it / 100f)) }
                    )
                    ColorRowSelector(
                        value = Color(params.color),
                        onValueChange = { component.updateParams(params.copy(color = it.toArgb())) },
                        title = stringResource(R.string.text_color),
                        modifier = Modifier.container(shape = ShapeDefaults.extraLarge)
                    )
                    Column {
                        VideoSwitch(
                            title = stringResource(R.string.add_outline),
                            subtitle = stringResource(R.string.add_outline_sub),
                            icon = Icons.Rounded.BorderStyle,
                            checked = params.outline != null,
                            onChange = { enabled ->
                                val outline = if (enabled) {
                                    MarkupLayerOutline(
                                        color = Color(params.color).inverseByLuma().toArgb(),
                                        width = 4f
                                    )
                                } else null
                                component.updateParams(params.copy(outline = outline))
                            }
                        )
                        AnimatedContent(
                            targetState = params.outline,
                            contentKey = { it != null },
                            modifier = Modifier.fillMaxWidth()
                        ) { outline ->
                            if (outline == null) return@AnimatedContent
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ColorRowSelector(
                                    value = Color(outline.color),
                                    onValueChange = {
                                        component.updateParams(
                                            params.copy(outline = outline.copy(color = it.toArgb()))
                                        )
                                    },
                                    title = stringResource(R.string.outline_color),
                                    icon = Icons.Outlined.BorderColor,
                                    modifier = Modifier.container(ShapeDefaults.top)
                                )
                                VideoIntSlider(
                                    value = outline.width.roundToInt(),
                                    title = stringResource(R.string.outline_size),
                                    range = 1..20,
                                    suffix = "%",
                                    shape = ShapeDefaults.bottom,
                                    onChange = {
                                        component.updateParams(
                                            params.copy(outline = outline.copy(width = it.toFloat()))
                                        )
                                    }
                                )
                            }
                        }
                    }
                    ColorRowSelector(
                        value = Color(params.background),
                        icon = Icons.Outlined.BackgroundColor,
                        onValueChange = { component.updateParams(params.copy(background = it.toArgb())) },
                        modifier = Modifier.container(shape = ShapeDefaults.extraLarge)
                    )
                }
            }
        }
    )
}