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

package com.t8rin.imagetoolbox.feature.watermark_detection.presentation

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageContainer
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.watermark_detection.presentation.screenLogic.WatermarkDetectionComponent
import com.t8rin.imagetoolbox.feature.watermarking.domain.HiddenWatermark
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.HiddenWatermarkInfo
import kotlinx.coroutines.launch

@Composable
fun WatermarkDetectionContent(
    component: WatermarkDetectionComponent
) {
    AutoContentBasedColors(model = component.selectedUri)

    val imagePicker = rememberImagePicker { uri: Uri ->
        component.setUri(uri)
    }
    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = component.initialUri != null
    )

    val isPortrait by isPortraitOrientationAsState()
    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var hiddenWatermarkPreviewUri by remember { mutableStateOf<Uri?>(null) }

    // 0 = AndroidWM (LSB / Frequency), 1 = Blind Watermark (DWT+DCT+SVD)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // AndroidWM params
    var androidWmMode by rememberSaveable { mutableIntStateOf(0) }
    var isExtractingAndroidWm by remember { mutableStateOf(false) }
    var androidWmSearched by remember { mutableStateOf(false) }
    var androidWmResult by remember { mutableStateOf<HiddenWatermark?>(null) }

    // blind_watermark decode params
    var passwordImg by rememberSaveable { mutableStateOf("1") }
    var passwordWm by rememberSaveable { mutableStateOf("1") }
    var extractMode by rememberSaveable { mutableIntStateOf(0) }
    var bitLength by rememberSaveable { mutableStateOf("64") }
    var wmWidth by rememberSaveable { mutableStateOf("64") }
    var wmHeight by rememberSaveable { mutableStateOf("64") }
    var isExtractingBlind by remember { mutableStateOf(false) }
    var extractedText by remember { mutableStateOf<String?>(null) }
    var extractedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extractError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    AdaptiveLayoutScreen(
        isLoading = component.isImageLoading,
        shouldDisableBackHandler = true,
        title = {
            TopAppBarTitle(
                title = stringResource(R.string.watermark_detection),
                input = component.selectedUri.takeIf { it != Uri.EMPTY },
                isLoading = component.isImageLoading,
                size = null
            )
        },
        onGoBack = component.onGoBack,
        topAppBarPersistentActions = {
            if (component.bitmap == null) TopAppBarEmoji()
            ZoomButton(
                onClick = { showZoomSheet = true },
                visible = component.bitmap != null
            )
        },
        actions = {},
        imagePreview = {
            ImageContainer(
                imageInside = isPortrait,
                showOriginal = false,
                previewBitmap = component.bitmap,
                originalBitmap = component.bitmap,
                isLoading = component.isImageLoading,
                shouldShowPreview = true
            )
        },
        controls = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                HiddenWatermarkInfo(
                    hiddenWatermark = component.currentHiddenWatermark,
                    isLoading = component.isCheckingHiddenWatermark,
                    onImageClick = { hiddenWatermarkPreviewUri = it.uri.toUri() }
                )

                EnhancedButtonGroup(
                    modifier = Modifier.container(shape = ShapeDefaults.large),
                    enabled = true,
                    title = null,
                    items = listOf(
                        "AndroidWM",
                        stringResource(R.string.blind_watermark_dwt)
                    ),
                    selectedIndex = selectedTab,
                    onIndexChange = { selectedTab = it },
                    inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .container(shape = ShapeDefaults.large)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "AndroidWM (LSB / Frequency)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        EnhancedButtonGroup(
                            modifier = Modifier.container(
                                shape = ShapeDefaults.large,
                                color = MaterialTheme.colorScheme.surface
                            ),
                            enabled = true,
                            title = null,
                            items = listOf(
                                stringResource(R.string.auto),
                                "LSB",
                                stringResource(R.string.frequency_domain)
                            ),
                            selectedIndex = androidWmMode,
                            onIndexChange = { androidWmMode = it },
                            inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        EnhancedButton(
                            enabled = component.bitmap != null && !isExtractingAndroidWm,
                            onClick = {
                                isExtractingAndroidWm = true
                                androidWmSearched = false
                                scope.launch {
                                    try {
                                        val isLsb = when (androidWmMode) {
                                            1 -> true
                                            2 -> false
                                            else -> null
                                        }
                                        androidWmResult = component.extractAndroidWm(isLsb)
                                        androidWmSearched = true
                                    } finally {
                                        isExtractingAndroidWm = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isExtractingAndroidWm) {
                                EnhancedLoadingIndicator()
                            } else {
                                Text(stringResource(R.string.extract))
                            }
                        }

                        if (androidWmSearched) {
                            when (val res = androidWmResult) {
                                is HiddenWatermark.Text -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .container(
                                                shape = ShapeDefaults.large,
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                            )
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(text = res.text, style = MaterialTheme.typography.bodyMedium)
                                        EnhancedButton(
                                            onClick = { Clipboard.copy(res.text) },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(stringResource(R.string.copy))
                                        }
                                    }
                                }
                                is HiddenWatermark.Image -> {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Picture(
                                            model = res.uri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(160.dp)
                                                .clip(ShapeDefaults.large)
                                                .clickable { hiddenWatermarkPreviewUri = res.uri.toUri() }
                                        )
                                        EnhancedButton(
                                            onClick = { component.shareUri(res.uri) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.share))
                                        }
                                    }
                                }
                                null -> {
                                    Text(
                                        text = stringResource(R.string.no_hidden_watermark_found),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .container(shape = ShapeDefaults.large)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.blind_watermark_dwt),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        EnhancedButtonGroup(
                            modifier = Modifier.container(
                                shape = ShapeDefaults.large,
                                color = MaterialTheme.colorScheme.surface
                            ),
                            enabled = true,
                            title = null,
                            items = listOf(
                                stringResource(R.string.text),
                                stringResource(R.string.image)
                            ),
                            selectedIndex = extractMode,
                            onIndexChange = { extractMode = it },
                            inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoundedTextField(
                                modifier = Modifier.weight(1f),
                                value = passwordImg,
                                onValueChange = { passwordImg = it.filter(Char::isDigit) },
                                label = stringResource(R.string.password_img),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            RoundedTextField(
                                modifier = Modifier.weight(1f),
                                value = passwordWm,
                                onValueChange = { passwordWm = it.filter(Char::isDigit) },
                                label = stringResource(R.string.password_wm),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                        if (extractMode == 0) {
                            RoundedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = bitLength,
                                onValueChange = { bitLength = it.filter(Char::isDigit) },
                                label = stringResource(R.string.wm_bit_length),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RoundedTextField(
                                    modifier = Modifier.weight(1f),
                                    value = wmWidth,
                                    onValueChange = { wmWidth = it.filter(Char::isDigit) },
                                    label = stringResource(R.string.wm_width),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                RoundedTextField(
                                    modifier = Modifier.weight(1f),
                                    value = wmHeight,
                                    onValueChange = { wmHeight = it.filter(Char::isDigit) },
                                    label = stringResource(R.string.wm_height),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                        }

                        EnhancedButton(
                            enabled = component.bitmap != null && !isExtractingBlind,
                            onClick = {
                                isExtractingBlind = true
                                extractError = null
                                scope.launch {
                                    try {
                                        val pImg = passwordImg.toIntOrNull() ?: 1
                                        val pWm = passwordWm.toIntOrNull() ?: 1
                                        if (extractMode == 0) {
                                            val bits = (bitLength.toIntOrNull() ?: 64).coerceAtLeast(1)
                                            extractedText = component.extractBlindText(bits, pImg, pWm)
                                            extractedBitmap = null
                                        } else {
                                            val w = (wmWidth.toIntOrNull() ?: 64).coerceAtLeast(1)
                                            val h = (wmHeight.toIntOrNull() ?: 64).coerceAtLeast(1)
                                            extractedBitmap = component.extractBlindImage(w, h, pImg, pWm)
                                            extractedText = null
                                        }
                                    } catch (t: Throwable) {
                                        extractError = t.message ?: "Extraction failed"
                                    } finally {
                                        isExtractingBlind = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isExtractingBlind) {
                                EnhancedLoadingIndicator()
                            } else {
                                Text(stringResource(R.string.extract))
                            }
                        }

                        extractError?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        extractedText?.let { txt ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .container(
                                        shape = ShapeDefaults.large,
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                    )
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = txt, style = MaterialTheme.typography.bodyMedium)
                                EnhancedButton(
                                    onClick = { Clipboard.copy(txt) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(stringResource(R.string.copy))
                                }
                            }
                        }

                        extractedBitmap?.let { outBmp ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Image(
                                    bitmap = outBmp.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(ShapeDefaults.large)
                                )
                                EnhancedButton(
                                    onClick = { component.shareBitmap(outBmp) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.share))
                                }
                            }
                        }
                    }
                }
            }
        },
        buttons = {
            var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
            BottomButtonsBlock(
                isNoData = component.bitmap == null,
                onSecondaryButtonClick = pickImage,
                isPrimaryButtonVisible = false,
                onPrimaryButtonClick = {},
                actions = {},
                onSecondaryButtonLongClick = { showOneTimeImagePickingDialog = true }
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Single,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        noDataControls = {
            ImageNotPickedWidget(onPickImage = pickImage)
        },
        canShowScreenData = component.bitmap != null
    )

    ZoomModalSheet(
        data = component.bitmap,
        visible = showZoomSheet,
        onDismiss = { showZoomSheet = false }
    )

    ZoomModalSheet(
        data = hiddenWatermarkPreviewUri,
        visible = hiddenWatermarkPreviewUri != null,
        onDismiss = { hiddenWatermarkPreviewUri = null }
    )
}
