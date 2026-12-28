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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.dual_crop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BorderBottom
import com.t8rin.imagetoolbox.core.resources.icons.BorderLeft
import com.t8rin.imagetoolbox.core.resources.icons.BorderRight
import com.t8rin.imagetoolbox.core.resources.icons.BorderTop
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.SwapVerticalCircle
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.derivative.EnhancedZoomableModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.crops
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.crop.components.VideoCropOverlay
import com.t8rin.imagetoolbox.feature.video_tools.presentation.dual_crop.screenLogic.DualCropVideoToolComponent

@Composable
fun DualCropVideoToolContent(
    component: DualCropVideoToolComponent
) {
    val params = component.params
    BaseVideoToolContent(
        component = component,
        extraActions = {
            EnhancedIconButton(
                onClick = {
                    component.info?.let { component.updateParams(params.swapped(it)) }
                }
            ) {
                val rotation by animateFloatAsState(if (params.horizontal) 90f else 0f)
                Icon(
                    imageVector = Icons.Outlined.SwapVerticalCircle,
                    contentDescription = null,
                    modifier = Modifier.rotate(rotation)
                )
            }
        },
        controls = { _, playback ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EnhancedButtonGroup(
                    items = listOf(
                        stringResource(R.string.vertical),
                        stringResource(R.string.horizontal)
                    ),
                    selectedIndex = if (params.horizontal) 1 else 0,
                    onIndexChange = { component.updateParams(params.copy(horizontal = it == 1)) },
                    isScrollable = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .container(ShapeDefaults.top)
                )
                CropAreaItem(
                    component = component,
                    playback = playback,
                    first = true
                )
                CropAreaItem(
                    component = component,
                    playback = playback,
                    first = false
                )
            }
        }
    )
}

@Composable
private fun CropAreaItem(
    component: DualCropVideoToolComponent,
    playback: VideoPlayback?,
    first: Boolean
) {
    val uri = component.selectedUri ?: return
    val info = component.info ?: return
    var position by rememberSaveable(uri) { mutableStateOf<Long?>(null) }
    val horizontal = component.params.horizontal
    val title = stringResource(
        when {
            horizontal -> if (first) R.string.left else R.string.right
            first -> R.string.top
            else -> R.string.bottom
        }
    )
    val icon = when {
        horizontal -> if (first) Icons.Rounded.BorderLeft else Icons.Rounded.BorderRight
        first -> Icons.Rounded.BorderTop
        else -> Icons.Rounded.BorderBottom
    }

    PreferenceItem(
        title = title,
        subtitle = stringResource(
            if (first) R.string.video_dual_crop_first_sub else R.string.video_dual_crop_second_sub
        ),
        startIcon = icon,
        endIcon = Icons.Rounded.MiniEdit,
        shape = if (first) ShapeDefaults.center else ShapeDefaults.bottom,
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            playback?.pause()
            position = playback?.positionMs ?: 0L
        }
    )

    val time = position
    EnhancedZoomableModalBottomSheet(
        visible = time != null,
        onDismiss = { position = null },
        zoomEnabled = false,
        title = { TitleItem(text = title, icon = icon) }
    ) {
        val width = LocalScreenSize.current.widthPx
        val frame = produceState<ImageBitmap?>(null, uri, time) {
            if (time == null) return@produceState
            runSuspendCatching {
                component.frames(
                    uri = uri,
                    positions = listOf(time),
                    width = width,
                    onFrame = { _, image -> value = image.asImageBitmap() }
                )
            }.onFailure {
                position = null
                AppToastHost.showFailureToast(it)
            }
        }.value

        if (frame == null) {
            EnhancedLoadingIndicator()
            return@EnhancedZoomableModalBottomSheet
        }

        Box(Modifier.aspectRatio(frame.safeAspectRatio)) {
            Picture(
                model = frame,
                modifier = Modifier.matchParentSize()
            )
            val params = component.params
            val [start, end] = params.crops(info)
            VideoCropOverlay(
                params = if (first) start else end,
                onChange = {
                    component.updateParams(
                        if (first) params.copy(first = it) else params.copy(second = it)
                    )
                }
            )
        }
    }
}