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

package com.t8rin.imagetoolbox.core.ui.widget.image

import android.content.pm.ActivityInfo
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import coil3.BitmapImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImageModelEqualityDelegate
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalAsyncImageModelEqualityDelegate
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.transformations
import coil3.transform.Transformation
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.findActivity
import com.t8rin.imagetoolbox.core.ui.utils.helper.Default
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker

@OptIn(ExperimentalCoilApi::class)
@Composable
fun Picture(
    model: Any?,
    modifier: Modifier = Modifier,
    transformations: List<Transformation>? = null,
    contentDescription: String? = null,
    shape: Shape = RectangleShape,
    contentScale: ContentScale = if (model.isCompose()) ContentScale.Fit else ContentScale.Crop,
    loading: @Composable ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    success: @Composable ((AsyncImagePainter.State.Success) -> Unit)? = null,
    error: @Composable ((AsyncImagePainter.State.Error) -> Unit)? = null,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = if (model is ImageVector) {
        ColorFilter.tint(LocalContentColor.current)
    } else null,
    filterQuality: FilterQuality = FilterQuality.Default,
    shimmerEnabled: Boolean = true,
    crossfadeEnabled: Boolean = true,
    allowHardware: Boolean = true,
    showTransparencyChecker: Boolean = true,
    isLoadingFromDifferentPlace: Boolean = false,
    enableUltraHDRSupport: Boolean = false,
    size: Int? = null,
    contentPadding: PaddingValues = PaddingValues(),
    onHdrGainmapChanged: ((Boolean) -> Unit)? = null
) {
    CompositionLocalProvider(
        LocalAsyncImageModelEqualityDelegate provides AsyncImageModelEqualityDelegate.AllProperties
    ) {
        when (model) {
            is ImageBitmap -> {
                if (enableUltraHDRSupport && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    PictureHdrMode(model.asAndroidBitmap().hasGainmap(), onHdrGainmapChanged)
                }
                Image(
                    bitmap = model,
                    contentDescription = contentDescription,
                    modifier = modifier,
                    alignment = alignment,
                    contentScale = contentScale,
                    alpha = alpha,
                    colorFilter = colorFilter,
                    filterQuality = filterQuality
                )
            }

            is Painter -> {
                Image(
                    painter = model,
                    contentDescription = contentDescription,
                    modifier = modifier,
                    alignment = alignment,
                    contentScale = contentScale,
                    alpha = alpha,
                    colorFilter = colorFilter
                )
            }

            is ImageVector -> {
                Image(
                    imageVector = model,
                    contentDescription = contentDescription ?: model.name,
                    modifier = modifier,
                    alignment = alignment,
                    contentScale = contentScale,
                    alpha = alpha,
                    colorFilter = colorFilter
                )
            }

            else -> {
                CoilPicture(
                    model = model,
                    modifier = modifier,
                    transformations = transformations,
                    contentDescription = contentDescription,
                    shape = shape,
                    contentScale = contentScale,
                    loading = loading,
                    success = success,
                    error = error,
                    onLoading = onLoading,
                    onSuccess = onSuccess,
                    onError = onError,
                    onState = onState,
                    alignment = alignment,
                    alpha = alpha,
                    colorFilter = colorFilter,
                    filterQuality = filterQuality,
                    shimmerEnabled = shimmerEnabled,
                    crossfadeEnabled = crossfadeEnabled,
                    allowHardware = allowHardware,
                    showTransparencyChecker = showTransparencyChecker,
                    isLoadingFromDifferentPlace = isLoadingFromDifferentPlace,
                    enableUltraHDRSupport = enableUltraHDRSupport,
                    onHdrGainmapChanged = onHdrGainmapChanged,
                    size = size,
                    contentPadding = contentPadding
                )
            }
        }
    }
}

@Composable
private fun CoilPicture(
    model: Any?,
    modifier: Modifier,
    transformations: List<Transformation>?,
    contentDescription: String?,
    shape: Shape,
    contentScale: ContentScale,
    loading: @Composable ((AsyncImagePainter.State.Loading) -> Unit)?,
    success: @Composable ((AsyncImagePainter.State.Success) -> Unit)?,
    error: @Composable ((AsyncImagePainter.State.Error) -> Unit)?,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)?,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)?,
    onError: ((AsyncImagePainter.State.Error) -> Unit)?,
    onState: ((AsyncImagePainter.State) -> Unit)?,
    alignment: Alignment,
    alpha: Float,
    colorFilter: ColorFilter?,
    filterQuality: FilterQuality,
    shimmerEnabled: Boolean,
    crossfadeEnabled: Boolean,
    allowHardware: Boolean,
    showTransparencyChecker: Boolean,
    isLoadingFromDifferentPlace: Boolean,
    enableUltraHDRSupport: Boolean,
    onHdrGainmapChanged: ((Boolean) -> Unit)?,
    size: Int?,
    contentPadding: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    val hasStateContent = loading != null || success != null || error != null

    var errorOccurred by rememberSaveable { mutableStateOf(false) }

    var shimmerVisible by rememberSaveable { mutableStateOf(true) }

    var painterState by remember { mutableStateOf<AsyncImagePainter.State?>(null) }

    var isSuccess by remember { mutableStateOf(false) }

    val request = model as? ImageRequest
        ?: remember(
            context,
            model,
            crossfadeEnabled,
            allowHardware,
            transformations,
            size
        ) {
            ImageRequest.Builder(context)
                .data(model)
                .crossfade(crossfadeEnabled)
                .allowHardware(allowHardware)
                .transformations(transformations.orEmpty())
                .apply {
                    size?.let { size(it) }
                }
                .build()
        }

    var hasGainmap by remember(request) { mutableStateOf<Boolean?>(null) }

    if (enableUltraHDRSupport && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        PictureHdrMode(
            hasGainmap = hasGainmap,
            onHdrGainmapChanged = onHdrGainmapChanged
        )
    }

    val imageModifier = modifier
        .clip(shape)
        .then(
            if (!LocalInspectionMode.current) {
                Modifier
                    .then(
                        if (showTransparencyChecker && !shimmerVisible && isSuccess) {
                            Modifier.transparencyChecker()
                        } else Modifier
                    )
                    .then(if (shimmerEnabled) Modifier.shimmer(shimmerVisible || isLoadingFromDifferentPlace) else Modifier)
            } else {
                Modifier
            }
        )
        .padding(contentPadding)

    Box(modifier = imageModifier) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            onState = {
                isSuccess = it is AsyncImagePainter.State.Success
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    hasGainmap = when (it) {
                        is AsyncImagePainter.State.Success ->
                            (it.result.image as? BitmapImage)?.bitmap?.hasGainmap() == true

                        is AsyncImagePainter.State.Error -> false
                        else -> null
                    }
                }

                painterState = if (hasStateContent) it else null

                when (it) {
                    is AsyncImagePainter.State.Loading -> {
                        shimmerVisible = true
                        onLoading?.invoke(it)
                        onState?.invoke(it)
                    }

                    is AsyncImagePainter.State.Success -> {
                        shimmerVisible = false
                        onSuccess?.invoke(it)
                        onState?.invoke(it)
                    }

                    is AsyncImagePainter.State.Error -> {
                        if (error != null) shimmerVisible = false
                        onError?.invoke(it)
                        onState?.invoke(it)
                        errorOccurred = true
                    }

                    else -> onState?.invoke(it)
                }
            },
            alignment = alignment,
            contentScale = contentScale,
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = filterQuality,
            modifier = Modifier.matchParentSize()
        )

        if (hasStateContent) {
            Box(Modifier.matchParentSize()) {
                when (val state = painterState) {
                    is AsyncImagePainter.State.Loading -> loading?.invoke(state)
                    is AsyncImagePainter.State.Success -> success?.invoke(state)
                    is AsyncImagePainter.State.Error -> error?.invoke(state)
                    else -> Unit
                }
            }
        }
    }

    //Needed for triggering recomposition
    LaunchedEffect(errorOccurred) {
        if (errorOccurred && error == null) {
            shimmerVisible = false
            shimmerVisible = true
            errorOccurred = false
        }
    }
}

@Composable
fun rememberPictureHdrMode(visible: Boolean): (Boolean) -> Unit {
    val hasGainmap = remember(visible) { mutableStateOf(false) }
    if (visible && LocalSettingsState.current.autoHdrEnabled) HdrWindowMode(hasGainmap.value)
    return remember(hasGainmap) { { hasGainmap.value = it } }
}

@Composable
private fun PictureHdrMode(hasGainmap: Boolean?, onHdrGainmapChanged: ((Boolean) -> Unit)?) {
    if (onHdrGainmapChanged == null) {
        HdrWindowMode(hasGainmap)
    } else if (hasGainmap != null) {
        SideEffect { onHdrGainmapChanged(hasGainmap) }
    }
}

@Composable
private fun HdrWindowMode(hasGainmap: Boolean?) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return

    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        ?: LocalContext.current.findActivity()?.window ?: return
    val originalColorMode = remember(window) { window.colorMode }
    DisposableEffect(window) {
        onDispose {
            if (window.colorMode != originalColorMode) window.colorMode = originalColorMode
        }
    }
    if (hasGainmap != null) {
        val colorMode = if (hasGainmap) ActivityInfo.COLOR_MODE_HDR else originalColorMode
        SideEffect {
            if (window.colorMode != colorMode) window.colorMode = colorMode
        }
    }
}

private fun Any?.isCompose(): Boolean =
    this is Painter || this is ImageVector || this is ImageBitmap