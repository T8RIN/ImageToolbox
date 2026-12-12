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

package com.t8rin.imagetoolbox.feature.compare.presentation

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.dynamic.theme.LocalDynamicThemeState
import com.t8rin.dynamic.theme.extractPrimaryColor
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AddPhotoAlt
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButton
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.preferences.DownloadablePreferenceRowSwitch
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareAnimationSheet
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareScreenContent
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareScreenTopAppBar
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareShareSheet
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareType
import com.t8rin.imagetoolbox.feature.compare.presentation.components.model.ifNotEmpty
import com.t8rin.imagetoolbox.feature.compare.presentation.screenLogic.CompareComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext


@Composable
fun CompareContent(
    component: CompareComponent
) {
    val settingsState = LocalSettingsState.current

    val themeState = LocalDynamicThemeState.current
    val allowChangeColor = settingsState.allowChangeColorByImage

    LaunchedEffect(component.bitmapData, allowChangeColor) {
        component.bitmapData?.ifNotEmpty { before, after ->
            if (allowChangeColor) {
                delay(100L) //delay to perform screen rotation
                val color = withContext(component.defaultDispatcher) {
                    after.image.extractPrimaryColor()
                        .blend(before.image.extractPrimaryColor(), 0.5f)
                }
                themeState.updateColor(color)
            }
        }
    }

    val imagePicker = rememberImagePicker { uris: List<Uri> ->
        if (uris.size != 2) {
            AppToastHost.showFailureToast(R.string.pick_two_images)
        } else {
            component.updateUris(
                uris = uris[0] to uris[1]
            )
        }
    }

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = component.initialComparableUris != null
    )

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val isPortrait by isPortraitOrientationAsState()

    var showShareSheet by rememberSaveable { mutableStateOf(false) }
    var showAnimationSheet by rememberSaveable { mutableStateOf(false) }
    var isLabelsEnabled by rememberSaveable {
        mutableStateOf(true)
    }

    Box {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CompareScreenTopAppBar(
                    imageNotPicked = component.bitmapData == null,
                    scrollBehavior = scrollBehavior,
                    onNavigationIconClick = component.onGoBack,
                    onShareButtonClick = {
                        showShareSheet = true
                    },
                    onSwapImagesClick = component::swap,
                    onRotateImagesClick = component::rotate,
                    isShareButtonVisible = component.compareType == CompareType.Slide
                            || component.compareType == CompareType.PixelByPixel,
                    isImagesRotated = component.rotation == 90f,
                    titleWhenBitmapsPicked = stringResource(component.compareType.title),
                    isLabelsEnabled = isLabelsEnabled,
                    onToggleLabelsEnabled = { isLabelsEnabled = it },
                    isLabelsButtonVisible = component.compareType != CompareType.PixelByPixel
                )
            },
            contentWindowInsets = WindowInsets()
        ) { contentPadding ->
            val lpipsTitle = stringResource(R.string.lpips_distance)
            val lpipsLabel = component.lpipsScore?.let { "$lpipsTitle %.4f".format(it) }
            CompareScreenContent(
                bitmapData = component.bitmapData,
                compareType = component.compareType,
                onCompareTypeSelected = component::setCompareType,
                isPortrait = isPortrait,
                compareProgress = { component.compareProgress },
                onCompareProgressChange = component::setCompareProgress,
                imagePicker = imagePicker,
                isLabelsEnabled = isLabelsEnabled,
                lpipsLabel = lpipsLabel,
                lpipsSwitch = {
                    DownloadablePreferenceRowSwitch(
                        model = component.lpipsModel,
                        title = lpipsLabel ?: lpipsTitle,
                        subtitle = stringResource(R.string.lpips_distance_sub),
                        checked = component.measureLpips,
                        onClick = component::setMeasureLpips,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                pixelByPixelCompareState = component.pixelByPixelCompareState,
                onPixelByPixelCompareStateChange = component::updatePixelByPixelCompareState,
                createPixelByPixelTransformation = component::createPixelByPixelTransformation,
                contentPadding = contentPadding
            )
        }

        if (component.bitmapData == null) {
            var showOneTimeImagePickingDialog by rememberSaveable {
                mutableStateOf(false)
            }
            EnhancedFloatingActionButton(
                onClick = pickImage,
                onLongClick = {
                    showOneTimeImagePickingDialog = true
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .align(settingsState.fabAlignment),
                content = {
                    Spacer(Modifier.width(16.dp))
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlt,
                        contentDescription = stringResource(R.string.pick_image_alt)
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(stringResource(R.string.pick_image_alt))
                    Spacer(Modifier.width(16.dp))
                }
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Multiple,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        }
    }

    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        component.bitmapData,
        component.compareProgress,
        component.compareType,
        showShareSheet
    ) {
        value = null
        if (showShareSheet) {
            value = withContext(component.defaultDispatcher) {
                component.getImagePreview()
            }
        }
    }
    val transformations = remember(
        component.bitmapData,
        component.compareProgress,
        component.pixelByPixelCompareState,
        component.compareType,
        showShareSheet
    ) {
        if (component.compareType == CompareType.PixelByPixel && showShareSheet) {
            listOf(component.createPixelByPixelTransformation())
        } else emptyList()
    }
    CompareShareSheet(
        visible = showShareSheet,
        onVisibleChange = {
            showShareSheet = it
        },
        onSaveBitmap = { imageFormat, oneTimeSaveLocationUri ->
            component.saveBitmap(
                imageFormat = imageFormat,
                oneTimeSaveLocationUri = oneTimeSaveLocationUri
            )
            showShareSheet = false
        },
        onShare = { imageFormat ->
            component.shareBitmap(
                imageFormat = imageFormat
            )
            showShareSheet = false
        },
        onCopy = component::cacheCurrentImage,
        onAnimate = {
            showShareSheet = false
            showAnimationSheet = true
        },
        previewData = previewBitmap,
        transformations = transformations
    )

    CompareAnimationSheet(
        visible = showAnimationSheet,
        onVisibleChange = { showAnimationSheet = it },
        data = component.bitmapData,
        params = component.animationParams,
        onParamsChange = component::updateAnimationParams,
        onSave = {
            component.exportAnimation(share = false, oneTimeSaveLocationUri = it)
            showAnimationSheet = false
        },
        onShare = {
            component.exportAnimation(share = true)
            showAnimationSheet = false
        }
    )

    val animationProgress = component.animationProgress
    if (animationProgress != null) {
        LoadingDialog(
            visible = component.isImageLoading,
            progress = { animationProgress },
            onCancelLoading = component::cancelSaving
        )
    } else {
        LoadingDialog(
            visible = component.isImageLoading,
            onCancelLoading = component::cancelSaving
        )
    }
}