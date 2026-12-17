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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgOptimizerParams
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgOptimizerParams.Output
import kotlinx.collections.immutable.persistentMapOf
import kotlin.math.roundToInt

@Composable
internal fun SvgOptimizerParamsSelector(
    value: SvgOptimizerParams,
    onValueChange: (SvgOptimizerParams) -> Unit
) {
    var showPlugins by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PreferenceItem(
            title = stringResource(R.string.svg_plugins),
            subtitle = if (value.isValid) {
                "${value.plugins.size} / ${SvgOptimizerParams.allPlugins.size}"
            } else stringResource(R.string.svg_configure_plugin),
            startIcon = Icons.Rounded.Tune,
            endIcon = Icons.Rounded.MiniEdit,
            shape = ShapeDefaults.large,
            modifier = Modifier.fillMaxWidth(),
            onClick = { showPlugins = true }
        )
        PreferenceRowSwitch(
            modifier = Modifier.fillMaxWidth(),
            applyHorizontalPadding = false,
            resultModifier = Modifier.padding(16.dp),
            shape = ShapeDefaults.large,
            title = stringResource(R.string.svg_multipass),
            subtitle = stringResource(R.string.svg_multipass_sub),
            checked = value.multipass,
            onClick = { onValueChange(value.copy(multipass = it)) }
        )
        EnhancedSliderItem(
            title = stringResource(R.string.svg_precision),
            value = value.precision ?: -1,
            valueRange = -1f..10f,
            steps = 10,
            valuesPreviewMapping = persistentMapOf(-1f to stringResource(R.string.auto)),
            internalStateTransformation = { it.roundToInt() },
            onValueChange = {
                onValueChange(
                    value.copy(
                        precision = it.roundToInt().takeIf { it >= 0 })
                )
            }
        )
        PreferenceRowSwitch(
            modifier = Modifier.fillMaxWidth(),
            applyHorizontalPadding = false,
            resultModifier = Modifier.padding(16.dp),
            shape = ShapeDefaults.large,
            title = stringResource(R.string.svg_pretty),
            subtitle = stringResource(R.string.svg_pretty_sub),
            checked = value.pretty,
            onClick = { onValueChange(value.copy(pretty = it)) }
        )
        AnimatedVisibility(
            visible = value.pretty,
            modifier = Modifier.fillMaxWidth()
        ) {
            EnhancedSliderItem(
                title = stringResource(R.string.svg_indent),
                value = value.indent,
                valueRange = -1f..8f,
                steps = 8,
                valuesPreviewMapping = persistentMapOf(-1f to stringResource(R.string.svg_tab)),
                internalStateTransformation = { it.roundToInt() },
                onValueChange = { onValueChange(value.copy(indent = it.roundToInt())) }
            )
        }
        PreferenceRowSwitch(
            modifier = Modifier.fillMaxWidth(),
            applyHorizontalPadding = false,
            resultModifier = Modifier.padding(16.dp),
            shape = ShapeDefaults.large,
            title = stringResource(R.string.svg_short_tags),
            subtitle = stringResource(R.string.svg_short_tags_sub),
            checked = value.shortTags,
            onClick = { onValueChange(value.copy(shortTags = it)) }
        )
        PreferenceRowSwitch(
            modifier = Modifier.fillMaxWidth(),
            applyHorizontalPadding = false,
            resultModifier = Modifier.padding(16.dp),
            shape = ShapeDefaults.large,
            title = stringResource(R.string.svg_final_newline),
            subtitle = stringResource(R.string.svg_final_newline_sub),
            checked = value.finalNewline,
            onClick = { onValueChange(value.copy(finalNewline = it)) }
        )
        AnimatedVisibility(
            visible = value.pretty || value.finalNewline,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.container(ShapeDefaults.large)) {
                EnhancedButtonGroup(
                    title = stringResource(R.string.svg_line_ending),
                    entries = listOf("LF", "CRLF"),
                    isScrollable = false,
                    value = if (value.crlf) "CRLF" else "LF",
                    itemContent = { Text(it) },
                    onValueChange = { onValueChange(value.copy(crlf = it == "CRLF")) }
                )
            }
        }
        Column(Modifier.container(ShapeDefaults.large)) {
            EnhancedButtonGroup(
                title = stringResource(R.string.svg_output),
                entries = Output.entries,
                value = value.output,
                itemContent = {
                    Text(
                        when (it) {
                            Output.Svg -> "SVG"
                            Output.Base64 -> "Base64"
                            Output.Encoded -> "URL"
                            Output.Plain -> stringResource(R.string.svg_plain)
                        }
                    )
                },
                onValueChange = { onValueChange(value.copy(output = it)) }
            )
        }
    }

    SvgPluginsSheet(
        visible = showPlugins,
        onDismiss = { showPlugins = it },
        value = value,
        onValueChange = onValueChange
    )
}