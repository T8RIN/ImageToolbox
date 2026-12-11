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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.domain.utils.roundTo
import com.t8rin.imagetoolbox.core.domain.utils.trimTrailingZero
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Bolt
import com.t8rin.imagetoolbox.core.resources.icons.BrokenImageAlt
import com.t8rin.imagetoolbox.core.resources.icons.Cloud
import com.t8rin.imagetoolbox.core.resources.icons.DirectionsWalk
import com.t8rin.imagetoolbox.core.resources.icons.Eraser
import com.t8rin.imagetoolbox.core.resources.icons.Eyedropper
import com.t8rin.imagetoolbox.core.resources.icons.File
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.resources.icons.ImageSearch
import com.t8rin.imagetoolbox.core.resources.icons.Jpg
import com.t8rin.imagetoolbox.core.resources.icons.Manga
import com.t8rin.imagetoolbox.core.resources.icons.NoiseAlt
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.QualityHigh
import com.t8rin.imagetoolbox.core.resources.icons.Rabbit
import com.t8rin.imagetoolbox.core.resources.icons.Scanner
import com.t8rin.imagetoolbox.core.resources.icons.Snail
import com.t8rin.imagetoolbox.core.resources.icons.Tortoise
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeForPreview
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.theme.takeColorFromScheme
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.ModelBadge
import com.t8rin.imagetoolbox.core.ui.widget.other.ModelRamBadge
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralConstants
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import java.io.File

fun NeuralModel.Type.title(): Int = when (this) {
    NeuralModel.Type.DE_JPEG -> R.string.type_dejpeg
    NeuralModel.Type.DENOISE -> R.string.type_denoise
    NeuralModel.Type.COLORIZE -> R.string.type_colorize
    NeuralModel.Type.ARTIFACTS -> R.string.type_artifacts
    NeuralModel.Type.ENHANCE -> R.string.type_enhance
    NeuralModel.Type.ANIME -> R.string.type_anime
    NeuralModel.Type.SCANS -> R.string.type_scans
    NeuralModel.Type.UPSCALE -> R.string.type_upscale
    NeuralModel.Type.REMOVE_BG -> R.string.type_removebg
    NeuralModel.Type.STYLE_TRANSFER -> R.string.type_style_transfer
    NeuralModel.Type.DEPTH -> R.string.type_depth
    NeuralModel.Type.AI_DETECTION -> R.string.type_ai_detection
}

fun NeuralModel.Type.icon(): ImageVector = when (this) {
    NeuralModel.Type.DE_JPEG -> Icons.Outlined.Jpg
    NeuralModel.Type.DENOISE -> Icons.Outlined.NoiseAlt
    NeuralModel.Type.COLORIZE -> Icons.Outlined.Eyedropper
    NeuralModel.Type.ARTIFACTS -> Icons.Rounded.BrokenImageAlt
    NeuralModel.Type.ENHANCE -> Icons.Rounded.AutoFixHigh
    NeuralModel.Type.ANIME -> Icons.Rounded.Manga
    NeuralModel.Type.SCANS -> Icons.Rounded.Scanner
    NeuralModel.Type.UPSCALE -> Icons.Rounded.QualityHigh
    NeuralModel.Type.REMOVE_BG -> Icons.Rounded.Eraser
    NeuralModel.Type.STYLE_TRANSFER -> Icons.Rounded.Palette
    NeuralModel.Type.DEPTH -> Icons.Rounded.Gradient
    NeuralModel.Type.AI_DETECTION -> Icons.Rounded.ImageSearch
}

fun NeuralModel.Speed.icon(): ImageVector = when (this) {
    is NeuralModel.Speed.VeryFast -> Icons.Rounded.Bolt
    is NeuralModel.Speed.Fast -> Icons.Rounded.Rabbit
    is NeuralModel.Speed.Normal -> Icons.Rounded.DirectionsWalk
    is NeuralModel.Speed.Slow -> Icons.Rounded.Tortoise
    is NeuralModel.Speed.VerySlow -> Icons.Rounded.Snail
}

fun NeuralModel.Speed.title(): Int = when (this) {
    is NeuralModel.Speed.VeryFast -> R.string.very_fast
    is NeuralModel.Speed.Fast -> R.string.fast
    is NeuralModel.Speed.Normal -> R.string.normal
    is NeuralModel.Speed.Slow -> R.string.slow
    is NeuralModel.Speed.VerySlow -> R.string.very_slow
}

@Composable
fun NeuralModelTypeBadge(
    type: NeuralModel.Type,
    isInverted: Boolean?,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    ModelBadge(
        icon = type.icon(),
        text = stringResource(type.title()),
        containerColor = takeColorFromScheme {
            when (isInverted) {
                true -> tertiary.blend(color = secondary, fraction = 0.3f)
                false -> tertiaryContainer.blend(color = secondaryContainer, fraction = 0.3f)
                null -> surfaceVariant.blend(color = secondaryContainer, fraction = 0.3f)
            }
        },
        contentColor = takeColorFromScheme {
            when (isInverted) {
                true -> onTertiary.blend(color = onSecondary, fraction = 0.65f)
                false -> onTertiaryContainer.blend(color = onSecondaryContainer, fraction = 0.65f)
                null -> onSurfaceVariant.blend(color = onSecondaryContainer, fraction = 0.65f)
            }
        },
        modifier = modifier,
        large = large,
        onClick = onClick
    )
}

@Composable
fun NeuralModelSpeedBadge(
    speed: NeuralModel.Speed,
    isInverted: Boolean?,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    onClick: (() -> Unit)? = null,
    showTitle: Boolean = false
) {
    val text = when {
        showTitle -> stringResource(speed.title())
        speed.speedValue > 0f -> remember(speed.speedValue) {
            speed.speedValue.roundTo(
                when {
                    speed.speedValue > 10f -> 1
                    speed.speedValue > 5f -> 2
                    else -> 3
                }
            ).toString().trimTrailingZero()
        }

        else -> null
    }

    ModelBadge(
        icon = speed.icon(),
        text = text,
        containerColor = takeColorFromScheme {
            when (isInverted) {
                true -> primary
                false -> primaryContainer
                null -> surfaceVariant.blend(color = primaryContainer, fraction = 0.2f)
            }
        },
        contentColor = takeColorFromScheme {
            when (isInverted) {
                true -> onPrimary
                false -> onPrimaryContainer
                null -> onSurfaceVariant.blend(color = onPrimaryContainer, fraction = 0.3f)
            }
        },
        modifier = modifier,
        large = large,
        onClick = onClick
    )
}

@Composable
fun NeuralModelSizeBadge(
    model: NeuralModel,
    isInverted: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(22.dp)
            .container(
                color = takeColorFromScheme {
                    if (isInverted) surface
                    else surfaceVariant
                },
                shape = ShapeDefaults.circle,
                resultPadding = 0.dp
            )
            .padding(start = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val contentColor = takeColorFromScheme {
            if (isInverted) onSurface
            else onSurfaceVariant
        }

        val modelFile by remember(model.name) {
            derivedStateOf {
                File(File(appContext.filesDir, NeuralConstants.DIR), model.name)
            }
        }
        val size by remember(model.downloadSize, modelFile) {
            derivedStateOf {
                modelFile.length().takeIf { it > 0 }?.let(::humanFileSize)
                    ?: humanFileSize(model.downloadSize)
            }
        }

        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (modelFile.exists()) {
                    Icons.Rounded.File
                } else {
                    Icons.Rounded.Cloud
                },
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = size,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Preview
@Composable
private fun PreviewSpeed() = ImageToolboxThemeForPreview(
    isDarkTheme = true,
    keyColor = Color.Green
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp)
    ) {
        NeuralModel.Speed.entries.forEachIndexed { index, speed ->
            NeuralModelSpeedBadge(
                speed = speed,
                isInverted = index % 2 == 0,
                large = true,
                showTitle = true
            )
        }
    }
}

@Preview
@Composable
private fun PreviewType() = ImageToolboxThemeForPreview(
    isDarkTheme = true,
    keyColor = Color.Green
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp)
    ) {
        NeuralModel.Type.entries.forEachIndexed { index, type ->
            NeuralModelTypeBadge(
                type = type,
                isInverted = index % 2 == 0,
                large = true
            )
        }
    }
}

@Preview
@Composable
private fun PreviewRam() = ImageToolboxThemeForPreview(
    isDarkTheme = true,
    keyColor = Color.Green
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp)
    ) {
        listOf(3, 4, 6, 8).forEach { ram ->
            ModelRamBadge(
                recommendedRamGb = ram,
                totalRam = 4_000_000_000L,
                selected = ram == 4 || ram == 8,
                large = true
            )
        }
    }
}

@Preview
@Composable
private fun PreviewMixed() = ImageToolboxThemeForPreview(
    isDarkTheme = true,
    keyColor = Color.Green
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp)
    ) {
        NeuralModel.entries.distinctBy { it.type }.forEachIndexed { index, model ->
            NeuralModelBadges(
                model = model,
                totalRam = 4_000_000_000L,
                isInverted = index % 2 == 0
            )
        }
    }
}
