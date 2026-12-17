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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgOptimizerParams
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgPlugin
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgPluginParam
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.listOptions
import kotlinx.collections.immutable.persistentMapOf
import kotlin.math.roundToInt

@Composable
internal fun SvgPluginsSheet(
    visible: Boolean,
    onDismiss: (Boolean) -> Unit,
    value: SvgOptimizerParams,
    onValueChange: (SvgOptimizerParams) -> Unit
) {
    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = {
            TitleItem(
                icon = Icons.Rounded.Tune,
                text = stringResource(R.string.svg_plugins)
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
        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            flingBehavior = enhancedFlingBehavior()
        ) {
            listOf(SvgPlugin.default, SvgPlugin.additional).forEachIndexed { group, plugins ->
                if (group > 0) item { Spacer(Modifier.height(4.dp)) }
                itemsIndexed(
                    items = plugins,
                    key = { _, plugin -> plugin }
                ) { index, plugin ->
                    val checked = plugin in value.plugins
                    val options = plugin.defaults
                    val required = checked && !value.isConfigured(plugin)

                    PreferenceRowSwitch(
                        modifier = Modifier.fillMaxWidth(),
                        applyHorizontalPadding = false,
                        resultModifier = Modifier.padding(16.dp),
                        shape = ShapeDefaults.byIndex(index, plugins.size),
                        title = stringResource(plugin.title),
                        subtitle = if (required) stringResource(R.string.svg_configure_plugin) else plugin.id,
                        checked = checked,
                        onClick = { enabled ->
                            val selected =
                                if (enabled) value.plugins + plugin else value.plugins - plugin
                            onValueChange(value.copy(plugins = selected))
                        },
                        additionalContent = {
                            AnimatedVisibility(visible = checked && options.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    options.entries.forEachIndexed { optionIndex, [key, default] ->
                                        val current = value.params[plugin]?.get(key)
                                            ?: if (key == SvgPluginParam.FloatPrecision) value.precision else null
                                        PluginOption(
                                            plugin = plugin,
                                            key = key,
                                            shape = ShapeDefaults.byIndex(
                                                optionIndex,
                                                options.size
                                            ),
                                            value = current ?: default,
                                            onValueChange = {
                                                onValueChange(value.withParam(plugin, key, it))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginOption(
    plugin: SvgPlugin,
    key: SvgPluginParam,
    shape: Shape,
    value: Any,
    onValueChange: (Any) -> Unit
) {
    val title = stringResource(key.title)
    when (value) {
        is Boolean -> PreferenceRowSwitch(
            modifier = Modifier.fillMaxWidth(),
            applyHorizontalPadding = false,
            shape = shape,
            containerColor = MaterialTheme.colorScheme.surface,
            resultModifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 8.dp
            ),
            title = title,
            checked = value,
            onClick = onValueChange
        )

        is Int -> {
            val auto =
                key == SvgPluginParam.DegPrecision || key == SvgPluginParam.FloatPrecision && plugin == SvgPlugin.ConvertShapeToPath
            EnhancedSliderItem(
                shape = shape,
                title = title,
                value = value,
                valueRange = if (auto) -1f..10f else 0f..10f,
                steps = if (auto) 10 else 9,
                valuesPreviewMapping = persistentMapOf(-1f to stringResource(R.string.auto)),
                internalStateTransformation = { it.roundToInt() },
                onValueChange = { onValueChange(it.roundToInt()) },
                containerColor = MaterialTheme.colorScheme.surface,
            )
        }

        is Double -> EnhancedSliderItem(
            shape = shape,
            title = title,
            value = value,
            valueRange = 0f..10f,
            onValueChange = { onValueChange(it.toDouble()) },
            containerColor = MaterialTheme.colorScheme.surface,
        )

        is SvgPluginParam.ColorCase -> Column(Modifier.container(shape)) {
            EnhancedButtonGroup(
                title = title,
                entries = SvgPluginParam.ColorCase.entries,
                value = value,
                itemContent = { Text(stringResource(it.title)) },
                onValueChange = { onValueChange(it) }
            )
        }

        is SvgPluginParam.NamespaceOrder -> Column(Modifier.container(shape)) {
            EnhancedButtonGroup(
                title = title,
                entries = SvgPluginParam.NamespaceOrder.entries,
                value = value,
                itemContent = { Text(stringResource(it.title)) },
                onValueChange = { onValueChange(it) }
            )
        }

        is String -> {
            val multiline = plugin == SvgPlugin.AddAttributesToSVGElement ||
                    key == SvgPluginParam.Attrs || key == SvgPluginParam.PreservePatterns
            RoundedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .container(
                        shape = shape,
                        color = MaterialTheme.colorScheme.surface,
                        resultPadding = 8.dp
                    ),
                value = value,
                onValueChange = onValueChange,
                singleLine = !multiline,
                label = title,
                hint = when {
                    plugin == SvgPlugin.AddAttributesToSVGElement -> stringResource(R.string.svg_attr_line)
                    multiline -> stringResource(R.string.svg_one_per_line)
                    key in listOptions -> stringResource(R.string.svg_comma_separated)
                    else -> ""
                }
            )
        }
    }
}