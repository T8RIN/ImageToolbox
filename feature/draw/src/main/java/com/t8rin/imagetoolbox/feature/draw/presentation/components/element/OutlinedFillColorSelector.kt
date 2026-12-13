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

package com.t8rin.imagetoolbox.feature.draw.presentation.components.element

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FormatColorFill
import com.t8rin.imagetoolbox.core.ui.utils.helper.toColor
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorAndGradientSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.updateOutlined
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.updateOutlinedGradientGeometry

@Composable
internal fun OutlinedFillColorSelector(
    value: DrawPathMode,
    onValueChange: (DrawPathMode) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = ShapeDefaults.default
) {
    ColorAndGradientSelector(
        value = value.outlinedFillColor?.toColor(),
        onValueChange = { onValueChange(value.updateOutlined(it)) },
        onNullClick = { onValueChange(value.updateOutlined(null)) },
        gradientPalette = value.outlinedFillGradientPalette,
        onGradientPaletteChange = {
            onValueChange(value.updateOutlined(fillGradientPalette = it))
        },
        gradientGeometry = value.outlinedFillGradientGeometry,
        onGradientGeometryChange = {
            onValueChange(value.updateOutlinedGradientGeometry(it))
        },
        title = stringResource(R.string.fill_color),
        icon = Icons.Rounded.FormatColorFill,
        allowAlpha = true,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = shape
    )
}