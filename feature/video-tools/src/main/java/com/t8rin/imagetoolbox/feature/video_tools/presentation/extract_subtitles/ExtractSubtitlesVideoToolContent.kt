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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.extract_subtitles

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ClosedCaptionAdd
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.extract_subtitles.screenLogic.ExtractSubtitlesVideoToolComponent

@Composable
fun ExtractSubtitlesVideoToolContent(
    component: ExtractSubtitlesVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val tracks = info.textTracks
            if (tracks.isEmpty()) {
                InfoContainer(text = stringResource(R.string.video_no_subtitles))
                return@BaseVideoToolContent
            }
            if (tracks.size > 1) {
                DataSelector(
                    value = params.track,
                    entries = tracks.indices.toList(),
                    spanCount = if (tracks.size < 8) 1 else 2,
                    shape = ShapeDefaults.extraLarge,
                    title = stringResource(R.string.video_subtitle_track),
                    titleIcon = Icons.Outlined.ClosedCaptionAdd,
                    itemContentText = { "${it + 1} · ${tracks[it]}" },
                    onValueChange = { component.updateParams(params.copy(track = it)) }
                )
            }
            EnhancedButtonGroup(
                items = listOf("SRT", "WebVTT"),
                selectedIndex = if (params.webVtt) 1 else 0,
                onIndexChange = { component.updateParams(params.copy(webVtt = it == 1)) },
                isScrollable = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .container(ShapeDefaults.extraLarge)
            )
        }
    )
}