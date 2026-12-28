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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.repair

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.image.FileNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.repair.screenLogic.RepairVideoToolComponent

@Composable
fun RepairVideoToolContent(
    component: RepairVideoToolComponent
) {
    val picker = rememberFilePicker(
        onSuccess = component::repair
    )
    val controls = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EnhancedButtonGroup(
                items = listOf(
                    stringResource(R.string.auto),
                    stringResource(R.string.video_repair_reference)
                ),
                selectedIndex = if (component.referenceName == null) 0 else 1,
                onIndexChange = {
                    if (it == 0) component.repair(null)
                    else picker.pickFile()
                },
                isScrollable = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .container(ShapeDefaults.extraLarge)
            )
            if (component.referenceName != null) {
                PreferenceItem(
                    title = component.referenceName.orEmpty(),
                    subtitle = stringResource(R.string.video_repair_reference_sub),
                    startIcon = Icons.Outlined.VideoLibrary,
                    endIcon = Icons.Rounded.MiniEdit,
                    onClick = picker::pickFile,
                    shape = ShapeDefaults.extraLarge,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (component.failed || component.info != null) {
                InfoContainer(
                    text = stringResource(
                        when {
                            !component.failed -> R.string.video_repair_partial
                            component.info == null && component.referenceName == null -> R.string.video_repair_reference_sub
                            else -> R.string.video_repair_failed
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
    key(component.selectedUri?.let(component::editingUri)) {
        BaseVideoToolContent(
            component = component,
            noDataControls = { onPickFile ->
                if (component.inputName == null) {
                    FileNotPickedWidget(
                        text = stringResource(R.string.pick_file_to_start),
                        onPickFile = onPickFile
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreferenceItem(
                            title = component.inputName.orEmpty(),
                            subtitle = stringResource(R.string.video_repair_sub),
                            startIcon = Icons.Rounded.FileOpen,
                            endIcon = Icons.Rounded.MiniEdit,
                            onClick = onPickFile,
                            modifier = Modifier.fillMaxWidth()
                        )
                        controls()
                    }
                }
            },
            controls = { _, _ -> controls() }
        )
    }
    LoadingDialog(
        visible = component.repairProgress != null,
        progress = { component.repairProgress ?: 0f },
        onCancelLoading = component::cancelRepair,
        isForSaving = false
    )
}