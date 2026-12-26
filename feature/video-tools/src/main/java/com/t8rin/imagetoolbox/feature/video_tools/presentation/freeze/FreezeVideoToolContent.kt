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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.freeze

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AccessTime
import com.t8rin.imagetoolbox.core.resources.icons.AddCircle
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.PauseCircle
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.freeze.screenLogic.FreezeVideoToolComponent

@Composable
fun FreezeVideoToolContent(
    component: FreezeVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, playback ->
            val params = component.params
            PreferenceItem(
                title = stringResource(R.string.video_freeze_here),
                subtitle = params.image?.let { params.positionMs.videoTime() },
                startIcon = Icons.Outlined.PauseCircle,
                endIcon = if (params.image == null) Icons.Outlined.AddCircle else Icons.Rounded.MiniEdit,
                onClick = { component.freeze(playback?.positionMs ?: 0L) },
                shape = ShapeDefaults.extraLarge,
                modifier = Modifier.fillMaxWidth()
            )
            VideoIntSlider(
                value = params.durationMs.toInt(),
                title = stringResource(R.string.video_freeze_duration),
                range = 100..60_000,
                icon = Icons.Outlined.AccessTime,
                suffix = " ms",
                onChange = { component.updateParams(params.copy(durationMs = it.toLong())) }
            )
        }
    )
}