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

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.Extension
import com.t8rin.imagetoolbox.core.ui.theme.surfaceBackground
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBottomSheetDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.drawHorizontalStroke
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterTemplateEditor(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback?,
    previewImage: ImageModel?,
    onPreviewChange: (Uri) -> Unit,
    onAddFilter: () -> Unit,
    onReorder: (() -> Unit)?
) {
    val templates by component.addFiltersSheetComponent.templatesFlow.collectAsStateWithLifecycle()
    val creating = component.creatingTemplate
    val originalName = component.editingTemplateName
    val filters = component.templateFilters
    var name by rememberSaveable(creating, originalName) {
        mutableStateOf(
            originalName ?: filters.firstOrNull()?.let {
                getString(it.title)
            }.orEmpty()
        )
    }
    val trimmedName = name.trim()
    val duplicate = trimmedName != originalName && templates.any { it.name == trimmedName }
    var showExit by remember(creating) { mutableStateOf(false) }
    val position = remember(creating) {
        playback?.positionMs?.takeIf { creating && !playback.playing }
    }
    val dismiss = {
        component.closeTemplate()
        if (playback != null && position != null) {
            playback.pause()
            playback.seek(position)
        }
    }
    val navigateBack = {
        if (filters.isNotEmpty()) showExit = true else dismiss()
    }

    EnhancedModalBottomSheet(
        visible = creating,
        onDismiss = { if (!it) navigateBack() },
        cancelable = false,
        enableBackHandler = filters.isEmpty(),
        title = {
            TitleItem(
                text = stringResource(R.string.create_template),
                icon = Icons.Outlined.Extension
            )
        },
        confirmButton = {
            EnhancedButton(
                enabled = component.canSaveTemplate && name.isNotBlank() && !duplicate,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { component.saveTemplate(name) }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawHorizontalStroke(autoElevation = 3.dp)
                    .zIndex(Float.MAX_VALUE)
                    .surfaceBackground(EnhancedBottomSheetDefaults.barContainerColor)
                    .padding(8.dp)
            ) {
                EnhancedIconButton(onClick = navigateBack) {
                    Icon(Icons.Rounded.ArrowBack, null)
                }
            }
        }
    ) {
        BackHandler(
            enabled = creating && filters.isNotEmpty(),
            onBack = navigateBack
        )
        VideoFilterPreviewContent(
            component = component,
            playback = playback.takeIf { creating },
            previewImage = previewImage,
            isTemplateEditor = true,
            modifier = Modifier.padding(vertical = 16.dp)
        ) {
            if (previewImage != null) {
                ImageSelector(
                    value = previewImage.data,
                    onValueChange = onPreviewChange,
                    subtitle = stringResource(R.string.select_template_preview),
                    shape = ShapeDefaults.default,
                    color = Color.Unspecified
                )
            }
            RoundedTextField(
                modifier = Modifier.container(
                    shape = MaterialTheme.shapes.large,
                    resultPadding = 8.dp
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                value = name,
                label = stringResource(R.string.template_name),
                isError = duplicate,
                supportingTextVisible = duplicate,
                supportingText = { Text(stringResource(R.string.video_filter_duplicate_template)) },
                onValueChange = { name = it.filterNot(Char::isISOControl) }
            )
            FilterControls(
                component = component,
                playback = playback,
                filters = filters,
                onAddFilter = onAddFilter,
                onReorder = onReorder
            )
        }
    }
    ExitWithoutSavingDialog(
        onExit = dismiss,
        onDismiss = { showExit = false },
        visible = showExit,
        placeAboveAll = true
    )
}