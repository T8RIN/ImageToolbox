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

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.OptionalImageSelector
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
            val uri = component.selectedUri?.takeIf { params.cover == null }
            val frame by produceState<Bitmap?>(
                initialValue = null,
                key1 = uri,
                key2 = params.positionMs
            ) {
                value = null
                if (uri == null) return@produceState
                runSuspendCatching {
                    component.frames(
                        uri = uri,
                        positions = listOf(params.positionMs),
                        width = 240,
                        onFrame = { _, image -> value = image }
                    )
                }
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