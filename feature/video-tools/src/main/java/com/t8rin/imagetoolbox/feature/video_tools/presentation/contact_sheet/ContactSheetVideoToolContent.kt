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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.contact_sheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AccessTime
import com.t8rin.imagetoolbox.core.resources.icons.TableRows
import com.t8rin.imagetoolbox.core.resources.icons.ViewColumn
import com.t8rin.imagetoolbox.core.ui.utils.animation.animate
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.image.SimplePicture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.FrameImageFormat
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.FrameWidth
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.presentation.contact_sheet.components.rememberContactSheet
import com.t8rin.imagetoolbox.feature.video_tools.presentation.contact_sheet.screenLogic.ContactSheetVideoToolComponent

@Composable
fun ContactSheetVideoToolContent(
    component: ContactSheetVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        videoPreview = { _, playback ->
            val sheet = rememberContactSheet(component)
            AnimatedContent(
                targetState = sheet.takeUnless { playback.playing },
                contentKey = { it != null },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                contentAlignment = Alignment.Center
            ) { preview ->
                if (preview == null) {
                    VideoPreview(playback = playback)
                } else {
                    SimplePicture(
                        bitmap = preview,
                        modifier = Modifier.aspectRatio(preview.safeAspectRatio.animate())
                    )
                }
            }
        },
        controls = { _, _ ->
            val params = component.params
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VideoIntSlider(
                    value = params.columns,
                    title = stringResource(R.string.columns_count),
                    icon = Icons.Outlined.ViewColumn,
                    range = 1..8,
                    steps = 6,
                    shape = ShapeDefaults.top,
                    onChange = { component.updateParams(params.copy(columns = it)) }
                )
                VideoIntSlider(
                    value = params.rows,
                    title = stringResource(R.string.rows_count),
                    icon = Icons.Outlined.TableRows,
                    range = 1..10,
                    steps = 8,
                    shape = ShapeDefaults.center,
                    onChange = { component.updateParams(params.copy(rows = it)) }
                )
                VideoIntSlider(
                    value = params.margin,
                    title = stringResource(R.string.margin),
                    range = 0..32,
                    shape = ShapeDefaults.center,
                    onChange = { component.updateParams(params.copy(margin = it)) }
                )
                VideoIntSlider(
                    value = params.spacing,
                    title = stringResource(R.string.spacing),
                    range = 0..32,
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(spacing = it)) }
                )
            }
            FrameWidth(
                width = params.width,
                onChange = { component.updateParams(params.copy(width = it)) }
            )
            VideoSwitch(
                title = stringResource(R.string.video_timestamps),
                subtitle = stringResource(R.string.video_timestamps_sub),
                icon = Icons.Outlined.AccessTime,
                checked = params.timestamps,
                onChange = { component.updateParams(params.copy(timestamps = it)) }
            )
            ColorRowSelector(
                value = Color(params.background),
                onValueChange = { component.updateParams(params.copy(background = it.toArgb())) },
                modifier = Modifier.container(shape = ShapeDefaults.extraLarge)
            )
            FrameImageFormat(
                info = component.imageInfo,
                onChange = component::updateImageInfo
            )
        }
    )
}