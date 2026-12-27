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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.BlurLinear
import com.t8rin.imagetoolbox.core.resources.icons.Eyedropper
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.feature.pick_color.presentation.components.PickColorFromImageSheet
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent
import kotlin.math.roundToInt

@Composable
internal fun ChromaKeyParamsItem(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback?,
    layerId: Long,
    params: VideoFilter.ChromaKey
) {
    val onChange = { value: VideoFilter.ChromaKey ->
        component.updateChromaKey(
            layerId = layerId,
            value = value
        )
    }
    val onKeyChange = { color: Color -> onChange(params.copy(key = color.toArgb())) }
    Column(modifier = Modifier.padding(8.dp)) {
        ColorRowSelector(
            title = stringResource(R.string.color_to_remove),
            value = Color(params.key),
            onValueChange = onKeyChange,
            allowAlpha = false,
            topEndIcon = {
                if (playback != null) {
                    FrameEyedropper(
                        component = component,
                        playback = playback,
                        keyColor = Color(params.key),
                        onSelect = onKeyChange
                    )
                }
            }
        )
        EnhancedSliderItem(
            value = params.tolerance,
            title = stringResource(R.string.tolerance),
            valueRange = 0f..100f,
            internalStateTransformation = Float::roundToInt,
            valueSuffix = "%",
            icon = Icons.Outlined.Gradient,
            behaveAsContainer = false,
            onValueChange = { onChange(params.copy(tolerance = it.roundToInt())) }
        )
        EnhancedSliderItem(
            value = params.softness,
            title = stringResource(R.string.softness),
            valueRange = 0f..100f,
            internalStateTransformation = Float::roundToInt,
            valueSuffix = "%",
            icon = Icons.Outlined.BlurLinear,
            behaveAsContainer = false,
            onValueChange = { onChange(params.copy(softness = it.roundToInt())) }
        )
        EnhancedSliderItem(
            value = params.spill,
            title = stringResource(R.string.video_chroma_spill),
            valueRange = 0f..100f,
            internalStateTransformation = Float::roundToInt,
            valueSuffix = "%",
            icon = Icons.Outlined.AutoFixHigh,
            behaveAsContainer = false,
            onValueChange = { onChange(params.copy(spill = it.roundToInt())) }
        )
        ChromaBackground(
            params = params,
            allowMedia = component.params.layers.none { it.id != layerId && it.chromaKey?.background != null },
            onChange = onChange,
            onSelect = {
                component.selectBackground(
                    layerId = layerId,
                    uri = it
                )
            }
        )
    }
}

@Composable
private fun FrameEyedropper(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback,
    keyColor: Color,
    onSelect: (Color) -> Unit
) {
    val uri = component.selectedUri ?: return
    var position by remember(uri) { mutableStateOf<Long?>(null) }
    var original by remember(uri, position) { mutableStateOf<Bitmap?>(null) }
    var color by remember(position) { mutableStateOf(keyColor) }
    LaunchedEffect(uri, position) {
        val time = position ?: return@LaunchedEffect
        runSuspendCatching {
            original = component.originalFrame(
                uri = uri,
                position = time,
                width = 1280
            )
        }.onFailure {
            position = null
            AppToastHost.showFailureToast(it)
        }
    }
    EnhancedIconButton(
        onClick = {
            playback.player.pause()
            position = playback.positionMs
        }
    ) {
        Icon(Icons.Outlined.Eyedropper, null)
    }
    PickColorFromImageSheet(
        visible = position != null,
        onDismiss = { position = null },
        bitmap = original,
        color = color,
        onColorChange = { color = it },
        onColorSelected = onSelect
    )
}