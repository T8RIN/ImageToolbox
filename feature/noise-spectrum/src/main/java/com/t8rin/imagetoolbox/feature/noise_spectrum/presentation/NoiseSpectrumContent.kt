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

package com.t8rin.imagetoolbox.feature.noise_spectrum.presentation

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Info
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageContainer
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.noise_spectrum.presentation.screenLogic.NoiseSpectrumComponent
import com.t8rin.opencv_tools.forensics.ImageForensics
import com.t8rin.opencv_tools.forensics.NoiseChannel
import com.t8rin.opencv_tools.forensics.SpectrumVerdict
import java.util.Locale
import kotlin.math.roundToInt

private data class NoiseParams(
    val kernel: Int,
    val amplification: Float,
    val channelIndex: Int
)

private data class SpectrumParams(
    val windowing: Float,
    val contrast: Float,
    val showCrosshair: Boolean
)

@Composable
fun NoiseSpectrumContent(
    component: NoiseSpectrumComponent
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

    // 0 = Noise Analysis, 1 = FFT Spectrum
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Noise Analysis params
    var noiseKernel by rememberSaveable { mutableIntStateOf(7) }
    var noiseAmp by rememberSaveable { mutableFloatStateOf(15f) }
    var noiseChannelIndex by rememberSaveable { mutableIntStateOf(0) }

    // FFT Spectrum params
    var specWindowing by rememberSaveable { mutableFloatStateOf(0.5f) }
    var specContrast by rememberSaveable { mutableFloatStateOf(1f) }
    var specCrosshair by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(
        component.bitmap,
        selectedTab,
        noiseKernel,
        noiseAmp,
        noiseChannelIndex,
        specWindowing,
        specContrast,
        specCrosshair
    ) {
        if (component.bitmap == null) return@LaunchedEffect
        if (selectedTab == 0) {
            component.runNoiseAnalysis(
                kernelSize = noiseKernel,
                amplification = noiseAmp,
                channel = NoiseChannel.entries.getOrElse(noiseChannelIndex) { NoiseChannel.RGB }
            )
        } else {
            component.runSpectrumAnalysis(
                windowing = specWindowing,
                contrast = specContrast,
                showCrosshair = specCrosshair
            )
        }
    }

    val displayedPreviewBitmap = if (selectedTab == 0) {
        component.noiseReport?.bitmap ?: component.bitmap
    } else {
        component.spectrumReport?.bitmap ?: component.bitmap
    }

    AdaptiveLayoutScreen(
        isLoading = component.isImageLoading || component.isAnalyzing,
        shouldDisableBackHandler = true,
        title = {
            TopAppBarTitle(
                title = stringResource(R.string.noise_spectrum),
                input = component.selectedUri.takeIf { it != Uri.EMPTY },
                isLoading = component.isImageLoading || component.isAnalyzing,
                size = null
            )
        },
        onGoBack = component.onGoBack,
        topAppBarPersistentActions = {
            if (displayedPreviewBitmap == null) TopAppBarEmoji()
            ZoomButton(
                onClick = { showZoomSheet = true },
                visible = displayedPreviewBitmap != null
            )
        },
        actions = {},
        imagePreview = {
            ImageContainer(
                imageInside = isPortrait,
                showOriginal = false,
                previewBitmap = displayedPreviewBitmap,
                originalBitmap = component.bitmap,
                isLoading = component.isImageLoading || component.isAnalyzing,
                shouldShowPreview = true
            )
        },
        controls = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                EnhancedButtonGroup(
                    modifier = Modifier.container(shape = ShapeDefaults.large),
                    enabled = true,
                    title = null,
                    items = listOf(
                        stringResource(R.string.noise_analysis),
                        stringResource(R.string.spectrum_detection)
                    ),
                    selectedIndex = selectedTab,
                    onIndexChange = { selectedTab = it },
                    inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )

                if (selectedTab == 0) {
                    NoiseAnalysisControls(
                        params = NoiseParams(
                            kernel = noiseKernel,
                            amplification = noiseAmp,
                            channelIndex = noiseChannelIndex
                        ),
                        onParamsChange = { updated ->
                            noiseKernel = updated.kernel
                            noiseAmp = updated.amplification
                            noiseChannelIndex = updated.channelIndex
                        },
                        report = component.noiseReport,
                        onShare = component::shareBitmap
                    )
                } else {
                    SpectrumAnalysisControls(
                        params = SpectrumParams(
                            windowing = specWindowing,
                            contrast = specContrast,
                            showCrosshair = specCrosshair
                        ),
                        onParamsChange = { updated ->
                            specWindowing = updated.windowing
                            specContrast = updated.contrast
                            specCrosshair = updated.showCrosshair
                        },
                        report = component.spectrumReport,
                        onShare = component::shareBitmap
                    )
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
        data = displayedPreviewBitmap,
        visible = showZoomSheet,
        onDismiss = { showZoomSheet = false }
    )
}

@Composable
private fun NoiseAnalysisControls(
    params: NoiseParams,
    onParamsChange: (NoiseParams) -> Unit,
    report: ImageForensics.NoiseAnalysisReport?,
    onShare: (Bitmap) -> Unit
) {
    EnhancedButtonGroup(
        modifier = Modifier.container(shape = ShapeDefaults.large),
        enabled = true,
        title = stringResource(R.string.channel),
        items = listOf("RGB", "Luma", "R", "G", "B"),
        selectedIndex = params.channelIndex,
        onIndexChange = { onParamsChange(params.copy(channelIndex = it)) },
        inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
    EnhancedSliderItem(
        value = params.kernel.toFloat(),
        title = stringResource(R.string.kernel_size),
        valueRange = 3f..15f,
        steps = 5,
        internalStateTransformation = {
            val k = it.roundToInt().coerceIn(3, 15)
            (if (k % 2 == 0) k + 1 else k).toFloat()
        },
        onValueChange = {
            val k = it.roundToInt().coerceIn(3, 15)
            val oddKernel = if (k % 2 == 0) k + 1 else k
            onParamsChange(params.copy(kernel = oddKernel))
        },
        shape = ShapeDefaults.large
    )
    EnhancedSliderItem(
        value = params.amplification,
        title = stringResource(R.string.amplification),
        valueRange = 1f..40f,
        internalStateTransformation = { it.roundToInt().toFloat() },
        onValueChange = { onParamsChange(params.copy(amplification = it.roundToInt().toFloat())) },
        shape = ShapeDefaults.large
    )

    report?.let { rep ->
        NoiseReportCard(
            report = rep,
            onShare = { onShare(rep.bitmap) }
        )
    }
}

@Composable
private fun NoiseReportCard(
    report: ImageForensics.NoiseAnalysisReport,
    onShare: () -> Unit
) {
    val stats = report.stats
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .container(
                shape = ShapeDefaults.large,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(
                if (stats.isConsistent) R.string.noise_verdict_consistent
                else R.string.noise_verdict_inconsistent
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.dimensions),
            value = "${report.width} × ${report.height} px (${stats.blockSize}×${stats.blockSize})"
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.noise_stddev),
            value = String.format(
                Locale.US,
                "R=%.2f  G=%.2f  B=%.2f",
                stats.stddevR,
                stats.stddevG,
                stats.stddevB
            )
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.noise_uniformity),
            value = String.format(
                Locale.US,
                "%s (CV: %.3f)",
                stringResource(
                    if (stats.isConsistent) R.string.noise_consistent
                    else R.string.noise_inconsistent
                ),
                stats.cv
            )
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.anomalous_blocks),
            value = "${stats.anomalousBlocks} / ${stats.totalBlocks}"
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.noise_interpret_guide),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        EnhancedButton(
            onClick = onShare,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.share))
        }
    }
}

@Composable
private fun SpectrumAnalysisControls(
    params: SpectrumParams,
    onParamsChange: (SpectrumParams) -> Unit,
    report: ImageForensics.SpectrumAnalysisReport?,
    onShare: (Bitmap) -> Unit
) {
    EnhancedSliderItem(
        value = params.windowing,
        title = stringResource(R.string.windowing),
        valueRange = 0f..1f,
        onValueChange = { onParamsChange(params.copy(windowing = it)) },
        shape = ShapeDefaults.large
    )
    EnhancedSliderItem(
        value = params.contrast,
        title = stringResource(R.string.contrast),
        valueRange = 0.25f..3f,
        onValueChange = { onParamsChange(params.copy(contrast = it)) },
        shape = ShapeDefaults.large
    )
    PreferenceRowSwitch(
        title = stringResource(R.string.show_dc_crosshair),
        checked = params.showCrosshair,
        onClick = { onParamsChange(params.copy(showCrosshair = !params.showCrosshair)) },
        shape = ShapeDefaults.large
    )
    report?.let { rep ->
        SpectrumReportCard(
            report = rep,
            onShare = { onShare(rep.bitmap) }
        )
    }

    SpectrumInterpretGuideCard()
}

@Composable
private fun SpectrumReportCard(
    report: ImageForensics.SpectrumAnalysisReport,
    onShare: () -> Unit
) {
    val s = report.stats
    val verdictRes = when (s.verdict) {
        SpectrumVerdict.NATURAL -> R.string.spectrum_verdict_natural
        SpectrumVerdict.PERIODIC_PATTERNS -> R.string.spectrum_verdict_periodic
        SpectrumVerdict.HIGH_FREQ_ARTIFACTS -> R.string.spectrum_verdict_high_freq
        SpectrumVerdict.JPEG_BLOCK_ARTIFACTS -> R.string.spectrum_verdict_jpeg_cross
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .container(
                shape = ShapeDefaults.large,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(verdictRes),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.spectrum_radial_energy),
            value = String.format(
                Locale.US,
                "Low=%.2f  Mid=%.2f  High=%.2f",
                s.lowFreqMean,
                s.midFreqMean,
                s.highFreqMean
            )
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.spectrum_high_low_ratio),
            value = String.format(Locale.US, "%.3f", s.highToLowRatio)
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.spectrum_periodic_peaks),
            value = "${s.periodicPeaksCount}"
        )
        NoiseSpectrumMetricRow(
            label = stringResource(R.string.spectrum_cross_score),
            value = String.format(Locale.US, "%.2fσ", s.crossArtifactScore)
        )
        EnhancedButton(
            onClick = onShare,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.share))
        }
    }
}

@Composable
private fun SpectrumInterpretGuideCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .container(shape = ShapeDefaults.large)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.how_to_interpret),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = stringResource(R.string.spectrum_how_to_interpret_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NoiseSpectrumMetricRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}
