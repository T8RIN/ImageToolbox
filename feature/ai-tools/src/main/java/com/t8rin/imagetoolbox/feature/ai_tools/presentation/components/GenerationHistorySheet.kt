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

package com.t8rin.imagetoolbox.feature.ai_tools.presentation.components

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.resources.HistoryToggleOff
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.History
import com.t8rin.imagetoolbox.core.resources.icons.Info
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.rememberFilename
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagePager
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.GenerationInfo
import com.t8rin.neural_tools.diffusion.DiffusionModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
internal fun GenerationHistorySheet(
    visible: Boolean,
    onDismiss: (Boolean) -> Unit,
    history: Flow<List<Uri>>,
    saveToHistory: Boolean,
    onSaveToHistoryChange: (Boolean) -> Unit,
    getGenerationInfo: suspend (Uri) -> GenerationInfo?,
    onRestore: suspend (GenerationInfo) -> Boolean,
    onSave: (Uri) -> Unit,
    onDelete: (Uri) -> Unit,
    onShare: (Uri) -> Unit,
    onNavigate: (Screen) -> Unit
) {
    var selectedUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var imageToDelete by rememberSaveable { mutableStateOf<Uri?>(null) }
    var infoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        enableBackHandler = selectedUri == null,
        title = {
            TitleItem(
                text = stringResource(R.string.sd_history),
                icon = Icons.Rounded.History
            )
        },
        confirmButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { onDismiss(false) }
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        val uris by history.collectAsStateWithLifecycle(emptyList())

        PreferenceRowSwitch(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            title = stringResource(R.string.sd_save_history),
            checked = saveToHistory,
            onClick = onSaveToHistoryChange,
            shape = ShapeDefaults.large,
            startIcon = Icons.Outlined.HistoryToggleOff
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSizeNoClip(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = if (uris.isNotEmpty()) 12.dp else 0.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            flingBehavior = enhancedFlingBehavior()
        ) {
            items(
                items = uris,
                key = { it }
            ) { uri ->
                Box(
                    modifier = Modifier
                        .animateItem()
                        .aspectRatio(1f)
                        .clip(ShapeDefaults.default)
                        .hapticsClickable { selectedUri = uri }
                ) {
                    Picture(
                        model = uri,
                        modifier = Modifier.matchParentSize()
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        EnhancedIconButton(
                            onClick = { infoUri = uri },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(32.dp),
                            forceMinimumInteractiveComponentSize = false,
                            shape = ShapeDefaults.smallStart
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        EnhancedIconButton(
                            onClick = { onSave(uri) },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(32.dp),
                            forceMinimumInteractiveComponentSize = false,
                            shape = ShapeDefaults.center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        EnhancedIconButton(
                            onClick = { imageToDelete = uri },
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.size(32.dp),
                            forceMinimumInteractiveComponentSize = false,
                            shape = ShapeDefaults.smallEnd
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        ImagePager(
            visible = selectedUri != null,
            selectedUri = selectedUri,
            uris = uris,
            onNavigate = {
                selectedUri = null
                onDismiss(false)
                onNavigate(it)
            },
            onUriSelected = { selectedUri = it },
            onShare = onShare,
            onDismiss = { selectedUri = null }
        )

        val info by produceState<GenerationInfo?>(null, infoUri) {
            value = infoUri?.let { getGenerationInfo(it) }
        }
        val scope = rememberCoroutineScope()

        EnhancedAlertDialog(
            visible = info != null,
            onDismissRequest = { infoUri = null },
            confirmButton = {
                EnhancedButton(
                    onClick = {
                        val generation = info ?: return@EnhancedButton
                        scope.launch {
                            if (onRestore(generation)) {
                                infoUri = null
                                onDismiss(false)
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.gallery_restore))
                }
            },
            dismissButton = {
                EnhancedButton(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = { infoUri = null }
                ) {
                    Text(stringResource(R.string.close))
                }
            },
            title = { Text(stringResource(R.string.exif_generation_settings)) },
            icon = { Icon(Icons.Outlined.Info, null) },
            text = {
                remember { info }?.let { GenerationInfoContent(it) }
            }
        )

        EnhancedAlertDialog(
            visible = imageToDelete != null,
            onDismissRequest = { imageToDelete = null },
            confirmButton = {
                EnhancedButton(
                    onClick = { imageToDelete = null }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            dismissButton = {
                EnhancedButton(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    onClick = {
                        imageToDelete?.let(onDelete)
                        imageToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            title = { Text(stringResource(R.string.delete)) },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Picture(
                        model = imageToDelete,
                        modifier = Modifier.size(80.dp),
                        shape = ShapeDefaults.extraSmall
                    )
                    Text(stringResource(R.string.sd_delete_history_image))
                }
            }
        )
    }
}

@Composable
private fun GenerationInfoContent(info: GenerationInfo) {
    val options = info.diffusion
    val params = options.params
    val model = DiffusionModel.entries.find { it.id == info.modelId }
    val source = options.sourceUri?.let { rememberFilename(it.toUri()) }
    val auto = stringResource(R.string.auto)
    val fields = remember(info, source, auto) {
        buildList {
            add(R.string.tag_model to info.modelTitle)
            if (params.prompt.isNotBlank()) add(R.string.sd_prompt to params.prompt)
            if (model?.fixedSteps == null && params.negativePrompt.isNotBlank()) {
                add(R.string.sd_negative_prompt to params.negativePrompt)
            }
            add(R.string.seed to params.seed.toString())
            add(R.string.resolution to "${options.size.width} × ${options.size.height}")
            add(R.string.steps to params.steps.toString())
            if (model?.fixedSteps == null) add(R.string.sd_guidance to params.guidance.toString())
            if (source != null) {
                add(R.string.sd_source to source)
                if (model?.usesInstructions != true) {
                    add(R.string.sd_strength to options.strength.toString())
                }
            }
            val workers = if (info.parallelWorkers == 0) auto else info.parallelWorkers.toString()
            add(R.string.parallel_workers to workers)
        }
    }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fadingEdges(
                scrollableState = scrollState,
                isVertical = true
            )
            .enhancedVerticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        fields.forEachIndexed { index, [title, value] ->
            PreferenceItem(
                title = stringResource(title),
                subtitle = value,
                shape = ShapeDefaults.byIndex(
                    index = index,
                    size = fields.size
                ),
                titleFontStyle = PreferenceItemDefaults.TitleFontStyle.copy(
                    textAlign = TextAlign.Start
                ),
                subtitleFontStyle = PreferenceItemDefaults.SubtitleFontStyleMedium,
                onClick = { Clipboard.copy(value) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}