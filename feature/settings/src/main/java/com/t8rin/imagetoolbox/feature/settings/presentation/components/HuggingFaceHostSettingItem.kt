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

package com.t8rin.imagetoolbox.feature.settings.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.DEFAULT_HF_HOST
import com.t8rin.imagetoolbox.core.domain.utils.toHuggingFaceHostOrNull
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Huggingface
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem

@Composable
internal fun HuggingFaceHostSettingItem(
    onValueChange: (String) -> Unit,
    shape: Shape = ShapeDefaults.bottom,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val settingsState = LocalSettingsState.current
    val host = settingsState.huggingFaceHost
    val title = stringResource(R.string.hugging_face_host)
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var value by rememberSaveable { mutableStateOf(host) }
    val validHost = value.toHuggingFaceHostOrNull()

    PreferenceItem(
        onClick = {
            value = host
            showDialog = true
        },
        title = title,
        subtitle = host,
        startIcon = Icons.Rounded.Huggingface,
        endIcon = Icons.Rounded.MiniEdit,
        shape = shape,
        modifier = modifier
    )

    EnhancedAlertDialog(
        visible = showDialog,
        onDismissRequest = { showDialog = false },
        icon = { Icon(Icons.Rounded.Huggingface, null) },
        title = { Text(title, textAlign = TextAlign.Center) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.hugging_face_host_sub),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = value,
                    onValueChange = { value = it },
                    placeholder = {
                        Text(
                            text = DEFAULT_HF_HOST,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        textAlign = TextAlign.Center
                    ),
                    shape = ShapeDefaults.default,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri
                    ),
                    isError = value.isNotBlank() && validHost == null
                )
            }
        },
        dismissButton = {
            EnhancedButton(
                onClick = { value = DEFAULT_HF_HOST },
                enabled = value != DEFAULT_HF_HOST,
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(R.string.reset))
            }
        },
        confirmButton = {
            EnhancedButton(
                enabled = validHost != null,
                containerColor = MaterialTheme.colorScheme.primary,
                onClick = {
                    validHost?.let(onValueChange)
                    showDialog = false
                }
            ) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}