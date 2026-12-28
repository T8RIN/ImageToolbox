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

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.ui.utils.animation.fancySlideTransition
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.FileNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.repair.screenLogic.RepairVideoToolComponent

@Composable
fun RepairVideoToolContent(
    component: RepairVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        showBottomBar = component.inputName != null,
        noDataControls = { onPickFile ->
            val screenWidthPx = LocalScreenSize.current.widthPx
            AnimatedContent(
                targetState = component.inputName,
                transitionSpec = {
                    fancySlideTransition(
                        isForward = targetState != null,
                        screenWidthPx = screenWidthPx
                    )
                }
            ) { inputName ->
                if (inputName == null) {
                    FileNotPickedWidget(onPickFile = onPickFile)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PreferenceItem(
                            title = stringResource(R.string.original),
                            subtitle = inputName,
                            startIcon = Icons.Rounded.FileOpen,
                            endIcon = Icons.Rounded.MiniEdit,
                            onClick = onPickFile,
                            shape = ShapeDefaults.top,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ReferenceVideoPicker(
                            component = component,
                            shape = ShapeDefaults.bottom
                        )
                    }
                }
            }
        },
        controls = { _, _ ->
            ReferenceVideoPicker(
                component = component,
                shape = ShapeDefaults.extraLarge
            )
            InfoContainer(
                text = stringResource(R.string.video_repair_partial),
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
    LoadingDialog(
        visible = component.repairProgress != null,
        progress = { component.repairProgress ?: 0f },
        onCancelLoading = component::cancelRepair,
        isForSaving = false
    )
}

@Composable
private fun ReferenceVideoPicker(
    component: RepairVideoToolComponent,
    shape: Shape
) {
    val picker = rememberFilePicker(
        mimeType = MimeType.Video,
        onSuccess = component::repair
    )
    PreferenceItemOverload(
        title = stringResource(R.string.video_repair_reference),
        subtitle = component.referenceName ?: stringResource(R.string.video_repair_reference_sub),
        startIcon = { Icon(Icons.Outlined.VideoLibrary, null) },
        endIcon = {
            if (component.referenceName != null) {
                EnhancedIconButton(
                    onClick = { component.repair(null) },
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(0.4f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Icon(Icons.Outlined.Delete, null)
                }
            } else Icon(Icons.Rounded.MiniEdit, null)
        },
        onClick = picker::pickFile,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    )
}