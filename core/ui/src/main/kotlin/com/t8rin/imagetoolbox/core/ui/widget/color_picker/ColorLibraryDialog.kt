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

package com.t8rin.imagetoolbox.core.ui.widget.color_picker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.colors.util.RGBUtil.toArgbString
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AddCircle
import com.t8rin.imagetoolbox.core.resources.icons.EditAlt
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker

val Color.libraryActionIcon: ImageVector?
    get() = when {
        toArgb() in ColorNameParser.customColors -> Icons.Rounded.EditAlt
        ColorNameParser.colorNames.isEmpty() -> null
        toArgb().toArgbString() in ColorNameParser.colorNames -> null
        else -> Icons.Outlined.AddCircle
    }

@Composable
fun ColorLibraryDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    color: Color
) {
    val library = rememberColorLibrary()
    val currentName = library.customColors[color.toArgb()]?.name
    var name by rememberSaveable(visible, color) { mutableStateOf(currentName.orEmpty()) }
    val canSave = name.isNotBlank() && name.trim() != currentName
    val save: () -> Unit = {
        if (canSave) {
            library.save(color, name)
            onDismiss()
        }
    }

    EnhancedAlertDialog(
        placeAboveAll = true,
        visible = visible,
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .container(
                        shape = ShapeDefaults.circle,
                        color = color,
                        resultPadding = 0.dp
                    )
                    .transparencyChecker()
                    .background(color)
            )
        },
        title = { Text(stringResource(R.string.color_library)) },
        text = {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = name,
                onValueChange = { name = it },
                shape = ShapeDefaults.default,
                textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                placeholder = {
                    Text(
                        text = stringResource(R.string.color_name),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            )
        },
        dismissButton = {
            EnhancedButton(
                onClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
        confirmButton = {
            EnhancedButton(
                enabled = canSave,
                onClick = save
            ) {
                Text(stringResource(R.string.save))
            }
        }
    )
}