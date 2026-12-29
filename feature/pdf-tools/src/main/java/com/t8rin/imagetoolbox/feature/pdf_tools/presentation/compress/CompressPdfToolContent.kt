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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compress

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Image
import com.t8rin.imagetoolbox.core.resources.icons.QualityHigh
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolContent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compress.screenLogic.CompressPdfToolComponent
import kotlin.math.roundToInt

@Composable
fun CompressPdfToolContent(
    component: CompressPdfToolComponent
) {
    BatchPdfToolContent(
        component = component,
        title = stringResource(R.string.compress_pdf),
        controls = {
            val params = component.params
            PreferenceRowSwitch(
                title = stringResource(R.string.lossless),
                subtitle = stringResource(R.string.pdf_lossless_sub),
                startIcon = Icons.Outlined.QualityHigh,
                checked = params.lossless,
                onClick = { component.updateParams(params.copy(lossless = it)) }
            )
            AnimatedVisibility(!params.lossless) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QualitySelector(
                        imageFormat = ImageFormat.Jpg,
                        quality = Quality.Base((params.quality * 100).roundToInt()),
                        onQualityChange = {
                            component.updateParams(params.copy(quality = it.qualityValue / 100f))
                        },
                        autoCoerce = false
                    )
                    DataSelector(
                        value = params.maxDpi,
                        onValueChange = { component.updateParams(params.copy(maxDpi = it)) },
                        entries = listOf(0, 72, 96, 150, 200, 300, 600),
                        title = stringResource(R.string.pdf_max_image_dpi),
                        titleIcon = Icons.Outlined.Image,
                        itemContentText = {
                            if (it == 0) stringResource(R.string.original) else it.toString()
                        },
                        canExpand = false
                    )
                }
            }
        }
    )
}