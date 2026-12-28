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

package com.t8rin.imagetoolbox.core.ui.widget.controls.selection

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.TransparencyCheckerMode
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container

@Composable
fun TransparencyCheckerModeSelector(
    value: TransparencyCheckerMode,
    onValueChange: (TransparencyCheckerMode) -> Unit,
    modifier: Modifier = Modifier
) {
    EnhancedButtonGroup(
        title = stringResource(R.string.code_preview_background),
        items = listOf(
            stringResource(R.string.dark),
            stringResource(R.string.auto),
            stringResource(R.string.light)
        ),
        selectedIndex = value.ordinal,
        onIndexChange = { onValueChange(TransparencyCheckerMode.entries[it]) },
        isScrollable = false,
        modifier = modifier
            .fillMaxWidth()
            .container(ShapeDefaults.extraLarge)
    )
}