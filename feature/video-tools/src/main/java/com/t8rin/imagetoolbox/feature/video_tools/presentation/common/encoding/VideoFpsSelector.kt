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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FilterFrames
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider

@Composable
internal fun VideoFpsSelector(
    fps: Int,
    isLimit: Boolean = true,
    onChange: (Int) -> Unit
) {
    VideoIntSlider(
        value = fps,
        title = stringResource(if (isLimit) R.string.video_max_fps else R.string.fps),
        icon = Icons.Outlined.FilterFrames,
        range = (if (isLimit) 0 else 1)..60,
        zeroText = stringResource(R.string.original),
        onChange = onChange
    )
}