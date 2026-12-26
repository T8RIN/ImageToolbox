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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.metadata

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.domain.utils.roundTo
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.metadata.components.MetadataEditor
import com.t8rin.imagetoolbox.feature.video_tools.presentation.metadata.screenLogic.MetadataVideoToolComponent

@Composable
fun MetadataVideoToolContent(
    component: MetadataVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val details = buildList {
                add("${info.width} × ${info.height}")
                add(info.durationMs.videoTime())
                if (info.fps > 0f) add("${info.fps.roundTo(2)} " + stringResource(R.string.fps))
                if (info.codec.isNotBlank()) add(info.codec.substringAfter('/').uppercase())
                if (info.bitrate > 0) add("${info.bitrate} kbps")
                if (info.videoProfile.isNotBlank()) add(info.videoProfile)
                if (info.colorSpace.isNotBlank()) add(info.colorSpace)
                if (info.isHdr) add("HDR")
                info.audioTracks.forEachIndexed { index, label ->
                    add(
                        listOf(label, info.audioDetails[index]).filter(String::isNotBlank)
                            .joinToString(" · ")
                    )
                }
                addAll(info.textTracks)
            }
            InfoContainer(
                text = details.joinToString(" · "),
                modifier = Modifier.fillMaxWidth()
            )
            MetadataEditor(
                value = component.params,
                onValueChange = component::updateParams
            )
        }
    )
}