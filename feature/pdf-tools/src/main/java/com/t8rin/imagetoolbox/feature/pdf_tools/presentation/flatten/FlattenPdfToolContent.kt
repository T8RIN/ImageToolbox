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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.flatten

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Panorama
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfFlattenMode
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolContent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.flatten.screenLogic.FlattenPdfToolComponent
import kotlin.math.roundToInt

@Composable
fun FlattenPdfToolContent(
    component: FlattenPdfToolComponent
) {
    BatchPdfToolContent(
        component = component,
        title = stringResource(R.string.flatten_pdf),
        controls = {
            DataSelector(
                value = component.mode,
                onValueChange = component::updateMode,
                entries = PdfFlattenMode.entries,
                title = stringResource(R.string.mode),
                titleIcon = Icons.Outlined.Panorama,
                itemContentText = {
                    stringResource(
                        when (it) {
                            PdfFlattenMode.Rasterize -> R.string.pdf_rasterize_pages
                            PdfFlattenMode.Forms -> R.string.pdf_forms
                            PdfFlattenMode.Annotations -> R.string.annotations
                            PdfFlattenMode.FormsAndAnnotations -> R.string.pdf_forms_and_annotations
                        }
                    )
                },
                spanCount = 1
            )
            AnimatedVisibility(component.mode == PdfFlattenMode.Rasterize) {
                QualitySelector(
                    modifier = Modifier.padding(top = 8.dp),
                    imageFormat = ImageFormat.Jpg,
                    quality = Quality.Base((component.quality * 100).roundToInt()),
                    onQualityChange = {
                        component.updateQuality(it.qualityValue / 100f)
                    },
                    autoCoerce = false
                )
            }
        }
    )
}