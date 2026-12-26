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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.resize

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.BuiltInImageExportProfile
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Loyalty
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.ui.utils.provider.SafeLocalContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.BuiltInImagePresetItem
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.BuiltInImagePresetTitle
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.icon
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.ui.widget.utils.rememberRetainedLazyListState

@Composable
internal fun VideoSizePresets(
    width: Int,
    height: Int,
    onSelect: (ImageInfo) -> Unit
) {
    val profiles = remember {
        BuiltInImageExportProfile.entries.filter {
            it.platform != BuiltInImageExportProfile.Platform.Web
        }
    }
    val platforms = remember { profiles.groupBy { it.platform } }
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = profiles.find {
        val size = it.profile.imageInfo
        it.id == selectedId && size.width == width && size.height == height
    }

    PreferenceItem(
        title = stringResource(R.string.presets),
        subtitle = selected?.let { "${it.platform.name} · ${stringResource(it.titleRes)}" },
        startIcon = selected?.platform?.icon ?: Icons.Outlined.Loyalty,
        endIcon = Icons.Rounded.MiniEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeDefaults.extraLarge,
        onClick = { showSheet = true }
    )
    EnhancedModalBottomSheet(
        visible = showSheet,
        onDismiss = { showSheet = it },
        title = {
            TitleItem(
                text = stringResource(R.string.presets),
                icon = Icons.Rounded.Loyalty
            )
        },
        confirmButton = {
            EnhancedButton(
                onClick = { showSheet = false },
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(12.dp),
            state = rememberRetainedLazyListState("VIDEO_RESIZE")
        ) {
            platforms.forEach { [platform, profiles] ->
                item(key = platform.name) {
                    BuiltInImagePresetTitle(platform = platform)
                }
                itemsIndexed(profiles, key = { _, item -> item.id }) { index, item ->
                    val size = item.profile.imageInfo
                    BuiltInImagePresetItem(
                        index = index,
                        profilesCount = profiles.size,
                        item = item,
                        subtitle = "${size.width} × ${size.height}",
                        selected = selected?.id == item.id,
                        unselectedColor = SafeLocalContainerColor,
                        onApplyProfile = {
                            selectedId = item.id
                            onSelect(it.imageInfo)
                            showSheet = false
                        }
                    )
                }
            }
        }
    }
}