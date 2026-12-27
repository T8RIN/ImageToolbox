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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Exercise
import com.t8rin.imagetoolbox.core.resources.icons.PhotoSizeSelectLarge
import com.t8rin.imagetoolbox.core.resources.icons.WarningAmber
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.rememberFilename
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.restrict
import com.t8rin.imagetoolbox.core.ui.widget.controls.ResizeImageField
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.OptionalImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.core.ui.widget.other.isBelowRecommendedRam
import com.t8rin.imagetoolbox.core.ui.widget.other.rememberDeviceRam
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.DiffusionOptions
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.neural_tools.diffusion.DiffusionParams
import com.t8rin.neural_tools.diffusion.OutpaintMargins
import kotlin.math.roundToInt

@Composable
internal fun DiffusionControls(
    model: NeuralModel?,
    value: DiffusionOptions,
    isGenerator: Boolean,
    onSourceChange: (Uri?) -> Unit,
    onValueChange: (DiffusionOptions) -> Unit
) {
    val diffusion = model?.diffusion
    val instructions = diffusion?.usesInstructions == true
    val nativeSizeLimit = diffusion?.nativeSizeLimit
    val tileSize = diffusion?.tileSize ?: DiffusionParams.DefaultSize.width
    val size = value.size
    val longest = maxOf(size.width, size.height)
    val highResolution = if (isGenerator) longest > tileSize else !value.params.limitResolution
    val recommendedRam =
        if (!isGenerator && value.powerPaint && diffusion?.supportsPowerPaint == true) {
            8
        } else model?.recommendedRamGb ?: 6
    val warning = when {
        nativeSizeLimit != null -> if (longest > nativeSizeLimit) {
            stringResource(R.string.sd_scaled_output, nativeSizeLimit)
        } else null

        rememberDeviceRam().isBelowRecommendedRam(recommendedRam) ->
            stringResource(R.string.assistant_model_low_ram)

        highResolution -> stringResource(R.string.sd_large_size_warning)
        else -> null
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!isGenerator) {
            OutpaintMarginsSelector(
                value = value.margins,
                onValueChange = { onValueChange(value.copy(margins = it)) }
            )
            PreferenceRowSwitch(
                title = stringResource(R.string.lama_limit_resolution),
                subtitle = stringResource(R.string.sd_limit_resolution_sub, tileSize),
                checked = value.params.limitResolution,
                onClick = { onValueChange(value.copy(params = value.params.copy(limitResolution = it))) },
                modifier = Modifier.fillMaxWidth(),
                resultModifier = Modifier.padding(16.dp),
                applyHorizontalPadding = false,
                shape = ShapeDefaults.large
            )
        } else {
            val source = value.sourceUri?.toUri()
            OptionalImageSelector(
                value = source,
                onValueChange = onSourceChange,
                title = stringResource(R.string.sd_source),
                subtitle = source?.let { rememberFilename(it) }
                    ?: stringResource(if (instructions) R.string.sd_edit_source else R.string.sd_source_sub)
            )
            AnimatedVisibility(visible = source != null && !instructions) {
                EnhancedSliderItem(
                    value = value.strength,
                    title = stringResource(R.string.sd_strength),
                    icon = Icons.Outlined.Exercise,
                    valueRange = 1f..100f,
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onValueChange(value.copy(strength = it.roundToInt())) },
                    shape = ShapeDefaults.large
                )
            }
            ResizeImageField(
                imageInfo = ImageInfo(size.width, size.height),
                originalSize = null,
                onWidthChange = {
                    val width = it.coerceIn(0, DiffusionParams.MAX_SIZE)
                    onValueChange(value.copy(size = size.copy(width = width)))
                },
                onHeightChange = {
                    val height = it.coerceIn(0, DiffusionParams.MAX_SIZE)
                    onValueChange(value.copy(size = size.copy(height = height)))
                }
            )
        }
        if (warning != null) {
            InfoContainer(
                modifier = Modifier.fillMaxWidth(),
                text = warning,
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(0.4f),
                contentColor = MaterialTheme.colorScheme.onErrorContainer.copy(0.8f),
                icon = Icons.Rounded.WarningAmber
            )
        }
        DiffusionParamsSelector(
            fixedSteps = diffusion?.fixedSteps != null,
            editing = instructions && value.sourceUri != null,
            value = value.params,
            onValueChange = { onValueChange(value.copy(params = it)) }
        )
    }
}

@Composable
private fun DiffusionParamsSelector(
    fixedSteps: Boolean,
    editing: Boolean,
    value: DiffusionParams,
    onValueChange: (DiffusionParams) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RoundedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .container(
                    shape = ShapeDefaults.top,
                    resultPadding = 8.dp
                ),
            value = value.prompt,
            label = stringResource(if (editing) R.string.sd_edit_prompt else R.string.sd_prompt),
            onValueChange = { onValueChange(value.copy(prompt = it)) },
            singleLine = false,
            maxLines = 5,
            formatText = { take(512) }
        )
        if (!fixedSteps) {
            RoundedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .container(
                        shape = ShapeDefaults.center,
                        resultPadding = 8.dp
                    ),
                value = value.negativePrompt,
                label = stringResource(R.string.sd_negative_prompt),
                onValueChange = { onValueChange(value.copy(negativePrompt = it)) },
                singleLine = false,
                maxLines = 3,
                formatText = { take(512) }
            )
            EnhancedSliderItem(
                value = value.steps,
                title = stringResource(R.string.steps),
                valueRange = 2f..50f,
                internalStateTransformation = { it.roundToInt() },
                onValueChange = { onValueChange(value.copy(steps = it.roundToInt())) },
                shape = ShapeDefaults.center
            )
            EnhancedSliderItem(
                value = value.guidance,
                title = stringResource(R.string.sd_guidance),
                valueRange = 1f..15f,
                internalStateTransformation = { (it * 10).roundToInt() / 10f },
                onValueChange = { onValueChange(value.copy(guidance = (it * 10).roundToInt() / 10f)) },
                shape = ShapeDefaults.center
            )
        }
        RoundedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .container(
                    shape = ShapeDefaults.bottom,
                    resultPadding = 8.dp
                ),
            value = value.seed?.toString().orEmpty(),
            label = stringResource(R.string.seed),
            hint = stringResource(R.string.auto),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            onValueChange = { text ->
                if (text.isEmpty() || text.toIntOrNull() != null) {
                    onValueChange(value.copy(seed = text.toIntOrNull()))
                }
            }
        )
    }
}

@Composable
private fun OutpaintMarginsSelector(
    value: OutpaintMargins,
    onValueChange: (OutpaintMargins) -> Unit
) {
    Column(
        modifier = Modifier.container(
            shape = ShapeDefaults.extraLarge,
            resultPadding = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TitleItem(
            text = stringResource(R.string.sd_outpaint),
            icon = Icons.Outlined.PhotoSizeSelectLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutpaintMarginField(
                value = value.left,
                label = stringResource(R.string.left_edge),
                modifier = Modifier.weight(1f),
                shape = ShapeDefaults.topStart,
                onValueChange = { onValueChange(value.copy(left = it)) }
            )
            OutpaintMarginField(
                value = value.right,
                label = stringResource(R.string.right_edge),
                modifier = Modifier.weight(1f),
                shape = ShapeDefaults.topEnd,
                onValueChange = { onValueChange(value.copy(right = it)) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutpaintMarginField(
                value = value.top,
                label = stringResource(R.string.top_edge),
                modifier = Modifier.weight(1f),
                shape = ShapeDefaults.bottomStart,
                onValueChange = { onValueChange(value.copy(top = it)) }
            )
            OutpaintMarginField(
                value = value.bottom,
                label = stringResource(R.string.bottom_edge),
                modifier = Modifier.weight(1f),
                shape = ShapeDefaults.bottomEnd,
                onValueChange = { onValueChange(value.copy(bottom = it)) }
            )
        }
        if (!value.isValid) {
            Text(
                text = stringResource(R.string.sd_no_margins),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun OutpaintMarginField(
    value: Int,
    label: String,
    modifier: Modifier,
    shape: Shape,
    onValueChange: (Int) -> Unit
) {
    RoundedTextField(
        modifier = modifier,
        label = label,
        value = value.takeIf { it > 0 }?.toString().orEmpty(),
        onValueChange = {
            onValueChange(
                it.filter(Char::isDigit)
                    .restrict(DiffusionParams.MAX_SIZE)
                    .toIntOrNull() ?: 0
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = shape
    )
}