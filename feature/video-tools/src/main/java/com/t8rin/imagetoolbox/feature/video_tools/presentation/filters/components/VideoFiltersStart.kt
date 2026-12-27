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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Extension
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem

@Composable
internal fun VideoFiltersStart(
    onPickVideo: () -> Unit,
    onManageTemplates: () -> Unit
) {
    val isPortrait by isPortraitOrientationAsState()
    val options = @Composable { modifier: Modifier ->
        PreferenceItem(
            onClick = onPickVideo,
            startIcon = Icons.Rounded.AutoFixHigh,
            title = stringResource(R.string.video_filters),
            subtitle = stringResource(R.string.video_filters_sub),
            modifier = modifier
        )
        PreferenceItem(
            onClick = onManageTemplates,
            startIcon = Icons.Outlined.Extension,
            title = stringResource(R.string.manage_filter_templates),
            subtitle = stringResource(R.string.manage_filter_templates_sub),
            modifier = modifier
        )
    }
    if (isPortrait) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options(Modifier.weight(1f))
        }
    }
}