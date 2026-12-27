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

package com.t8rin.imagetoolbox.color_tools.presentation.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.colors.util.ColorUtil.hex
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.CopyAll
import com.t8rin.imagetoolbox.core.resources.icons.File
import com.t8rin.imagetoolbox.core.resources.icons.FileExport
import com.t8rin.imagetoolbox.core.resources.icons.HashTag
import com.t8rin.imagetoolbox.core.resources.icons.TextFields
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.palette.PaletteFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ColorToolsActionButton(
    visible: Boolean,
    icon: ImageVector = Icons.Rounded.FileExport,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        EnhancedIconButton(
            onClick = { if (visible) onClick() },
            forceMinimumInteractiveComponentSize = false,
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        }
    }
}

@Composable
internal fun ColorPaletteExportSheet(
    visible: Boolean,
    title: String,
    colors: List<Color>,
    onDismiss: () -> Unit,
    onSave: (Uri, String, List<Color>, PaletteFormat, Boolean) -> Unit
) {
    var format by rememberSaveable { mutableStateOf(PaletteFormat.HEX_RGBA) }
    var includeNames by rememberSaveable { mutableStateOf(false) }
    var isPickingFile by rememberSaveable { mutableStateOf(false) }
    var isCopying by remember { mutableStateOf(false) }
    val canExport = !isPickingFile && !isCopying
    val scope = rememberCoroutineScope()
    val fileCreator = rememberFileCreator(
        onFailure = { isPickingFile = false },
        onSuccess = { uri ->
            onSave(uri, title, colors, format, includeNames)
            isPickingFile = false
            onDismiss()
        }
    )

    EnhancedModalBottomSheet(
        visible = visible,
        cancelable = canExport,
        onDismiss = { if (!it && canExport) onDismiss() },
        title = {
            TitleItem(
                text = title,
                icon = Icons.Rounded.FileExport
            )
        },
        confirmButton = {
            EnhancedButton(
                enabled = canExport,
                onClick = {
                    isPickingFile = true
                    fileCreator.make("${title}_${timestamp()}.${format.fileExtension.first()}")
                }
            ) {
                Text(stringResource(R.string.save))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .enhancedVerticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = (colors.size * 52).dp)
                    .fillMaxWidth()
                    .height(36.dp)
            ) {
                if (colors.isEmpty()) return@Canvas

                val step = size.width / colors.size
                val gap = minOf(4.dp.toPx(), step / 4)
                val swatchWidth = step - gap
                val cornerRadius = CornerRadius(minOf(12.dp.toPx(), swatchWidth / 2))
                colors.forEachIndexed { index, color ->
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(step * index + gap / 2, 0f),
                        size = Size(swatchWidth, size.height),
                        cornerRadius = cornerRadius
                    )
                }
            }
            DataSelector(
                value = format,
                onValueChange = { format = it },
                entries = paletteExportFormats,
                title = stringResource(R.string.palette_format),
                titleIcon = Icons.Rounded.File,
                itemContentText = { it.name.replace('_', ' ') },
                badgeContent = { Text(paletteExportFormats.size.toString()) },
                enabled = canExport,
                modifier = Modifier.fillMaxWidth()
            )
            PreferenceRowSwitch(
                title = stringResource(R.string.palette_export_include_names),
                subtitle = stringResource(R.string.palette_export_include_names_sub),
                checked = includeNames,
                enabled = canExport,
                startIcon = Icons.Rounded.TextFields,
                onClick = { includeNames = it },
                modifier = Modifier.fillMaxWidth()
            )
            PreferenceItem(
                title = stringResource(R.string.copy),
                subtitle = stringResource(R.string.copy_palette_hex_sub),
                enabled = canExport,
                startIcon = Icons.Rounded.HashTag,
                endIcon = Icons.Outlined.CopyAll,
                onClick = {
                    if (canExport) {
                        val withNames = includeNames
                        isCopying = true
                        scope.launch {
                            try {
                                val text = withContext(Dispatchers.Default) {
                                    colors.joinToString("\n") { color ->
                                        val hex = color.hex()
                                        if (withNames) {
                                            "$hex — ${ColorNameParser.parseColorName(color)}"
                                        } else hex
                                    }
                                }
                                Clipboard.copy(text)
                                onDismiss()
                            } finally {
                                isCopying = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private val paletteExportFormats =
    listOf(PaletteFormat.HEX_RGBA) + (PaletteFormat.entries - PaletteFormat.HEX_RGBA)