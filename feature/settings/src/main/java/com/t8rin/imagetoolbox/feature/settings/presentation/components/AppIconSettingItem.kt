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

import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.HomeAndGarden
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.shapes.MaterialStarShape
import com.t8rin.imagetoolbox.core.resources.utils.animation.animateColorAsState
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBottomSheetDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerBorderColor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.other.GradientEdge
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRow
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem

@Composable
internal fun AppIconSettingItem(
    onValueChange: (AppIcon) -> Unit,
    onToggleUseThemedAppIcon: () -> Unit,
    shape: Shape = ShapeDefaults.bottom,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val settings = LocalSettingsState.current
    val value = settings.appIcon
    val themed = settings.useThemedAppIcon
    val title = stringResource(R.string.app_icon)
    val name = stringResource(value.title)
    var showPickerSheet by rememberSaveable { mutableStateOf(false) }

    PreferenceRow(
        modifier = modifier,
        shape = shape,
        title = title,
        subtitle = name,
        onClick = { showPickerSheet = true },
        startIcon = Icons.Outlined.HomeAndGarden,
        endContent = {
            AppIconPreview(
                icon = value,
                size = 64.dp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    )

    EnhancedModalBottomSheet(
        visible = showPickerSheet,
        onDismiss = { showPickerSheet = it },
        title = {
            TitleItem(
                icon = Icons.Outlined.HomeAndGarden,
                text = title,
                subtitle = name
            )
        },
        confirmButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { showPickerSheet = false }
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        val showSwitch = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        if (showSwitch) {
            PreferenceRowSwitch(
                title = stringResource(R.string.themed_app_icon),
                containerColor = animateColorAsState(
                    if (themed) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer
                ).value,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(EnhancedBottomSheetDefaults.containerBackground)
                    .padding(start = 16.dp, top = 20.dp, bottom = 8.dp, end = 16.dp),
                shape = ShapeDefaults.extremeLarge,
                checked = themed,
                startIcon = Icons.Outlined.Palette,
                onClick = { onToggleUseThemedAppIcon() }
            )
        }

        Box {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(68.dp),
                state = rememberLazyGridState(
                    initialFirstVisibleItemIndex = value.ordinal
                ),
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(16.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                items(
                    items = AppIcon.entries,
                    key = AppIcon::name
                ) { icon ->
                    val selected = icon == value

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .container(
                                color = selectableContainerColor(selected),
                                borderColor = selectableContainerBorderColor(selected),
                                resultPadding = 0.dp
                            )
                            .hapticsClickable { onValueChange(icon) },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(targetState = themed) { isThemed ->
                            AppIconPreview(
                                icon = icon,
                                size = 48.dp,
                                shape = AppIconShape,
                                themed = isThemed
                            )
                        }
                    }
                }
            }

            if (showSwitch) {
                GradientEdge(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp),
                    startColor = EnhancedBottomSheetDefaults.containerColor,
                    endColor = Color.Transparent
                )
            }
        }
    }
}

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
        Picture(
            model = drawable ?: painterResource(
                if (icon == AppIcon.Default) R.drawable.ic_launcher_foreground
                else R.drawable.it_logo_monochrome
            ),
            modifier = Modifier.requiredSize(size * 1.5f),
            colorFilter = if (useThemed) {
                ColorFilter.tint(colorResource(R.color.onPrimary))
            } else null,
            shimmerEnabled = false,
            crossfadeEnabled = false,
            showTransparencyChecker = false
        )
    }
}

private val AppIconShape = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    val mask = AdaptiveIconDrawable(null, null).iconMask.asComposePath()
    GenericShape { size, _ ->
        addPath(mask)
        transform(
            Matrix().apply {
                scale(
                    x = size.width / 100f,
                    y = size.height / 100f
                )
            }
        )
    }
} else CircleShape