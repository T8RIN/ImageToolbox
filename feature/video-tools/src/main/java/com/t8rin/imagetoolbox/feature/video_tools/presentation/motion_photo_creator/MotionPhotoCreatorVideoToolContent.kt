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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.motion_photo_creator

import android.media.MediaMetadataRetriever
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.video.videoFrameMillis
import coil3.video.videoFrameOption
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.OptionalImageSelector
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.motion_photo_creator.screenLogic.MotionPhotoCreatorVideoToolComponent

@Composable
fun MotionPhotoCreatorVideoToolContent(
    component: MotionPhotoCreatorVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            val uri = component.selectedUri?.let(component::editingUri)
            val frame = remember(uri, params.positionMs) {
                ImageRequest.Builder(appContext)
                    .data(uri)
                    .videoFrameMillis(params.positionMs)
                    .videoFrameOption(MediaMetadataRetriever.OPTION_CLOSEST)
                    .crossfade(false)
                    .build()
            }

            OptionalImageSelector(
                value = params.cover?.toUri(),
                onValueChange = component::chooseCover,
                title = stringResource(R.string.video_motion_cover),
                subtitle = params.positionMs.videoTime(),
                defaultImage = frame
            )
        }
    )
}