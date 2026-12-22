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

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.feature.ai_tools.data.ModelMigration

@Composable
fun ModelMigrationDialog() {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = ModelMigration.shouldNotify()
    }

    fun dismiss() {
        visible = false
        ModelMigration.dismiss()
    }

    EnhancedAlertDialog(
        visible = visible,
        onDismissRequest = ::dismiss,
        title = { Text(stringResource(R.string.help_category_ai_models)) },
        text = { Text(stringResource(R.string.litert_migration)) },
        icon = { Icon(Icons.Outlined.Neurology, null) },
        confirmButton = {
            EnhancedButton(onClick = ::dismiss) {
                Text(stringResource(R.string.understood))
            }
        }
    )
}