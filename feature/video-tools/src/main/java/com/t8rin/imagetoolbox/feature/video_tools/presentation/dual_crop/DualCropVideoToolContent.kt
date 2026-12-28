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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BorderBottom
import com.t8rin.imagetoolbox.core.resources.icons.BorderTop
import com.t8rin.imagetoolbox.core.resources.icons.HorizontalSplit
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.SwapVerticalCircle
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.derivative.EnhancedZoomableModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.crops
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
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
                Icon(Icons.Outlined.SwapVerticalCircle, null)
            }
        },
        controls = { _, playback ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CropAreaItem(component, playback, upper = true)
                CropAreaItem(component, playback, upper = false)
                VideoIntSlider(
                    value = params.topHeight,
                    title = stringResource(R.string.video_top_height),
                    range = 30..70,
                    icon = Icons.Rounded.HorizontalSplit,
                    suffix = "%",
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(topHeight = it)) }
                )
            }
        }
    )
}

@Composable
private fun CropAreaItem(
    component: DualCropVideoToolComponent,
    playback: VideoPlayback?,
    upper: Boolean
) {
    val uri = component.selectedUri ?: return
    val info = component.info ?: return
    var position by rememberSaveable(uri) { mutableStateOf<Long?>(null) }
    val title = stringResource(if (upper) R.string.top else R.string.bottom)
    val icon = if (upper) Icons.Rounded.BorderTop else Icons.Rounded.BorderBottom

    PreferenceItem(
        title = title,
        startIcon = icon,
        endIcon = Icons.Rounded.MiniEdit,
        shape = if (upper) ShapeDefaults.top else ShapeDefaults.center,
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
            val [top, bottom] = params.crops(info)
            VideoCropOverlay(
                params = if (upper) top else bottom,
                fixedAspectRatio = true,
                onChange = {
                    component.updateParams(
                        if (upper) params.copy(top = it) else params.copy(bottom = it)
                    )
                }
            )
        }
    }
}