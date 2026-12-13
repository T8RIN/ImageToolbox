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

package com.t8rin.imagetoolbox.core.ui.widget.dialogs

import android.content.Context
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.GooglePlay
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.checkDocumentScannerAvailability
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.utils.appContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun PlayServicesDialog() {
    val scope = rememberCoroutineScope()
    var isClosed by rememberSaveable { mutableStateOf(false) }
    var visible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = !checkDocumentScannerAvailability() &&
                appContext.dataStore.data.first()[NOT_SHOW_AGAIN] != true
    }

    EnhancedAlertDialog(
        visible = visible && !isClosed,
        onDismissRequest = { isClosed = true },
        icon = { Icon(Icons.Rounded.GooglePlay, null) },
        title = { Text(stringResource(R.string.google_play_services)) },
        text = { Text(stringResource(R.string.play_services_unavailable)) },
        dismissButton = {
            EnhancedButton(
                onClick = {
                    isClosed = true
                    scope.launch {
                        appContext.dataStore.edit { it[NOT_SHOW_AGAIN] = true }
                    }
                },
                containerColor = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(stringResource(R.string.dismiss_forever))
            }
        },
        confirmButton = {
            EnhancedButton(
                onClick = { isClosed = true }
            ) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}

private val Context.dataStore by preferencesDataStore("play_services")
private val NOT_SHOW_AGAIN = booleanPreferencesKey("NOT_SHOW_AGAIN")
