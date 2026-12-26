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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector

@Composable
internal fun FrameImageFormat(
    info: ImageInfo,
    onChange: (ImageInfo) -> Unit
) {
    Column {
        ImageFormatSelector(
            value = info.imageFormat,
            forceEnabled = true,
            quality = info.quality,
            onValueChange = { onChange(info.copy(imageFormat = it)) }
        )
        QualitySelector(
            modifier = Modifier.padding(top = 8.dp),
            imageFormat = info.imageFormat,
            quality = info.quality,
            onQualityChange = { onChange(info.copy(quality = it)) }
        )
    }
}