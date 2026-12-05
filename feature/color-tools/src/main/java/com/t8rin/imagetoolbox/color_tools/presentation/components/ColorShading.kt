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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.colors.parser.ColorWithName
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileExport
import com.t8rin.imagetoolbox.core.resources.icons.Swatch
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ColorCopyFormatSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.ExpandableItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlin.math.roundToInt

@Composable
internal fun ColorShading(
    selectedColor: Color,
    onColorClick: (List<Color>, Int) -> Unit,
    onExport: (Int, List<Color>) -> Unit
) {
    var shadingVariation by rememberSaveable {
        mutableIntStateOf(5)
    }
    val palettes by remember(selectedColor, shadingVariation) {
        derivedStateOf {
            listOf(
                R.string.tints to selectedColor.mixWith(
                    color = Color.White,
                    variations = shadingVariation,
                    maxPercent = 0.8f
                ),
                R.string.tones to selectedColor.mixWith(
                    color = Color(0xff8e918f),
                    variations = shadingVariation,
                    maxPercent = 0.9f
                ),
                R.string.shades to selectedColor.mixWith(
                    color = Color.Black,
                    variations = shadingVariation,
                    maxPercent = 0.9f
                )
            )
        }
    }
    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    var colorCopyTarget by remember {
        mutableStateOf<ColorWithName?>(null)
    }

    ExpandableItem(
        visibleContent = { expanded ->
            TitleItem(
                text = stringResource(R.string.color_shading),
                icon = Icons.Rounded.Swatch,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                endContent = {
                    ColorPaletteExportButton(visible = expanded) {
                        showExportDialog = true
                    }
                }
            )
        },
        expandableContent = {
            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 8.dp
                ),
            ) {
                EnhancedSliderItem(
                    value = shadingVariation,
                    title = stringResource(R.string.variation),
                    valueRange = 2f..128f,
                    onValueChange = {},
                    onValueChangeFinished = { shadingVariation = it.roundToInt() },
                    internalStateTransformation = { it.roundToInt() },
                    behaveAsContainer = true,
                    containerColor = MaterialTheme.colorScheme.surface
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    palettes.forEach { (title, colors) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = stringResource(title))
                            colors.forEachIndexed { index, color ->
                                PaletteColorItem(
                                    color = color,
                                    onClick = { onColorClick(colors, index) },
                                    index = index,
                                    lastIndex = colors.lastIndex,
                                    onCopy = { name ->
                                        colorCopyTarget = ColorWithName(
                                            color = color,
                                            name = name
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        shape = ShapeDefaults.extraLarge,
        initialState = false
    )

    EnhancedAlertDialog(
        visible = showExportDialog,
        onDismissRequest = { showExportDialog = false },
        icon = {
            Icon(
                imageVector = Icons.Rounded.FileExport,
                contentDescription = null
            )
        },
        title = { Text(stringResource(R.string.export)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                palettes.forEachIndexed { index, (title, colors) ->
                    PreferenceItemOverload(
                        modifier = Modifier.fillMaxWidth(),
                        resultModifier = Modifier.padding(
                            start = 32.dp,
                            top = 16.dp,
                            end = 16.dp,
                            bottom = 16.dp
                        ),
                        title = stringResource(title),
                        titleFontStyle = PreferenceItemDefaults.TitleFontStyleCentered,
                        shape = ShapeDefaults.byIndex(index = index, size = palettes.size),
                        onClick = {
                            showExportDialog = false
                            onExport(title, colors)
                        }
                    )
                }
            }
        },
        confirmButton = {
            EnhancedButton(onClick = { showExportDialog = false }) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    ColorCopyFormatSelectionDialog(
        target = colorCopyTarget,
        onDismiss = { colorCopyTarget = null }
    )
}