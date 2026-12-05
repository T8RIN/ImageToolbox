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

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.asPainter
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Scale
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BlurCircular
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.Opacity
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Texture
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.LocalAppBackgroundBlurRadius
import com.t8rin.imagetoolbox.core.ui.theme.LocalAppBackgroundGradientPreview
import com.t8rin.imagetoolbox.core.ui.theme.LocalAppBackgroundTransparency
import com.t8rin.imagetoolbox.core.ui.theme.resourceId
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.buttons.MediaCheckBox
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.GradientGeometrySelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shapeByInteraction
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.palette_selection.GradientPaletteSelector
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import kotlinx.coroutines.Dispatchers
import kotlin.math.roundToInt

@Composable
internal fun AppBackgroundSettingItem(
    isImportingPhoto: Boolean,
    onValueChange: ((AppBackground) -> AppBackground) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onBlurRadiusChange: (Int) -> Unit,
    onUseBackgroundColorsChange: (Boolean) -> Unit,
    shape: Shape = ShapeDefaults.bottom,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp),
    photoPreviews: List<State<Painter?>> = rememberAppBackgroundPhotoPreviews(
        LocalSettingsState.current.appBackground.run { isEnabled && mode == AppBackground.Mode.Photo }
    )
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
                    val transparency = LocalAppBackgroundTransparency.current
                    AppBackgroundSlider(
                        title = stringResource(R.string.transparency),
                        icon = Icons.Rounded.Opacity,
                        value = { (transparency.floatValue * 100).roundToInt() },
                        onPreview = { transparency.floatValue = it / 100f },
                        onCancel = { transparency.floatValue = value.transparency },
                        onValueChange = { onTransparencyChange(it / 100f) },
                        range = 0..100,
                        suffix = "%",
                        shape = ShapeDefaults.top
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val blurRadius = LocalAppBackgroundBlurRadius.current
                        AppBackgroundSlider(
                            title = stringResource(R.string.blur_radius),
                            icon = Icons.Outlined.BlurCircular,
                            value = { blurRadius.intValue },
                            onPreview = { blurRadius.intValue = it },
                            onCancel = { blurRadius.intValue = value.blurRadius },
                            onValueChange = onBlurRadiusChange,
                            range = AppBackground.BlurRadiusRange,
                            suffix = " Dp",
                            shape = ShapeDefaults.center
                        )
                    }
                    PreferenceRowSwitch(
                        title = stringResource(R.string.app_background_palette),
                        subtitle = stringResource(R.string.app_background_palette_sub),
                        startIcon = Icons.Outlined.Palette,
                        checked = value.useBackgroundColors,
                        onClick = onUseBackgroundColorsChange,
                        shape = ShapeDefaults.center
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
                                        selected = value.photo,
                                        customPhoto = value.customPhoto,
                                        previews = photoPreviews,
                                        onSelect = { photo -> onValueChange { it.copy(photo = photo) } }
                                    )
                                    AppBackgroundPhotoSelector(
                                        photo = value.customPhoto,
                                        isImportingPhoto = isImportingPhoto,
                                        onPickPhoto = onPickPhoto,
                                        onRemovePhoto = {
                                            onValueChange {
                                                it.copy(
                                                    customPhoto = null,
                                                    photo = if (it.photo == AppBackground.Photo.Custom) {
                                                        AppBackground.Photo.Coast
                                                    } else {
                                                        it.photo
                                                    }
                                                )
                                            }
                                        }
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
private fun AppBackgroundSlider(
    title: String,
    icon: ImageVector,
    value: () -> Int,
    onPreview: (Int) -> Unit,
    onCancel: () -> Unit,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    suffix: String,
    shape: Shape
) {
    var dragging by remember { mutableStateOf(false) }
    val cancelPreview by rememberUpdatedState(onCancel)
    DisposableEffect(Unit) {
        onDispose { if (dragging) cancelPreview() }
    }

    EnhancedSliderItem(
        value = value(),
        title = title,
        icon = icon,
        valueRange = range.first.toFloat()..range.last.toFloat(),
        valueSuffix = suffix,
        internalStateTransformation = { it.roundToInt() },
        onValueChange = {
            dragging = true
            onPreview(it.roundToInt())
        },
        onValueChangeFinished = {
            dragging = false
            onValueChange(it.roundToInt())
        },
        shape = shape
    )
}

@Composable
private fun AppBackgroundPhotoSelector(
    photo: String?,
    isImportingPhoto: Boolean,
    onPickPhoto: (Uri) -> Unit,
    onRemovePhoto: () -> Unit
) {
    val hasPhoto = photo != null
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
    ) {
        ImageSelector(
            value = photo,
            isLoading = isImportingPhoto,
            onValueChange = onPickPhoto,
            title = stringResource(R.string.app_background_custom_photo),
            subtitle = if (hasPhoto) stringResource(R.string.app_background_replace_photo) else null,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = if (hasPhoto) ShapeDefaults.bottomStart else ShapeDefaults.bottom
        )
        AnimatedVisibility(
            visible = hasPhoto
        ) {
            val shape = ShapeDefaults.bottomEnd
            EnhancedIconButton(
                onClick = onRemovePhoto,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(40.dp),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                shape = shape,
                forceMinimumInteractiveComponentSize = false
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
private fun AppBackgroundPhotos(
    selected: AppBackground.Photo,
    customPhoto: String?,
    previews: List<State<Painter?>>,
    onSelect: (AppBackground.Photo) -> Unit
) {
    val photoRows = remember {
        AppBackground.Photo.entries
            .filter { it != AppBackground.Photo.Custom }
            .chunked(5)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .container(
                shape = ShapeDefaults.center,
                resultPadding = 8.dp
            )
            .then(if (customPhoto == null) Modifier else Modifier.height(IntrinsicSize.Max))
    ) {
        Column(
            modifier = Modifier.weight(5f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            photoRows.forEach { photos ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    photos.forEach { photo ->
                        AppBackgroundPhoto(
                            preview = previews[photo.ordinal],
                            selected = photo == selected,
                            onClick = { onSelect(photo) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = BackgroundPhotoPreviewHeight),
                            aspectRatio = 2f / 3f
                        )
                    }
                }
            }
        }
        if (customPhoto != null) {
            AppBackgroundPhoto(
                customPhoto = customPhoto,
                selected = selected == AppBackground.Photo.Custom,
                onClick = { onSelect(AppBackground.Photo.Custom) },
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun AppBackgroundPhoto(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    aspectRatio: Float? = null,
    preview: State<Painter?>? = null,
    customPhoto: String? = null
) {
    Box(
        modifier = modifier
            .clip(ShapeDefaults.extraSmall)
            .hapticsClickable(onClick = onClick)
    ) {
        aspectRatio?.let {
            Spacer(Modifier.aspectRatio(it))
        }

        if (preview == null) {
            val context = LocalContext.current
            val request = remember(context, customPhoto) {
                ImageRequest.Builder(context)
                    .data(customPhoto)
                    .precision(Precision.INEXACT)
                    .decoderCoroutineContext(BackgroundPhotoPreviewDispatcher)
                    .allowHardware(true)
                    .crossfade(false)
                    .build()
            }
            Picture(
                model = request,
                modifier = Modifier.matchParentSize()
            )
        } else {
            val painter by preview
            Box(Modifier
                .matchParentSize()
                .shimmer(painter == null)) {
                painter?.let {
                    Image(
                        painter = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
        }

        BoxAnimatedVisibility(
            visible = selected,
            modifier = Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.TopEnd)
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

@Composable
internal fun rememberAppBackgroundPhotoPreviews(enabled: Boolean): List<State<Painter?>> {
    val context = LocalContext.current
    val previewSize = with(LocalDensity.current) { BackgroundPhotoPreviewHeight.roundToPx() }
    val previews = remember(context, previewSize) {
        List(AppBackground.Photo.entries.size) { mutableStateOf<Painter?>(null) }
    }
    LaunchedEffect(previews, enabled) {
        if (!enabled) return@LaunchedEffect
        withFrameNanos { }
        val loader = context.imageLoader
        for (photo in AppBackground.Photo.entries) {
            val resourceId = photo.resourceId ?: continue
            val preview = previews[photo.ordinal]
            if (preview.value != null) continue
            val result = loader.execute(backgroundPhotoRequest(context, resourceId, previewSize))
            if (result is SuccessResult) {
                preview.value = result.image.asPainter(context, FilterQuality.None)
            }
        }
    }
    return previews
}

private fun backgroundPhotoRequest(
    context: Context,
    resourceId: Int,
    previewSize: Int
): ImageRequest = ImageRequest.Builder(context)
    .data(resourceId)
    .size(previewSize)
    // JPEG XL decodes within this square. Crop the cached bitmap when drawing it.
    .scale(Scale.FIT)
    .precision(Precision.INEXACT)
    .memoryCacheKeyExtra("appBackgroundPreviewSize", previewSize.toString())
    .decoderCoroutineContext(BackgroundPhotoPreviewDispatcher)
    .allowHardware(true)
    .build()

private val BackgroundPhotoPreviewHeight = 112.dp
private val BackgroundPhotoPreviewDispatcher = Dispatchers.Default.limitedParallelism(2)

private val AppBackground.Photo.title: Int
    get() = when (this) {
        AppBackground.Photo.Coast -> R.string.app_background_coast
        AppBackground.Photo.Hills -> R.string.app_background_hills
        AppBackground.Photo.Mountains -> R.string.app_background_mountains
        AppBackground.Photo.Forest -> R.string.code_background_forest
        AppBackground.Photo.Sunset -> R.string.code_background_sunset
        AppBackground.Photo.Desert -> R.string.code_background_desert_sun
        AppBackground.Photo.Arctic -> R.string.winter
        AppBackground.Photo.CherryBlossom -> R.string.app_background_cherry_blossom
        AppBackground.Photo.Aurora -> R.string.code_background_northern_lights
        AppBackground.Photo.Waterfall -> R.string.app_background_waterfall
        AppBackground.Photo.Custom -> R.string.app_background_custom_photo
    }