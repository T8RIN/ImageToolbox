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

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Opacity
import com.t8rin.imagetoolbox.core.resources.icons.Texture
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.LocalAppBackgroundGradientPreview
import com.t8rin.imagetoolbox.core.ui.theme.LocalAppBackgroundTransparency
import com.t8rin.imagetoolbox.core.ui.theme.drawable
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.buttons.MediaCheckBox
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.GradientGeometrySelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shapeByInteraction
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.palette_selection.GradientPaletteSelector
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import kotlin.math.roundToInt

@Composable
internal fun AppBackgroundSettingItem(
    onValueChange: ((AppBackground) -> AppBackground) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    shape: Shape = ShapeDefaults.bottom,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val value = LocalSettingsState.current.appBackground

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier.container(
            shape = shapeByInteraction(
                shape = shape,
                pressedShape = ShapeDefaults.pressed,
                interactionSource = interactionSource
            ),
            resultPadding = 0.dp
        )
    ) {
        PreferenceRowSwitch(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.app_background),
            subtitle = stringResource(
                if (value.isEnabled && value.mode == AppBackground.Mode.Photo) value.photo.title
                else R.string.app_background_sub
            ),
            startIcon = Icons.Outlined.Texture,
            checked = value.isEnabled,
            interactionSource = interactionSource,
            onClick = { enabled -> onValueChange { it.copy(isEnabled = enabled) } },
            drawContainer = false
        )
        AnimatedVisibility(visible = value.isEnabled) {
            ProvideContainerDefaults {
                Column(
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EnhancedButtonGroup(
                        entries = AppBackground.Mode.entries,
                        value = value.mode,
                        onValueChange = { mode -> onValueChange { it.copy(mode = mode) } },
                        title = null,
                        itemContent = {
                            Text(
                                stringResource(
                                    when (it) {
                                        AppBackground.Mode.Gradient -> R.string.gradient
                                        AppBackground.Mode.Photo -> R.string.app_background_photo
                                    }
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        isScrollable = false,
                        inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        activeButtonColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                    AppBackgroundTransparency(
                        savedValue = value.transparency,
                        onValueChange = onTransparencyChange
                    )
                    AnimatedContent(
                        targetState = value.mode,
                        modifier = Modifier.fillMaxWidth()
                    ) { mode ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            when (mode) {
                                AppBackground.Mode.Gradient -> {
                                    GradientPaletteSelector(
                                        value = value.gradient.palette,
                                        onValueChange = { palette ->
                                            onValueChange {
                                                it.copy(
                                                    gradient = it.gradient.copy(
                                                        palette = palette
                                                    )
                                                )
                                            }
                                        },
                                        shape = ShapeDefaults.center
                                    )
                                    val geometry = value.gradient.geometry
                                    val preview = LocalAppBackgroundGradientPreview.current
                                    LaunchedEffect(geometry) {
                                        if (preview.value == geometry) preview.value = null
                                    }
                                    DisposableEffect(preview) {
                                        onDispose { preview.value = null }
                                    }
                                    GradientGeometrySelector(
                                        value = preview.value ?: geometry,
                                        onValuePreview = { preview.value = it },
                                        onValueChange = { selection ->
                                            preview.value = selection.takeUnless { it == geometry }
                                            onValueChange {
                                                it.copy(gradient = selection.withPalette(it.gradient.palette))
                                            }
                                        },
                                        containerColor = Color.Unspecified
                                    )
                                }

                                AppBackground.Mode.Photo -> {
                                    AppBackgroundPhotos(
                                        value = value,
                                        onSelect = { photo -> onValueChange { it.copy(photo = photo) } }
                                    )
                                    ImageSelector(
                                        value = value.customPhoto,
                                        onValueChange = onPickPhoto,
                                        title = stringResource(R.string.app_background_custom_photo),
                                        subtitle = if (value.customPhoto != null) {
                                            stringResource(R.string.app_background_replace_photo)
                                        } else null,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = ShapeDefaults.bottom
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppBackgroundTransparency(
    savedValue: Float,
    onValueChange: (Float) -> Unit
) {
    val transparency = LocalAppBackgroundTransparency.current
    var dragging by remember(transparency) { mutableStateOf(false) }

    DisposableEffect(transparency) {
        onDispose {
            if (dragging) transparency.floatValue = savedValue
        }
    }

    EnhancedSliderItem(
        value = (transparency.floatValue * 100).roundToInt(),
        title = stringResource(R.string.transparency),
        icon = Icons.Rounded.Opacity,
        valueRange = 0f..100f,
        valueSuffix = "%",
        internalStateTransformation = { it.roundToInt() },
        onValueChange = {
            dragging = true
            transparency.floatValue = it.roundToInt() / 100f
        },
        onValueChangeFinished = {
            dragging = false
            onValueChange(it.roundToInt() / 100f)
        },
        shape = ShapeDefaults.top
    )
}

@Composable
private fun AppBackgroundPhotos(
    value: AppBackground,
    onSelect: (AppBackground.Photo) -> Unit
) {
    val photos = AppBackground.Photo.entries.filter {
        it.drawable != null || value.customPhoto != null
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.container(
            shape = ShapeDefaults.center,
            resultPadding = 8.dp
        )
    ) {
        photos.forEach { photo ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(max = 112.dp)
                    .aspectRatio(2f / 3f)
                    .clip(ShapeDefaults.extraSmall)
                    .hapticsClickable { onSelect(photo) }
            ) {
                Picture(
                    model = photo.drawable ?: value.customPhoto,
                    modifier = Modifier.matchParentSize()
                )
                BoxAnimatedVisibility(
                    visible = photo == value.photo,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    MediaCheckBox(
                        isChecked = true,
                        checkedColor = MaterialTheme.colorScheme.primaryFixed,
                        modifier = Modifier.background(
                            color = MaterialTheme.colorScheme.onPrimaryFixed,
                            shape = ShapeDefaults.circle
                        )
                    )
                }
            }
        }
    }
}

private val AppBackground.Photo.title: Int
    get() = when (this) {
        AppBackground.Photo.Coast -> R.string.app_background_coast
        AppBackground.Photo.Hills -> R.string.app_background_hills
        AppBackground.Photo.Mountains -> R.string.app_background_mountains
        AppBackground.Photo.Forest -> R.string.code_background_forest
        AppBackground.Photo.Sunset -> R.string.code_background_sunset
        AppBackground.Photo.Custom -> R.string.app_background_custom_photo
    }