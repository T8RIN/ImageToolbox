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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.metadata.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Album
import com.t8rin.imagetoolbox.core.resources.icons.CalendarMonth
import com.t8rin.imagetoolbox.core.resources.icons.Category
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.Description
import com.t8rin.imagetoolbox.core.resources.icons.Person
import com.t8rin.imagetoolbox.core.resources.icons.Title
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch

@Composable
internal fun MetadataEditor(
    value: VideoParams.Metadata,
    onValueChange: (VideoParams.Metadata) -> Unit
) {
    Column {
        VideoSwitch(
            checked = value.clear,
            title = stringResource(R.string.svgo_remove_metadata),
            subtitle = stringResource(R.string.video_remove_metadata_sub),
            icon = Icons.Outlined.Delete,
            onChange = { onValueChange(value.copy(clear = it)) }
        )
        AnimatedVideoControls(visible = !value.clear) {
            Column(
                modifier = Modifier.container(
                    shape = ShapeDefaults.extraLarge,
                    resultPadding = 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoundedTextField(
                    value = value.title,
                    onValueChange = { onValueChange(value.copy(title = it)) },
                    label = stringResource(R.string.title),
                    startIcon = Icons.Rounded.Title
                )
                RoundedTextField(
                    value = value.artist,
                    onValueChange = { onValueChange(value.copy(artist = it)) },
                    label = stringResource(R.string.video_artist),
                    startIcon = Icons.Outlined.Person
                )
                RoundedTextField(
                    value = value.album,
                    onValueChange = { onValueChange(value.copy(album = it)) },
                    label = stringResource(R.string.video_album),
                    startIcon = Icons.Outlined.Album
                )
                RoundedTextField(
                    value = value.genre,
                    onValueChange = { onValueChange(value.copy(genre = it)) },
                    label = stringResource(R.string.video_genre),
                    startIcon = Icons.Outlined.Category
                )
                RoundedTextField(
                    value = value.year,
                    onValueChange = { onValueChange(value.copy(year = it)) },
                    label = stringResource(R.string.video_year),
                    startIcon = Icons.Outlined.CalendarMonth
                )
                RoundedTextField(
                    value = value.comment,
                    onValueChange = { onValueChange(value.copy(comment = it)) },
                    label = stringResource(R.string.video_comment),
                    startIcon = Icons.Outlined.Description,
                    singleLine = false
                )
            }
        }
    }
}