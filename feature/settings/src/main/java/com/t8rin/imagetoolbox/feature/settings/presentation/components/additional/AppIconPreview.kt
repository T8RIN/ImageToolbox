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

package com.t8rin.imagetoolbox.feature.settings.presentation.components.additional

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.shapes.MaterialStarShape
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState

@Composable
internal fun AppIconPreview(
    icon: AppIcon,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialStarShape,
    themed: Boolean = LocalSettingsState.current.useThemedAppIcon
) {
    val useThemed = themed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val drawable = if (useThemed) icon.monochromeDrawable else icon.previewDrawable
    val background = if (useThemed || icon == AppIcon.Default) {
        colorResource(R.color.ic_launcher_background)
    } else Color.Transparent

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        val iconModifier = Modifier.requiredSize(size * 1.5f)
        val tint = if (useThemed) ColorFilter.tint(colorResource(R.color.onPrimary)) else null
        if (drawable == null) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = iconModifier,
                colorFilter = tint
            )
        } else {
            AsyncImage(
                model = drawable,
                contentDescription = null,
                modifier = iconModifier,
                contentScale = ContentScale.Crop,
                colorFilter = tint
            )
        }
    }
}