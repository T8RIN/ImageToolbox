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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Cube
import com.t8rin.imagetoolbox.core.resources.icons.Exercise
import com.t8rin.imagetoolbox.core.resources.icons.Memory
import com.t8rin.imagetoolbox.core.resources.icons.Stacks
import com.t8rin.imagetoolbox.core.resources.icons.WarningAmber
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.OptionalImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.derivative.OnlyAllowedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.core.ui.widget.preferences.DownloadablePreferenceRowSwitch
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.screenLogic.AiToolsComponent
import kotlinx.collections.immutable.persistentMapOf
import kotlin.math.roundToInt

@Composable
internal fun AiToolsControls(component: AiToolsComponent) {
    val selectedModel by component.selectedModel.collectAsStateWithLifecycle()
    val downloadedModels by component.downloadedModels.collectAsStateWithLifecycle()
    val notDownloadedModels by component.notDownloadedModels.collectAsStateWithLifecycle()
    val occupiedStorageSize by component.occupiedStorageSize.collectAsStateWithLifecycle()
    val params = component.params
    val isGenerator = component.isGenerator
    val isDiffusion = isGenerator || selectedModel?.diffusion != null
    val isDepthModel = selectedModel?.type == NeuralModel.Type.DEPTH
    val isModelChunkable = !isGenerator && selectedModel?.isNonChunkable != true
    val fixedTileSize = selectedModel?.fixedTileSize
    val maxChunkSize = selectedModel?.maxChunkSize ?: 2048
    val chunkSize = fixedTileSize ?: params.chunkSize.coerceAtMost(maxChunkSize)
    val isChunkable = isModelChunkable && (params.enableChunking || fixedTileSize != null)

    NeuralModelSelector(
        value = selectedModel,
        isGenerator = isGenerator,
        onSelectModel = component::selectModel,
        onDownloadModel = component::downloadModel,
        onDeleteModel = component::deleteModel,
        onImportModel = component::importModel,
        downloadedModels = downloadedModels,
        notDownloadedModels = notDownloadedModels,
        downloadProgresses = component.downloadProgresses,
        occupiedStorageSize = occupiedStorageSize,
        onCancelDownload = component::cancelDownload
    )

    if (isDiffusion) {
        Spacer(Modifier.height(8.dp))
        if (!isGenerator && selectedModel?.diffusion?.supportsPowerPaint == true) {
            DownloadablePreferenceRowSwitch(
                model = component.powerPaintModel,
                title = component.powerPaintModel.name,
                subtitle = stringResource(R.string.model_power_paint),
                checked = params.diffusion.powerPaint,
                onClick = component::setPowerPaint,
                modifier = Modifier.fillMaxWidth(),
                shape = ShapeDefaults.large
            )
            Spacer(Modifier.height(8.dp))
        }
        DiffusionControls(
            model = selectedModel,
            value = params.diffusion,
            isGenerator = isGenerator,
            onSourceChange = component::updateGenerationSource,
            onValueChange = component::updateDiffusion
        )
    }

    if (selectedModel?.isAiDetector == true) {
        Spacer(Modifier.height(8.dp))
        InfoContainer(
            text = stringResource(R.string.ai_detector_disclaimer),
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(0.4f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.8f)
        )
        return
    }

    AnimatedVisibility(
        visible = selectedModel?.isStyleTransfer == true,
        modifier = Modifier.fillMaxWidth()
    ) {
        ImageSelector(
            value = component.styleUri,
            onValueChange = component::updateStyleUri,
            title = stringResource(R.string.style_image),
            subtitle = stringResource(R.string.style_image_subtitle),
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    AnimatedVisibility(
        visible = isDepthModel,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OptionalImageSelector(
                value = component.customDepthMapUri,
                onValueChange = component::updateCustomDepthMapUri,
                title = stringResource(R.string.custom_depth_map),
                subtitle = stringResource(R.string.custom_depth_map_sub)
            )
            DepthParamsSelector(
                value = component.depthParams,
                onValueChange = { updated ->
                    component.updateDepthParams { updated }
                }
            )
        }
    }

    AnimatedVisibility(
        visible = selectedModel?.supportsStrength == true,
        modifier = Modifier.fillMaxWidth()
    ) {
        EnhancedSliderItem(
            value = params.strength,
            internalStateTransformation = { it.roundToInt() },
            steps = 100,
            valueRange = 0f..100f,
            onValueChange = {
                component.updateParams { copy(strength = it) }
            },
            title = stringResource(R.string.strength),
            icon = Icons.Outlined.Exercise,
            modifier = Modifier.padding(top = 8.dp),
            shape = ShapeDefaults.large,
        )
    }

    AnimatedVisibility(
        visible = isChunkable,
        modifier = Modifier.fillMaxSize()
    ) {
        Column {
            Spacer(Modifier.height(8.dp))

            val chunkPowers = remember(maxChunkSize) {
                generateSequence(128) { it * 2 }.takeWhile { it <= maxChunkSize }.toList()
            }
            val overlapPowers = remember {
                generateSequence(16) { it * 2 }.takeWhile { it <= 128 }.toList()
            }

            if (fixedTileSize == null) {
                OnlyAllowedSliderItem(
                    label = stringResource(id = R.string.chunk_size),
                    icon = Icons.Outlined.Cube,
                    value = chunkSize,
                    allowed = chunkPowers,
                    onValueChange = { component.updateParams { copy(chunkSize = it) } }
                )
                AnimatedVisibility(
                    visible = chunkSize >= 2048,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center
                    ) {
                        InfoContainer(
                            text = stringResource(R.string.large_chunk_warning),
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(0.4f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer.copy(0.7f),
                            icon = Icons.Rounded.WarningAmber,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            OnlyAllowedSliderItem(
                label = stringResource(R.string.overlap_size),
                icon = Icons.Outlined.Stacks,
                value = params.overlap,
                allowed = overlapPowers,
                maxAllowed = chunkSize,
                onValueChange = { component.updateParams { copy(overlap = it) } }
            )
        }
    }
    if (isChunkable || isDiffusion) {
        Spacer(Modifier.height(8.dp))
        val workerLimit = remember {
            Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        }
        val auto = stringResource(R.string.auto)
        EnhancedSliderItem(
            value = params.parallelWorkers.coerceIn(0, workerLimit),
            internalStateTransformation = { it.roundToInt() },
            onValueChange = {
                component.updateParams { copy(parallelWorkers = it.roundToInt()) }
            },
            valueRange = 0f..8f,
            steps = 7,
            title = stringResource(R.string.parallel_workers),
            icon = Icons.Outlined.Memory,
            valuesPreviewMapping = remember(auto) { persistentMapOf(0f to auto) },
            isAnimated = false,
            canInputValue = false,
            shape = ShapeDefaults.large
        )
    }

    Spacer(Modifier.height(8.dp))

    InfoContainer(
        text = when {
            isDiffusion -> stringResource(R.string.sd_note)
            isChunkable -> stringResource(
                R.string.note_chunk_info,
                chunkSize
            )
            !isModelChunkable -> stringResource(R.string.current_model_not_chunkable)
            else -> stringResource(R.string.chunking_disabled)
        },
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(0.4f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.8f)
    )

    Spacer(Modifier.height(8.dp))

    ImageFormatSelector(
        value = component.imageFormat,
        entries = if (component.requiresAlphaOutput) {
            ImageFormatGroup.alphaContainedEntries
        } else {
            ImageFormatGroup.entries
        },
        onValueChange = component::setImageFormat,
        onAutoClick = { component.setImageFormat(null) }
    )
}
