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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BlurLinear
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container

@Composable
internal fun VideoBackgroundControls(
    blurred: Boolean,
    radius: Int,
    color: Int,
    onBlurredChange: (Boolean) -> Unit,
    onRadiusChange: (Int) -> Unit,
    onColorChange: (Int) -> Unit
) {
    EnhancedButtonGroup(
        items = listOf(stringResource(R.string.color), stringResource(R.string.blur)),
        title = stringResource(R.string.screenshot_framing_background),
        selectedIndex = if (blurred) 1 else 0,
        onIndexChange = { onBlurredChange(it == 1) },
        isScrollable = false,
        modifier = Modifier
            .fillMaxWidth()
            .container(ShapeDefaults.extraLarge)
    )
    AnimatedContent(
        targetState = blurred,
        modifier = Modifier.fillMaxWidth()
    ) { useBlur ->
        if (useBlur) {
            VideoIntSlider(
                title = stringResource(R.string.blur_radius),
                icon = Icons.Outlined.BlurLinear,
                value = radius,
                range = 1..50,
                onChange = onRadiusChange
            )
        } else {
            ColorRowSelector(
                value = Color(color),
                onValueChange = { onColorChange(it.toArgb()) },
                allowAlpha = false,
                modifier = Modifier.container(shape = ShapeDefaults.extraLarge)
            )
        }
    }
}