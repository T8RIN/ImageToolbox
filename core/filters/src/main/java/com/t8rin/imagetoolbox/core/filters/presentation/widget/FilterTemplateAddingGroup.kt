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

package com.t8rin.imagetoolbox.core.filters.presentation.widget

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.QrCodeScanner
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberBarcodeScanner
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton

@Composable
internal fun FilterTemplateAddingGroup(
    component: FilterTemplateCreationSheetComponent,
    onAddTemplateFilterFromString: (string: String) -> Unit,
    onAddTemplateFilterFromUri: (uri: String) -> Unit
) {
    var showFilterTemplateCreationSheet by rememberSaveable {
        mutableStateOf(false)
    }

    FilterTemplateAddingGroup(
        onAddTemplateFilterFromString = onAddTemplateFilterFromString,
        onAddTemplateFilterFromUri = onAddTemplateFilterFromUri,
        onCreate = { showFilterTemplateCreationSheet = true }
    )

    FilterTemplateCreationSheet(
        visible = showFilterTemplateCreationSheet,
        onDismiss = { showFilterTemplateCreationSheet = false },
        component = component
    )
}

@Composable
fun FilterTemplateAddingGroup(
    onAddTemplateFilterFromString: (String) -> Unit,
    onAddTemplateFilterFromUri: (String) -> Unit,
    onCreate: () -> Unit
) {
    val scanner = rememberBarcodeScanner {
        onAddTemplateFilterFromString(it.raw)
    }

    val importFromFileLauncher = rememberFilePicker { uri: Uri ->
        onAddTemplateFilterFromUri(uri.toString())
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
    ) {
        EnhancedIconButton(
            onClick = scanner::scan,
            containerColor = MaterialTheme.colorScheme.tertiary
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = "Scan QR"
            )
        }
        EnhancedIconButton(
            onClick = importFromFileLauncher::pickFile,
            containerColor = MaterialTheme.colorScheme.secondary
        ) {
            Icon(
                imageVector = Icons.Outlined.FileOpen,
                contentDescription = "Import From File"
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        EnhancedButton(
            onClick = onCreate,
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Text(stringResource(R.string.create_new))
        }
    }
}