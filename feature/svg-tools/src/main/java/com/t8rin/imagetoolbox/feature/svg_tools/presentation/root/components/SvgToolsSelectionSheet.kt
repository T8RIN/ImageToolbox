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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.root.components

import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.components.SvgToolsGrid
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.components.svgTools

@Composable
internal fun SvgToolsSelectionSheet(
    uris: List<Uri>,
    onDismiss: () -> Unit,
    onNavigate: (Screen) -> Unit
) {
    EnhancedModalBottomSheet(
        visible = uris.isNotEmpty(),
        onDismiss = { onDismiss() },
        title = {
            TitleItem(
                text = stringResource(R.string.pick_files),
                icon = Icons.Rounded.FileOpen
            )
        },
        confirmButton = {
            EnhancedButton(
                onClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        val tools = remember(uris) { SvgToolsScreen.options(uris) }
        SvgToolsGrid(isSheet = true) {
            svgTools(tools) {
                onDismiss()
                onNavigate(it)
            }
        }
    }
}