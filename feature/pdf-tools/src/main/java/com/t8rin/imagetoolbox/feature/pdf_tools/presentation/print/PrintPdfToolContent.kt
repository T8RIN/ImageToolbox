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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.print

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.resources.Book2
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileImage
import com.t8rin.imagetoolbox.core.resources.icons.OpenInNew
import com.t8rin.imagetoolbox.core.resources.icons.Print
import com.t8rin.imagetoolbox.core.resources.icons.Receipt
import com.t8rin.imagetoolbox.core.resources.icons.ViewWeek
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalComponentActivity
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.derivative.OnlyAllowedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PageOrientation
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PageSize
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PrintPdfParams
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolContent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.print.screenLogic.PrintPdfToolComponent
import kotlin.math.roundToInt

@Composable
fun PrintPdfToolContent(
    component: PrintPdfToolComponent
) {
    val params = component.params
    val activity = LocalComponentActivity.current

    BatchPdfToolContent(
        component = component,
        title = stringResource(R.string.print_pdf),
        controls = {
            PreferenceItem(
                title = stringResource(R.string.pdf_system_print),
                subtitle = stringResource(R.string.pdf_system_print_sub),
                startIcon = Icons.TwoTone.Print,
                enabled = component.canProcess,
                onClick = {
                    component.prepareForPrinting { uri, name, pageCount, onFinish ->
                        activity.printDocument(
                            uri = uri,
                            name = name,
                            pageCount = pageCount,
                            booklet = params.booklet,
                            releaseFile = onFinish
                        )
                    }
                },
                endIcon = Icons.Rounded.OpenInNew,
                shape = ShapeDefaults.large,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            PreferenceRowSwitch(
                title = stringResource(R.string.pdf_booklet),
                subtitle = stringResource(R.string.pdf_booklet_sub),
                startIcon = Icons.Outlined.Book2,
                checked = params.booklet,
                onClick = { component.updateParams(params.copy(booklet = it)) },
                shape = ShapeDefaults.top
            )
            Spacer(Modifier.height(4.dp))
            PreferenceRowSwitch(
                title = stringResource(R.string.pdf_rasterize_pages),
                subtitle = stringResource(R.string.pdf_rasterize_pages_sub),
                startIcon = Icons.Outlined.FileImage,
                checked = params.rasterize,
                onClick = { component.updateParams(params.copy(rasterize = it)) },
                shape = ShapeDefaults.bottom
            )
            AnimatedVisibility(params.rasterize) {
                QualitySelector(
                    modifier = Modifier.padding(top = 8.dp),
                    imageFormat = ImageFormat.Jpg,
                    quality = Quality.Base((params.quality * 100).roundToInt()),
                    onQualityChange = {
                        component.updateParams(params.copy(quality = it.qualityValue / 100f))
                    },
                    autoCoerce = false
                )
            }
            AnimatedVisibility(!params.booklet) {
                Column(Modifier.padding(top = 8.dp)) {
                    OnlyAllowedSliderItem(
                        label = stringResource(id = R.string.pages_per_sheet),
                        icon = Icons.Outlined.ViewWeek,
                        value = params.pagesPerSheet,
                        allowed = PrintPdfParams.pagesMapping.keys,
                        onValueChange = { component.updateParams(params.copy(pagesPerSheet = it)) },
                        valueSuffix = ""
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            DataSelector(
                value = params.pageSize,
                onValueChange = { component.updateParams(params.copy(pageSize = it)) },
                entries = remember {
                    listOf(PageSize.Auto) + PageSize.entries
                },
                spanCount = 3,
                initialExpanded = true,
                title = stringResource(R.string.page_size),
                titleIcon = Icons.Outlined.Receipt,
                itemContentText = { value ->
                    value.name.orEmpty().ifBlank {
                        stringResource(R.string.auto)
                    }
                },
                shape = ShapeDefaults.large
            )
            AnimatedVisibility(
                visible = !params.booklet,
                modifier = Modifier.fillMaxWidth()
            ) {
                EnhancedButtonGroup(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .container(ShapeDefaults.large),
                    title = stringResource(id = R.string.orientation),
                    entries = PageOrientation.entries,
                    value = params.orientation,
                    onValueChange = { component.updateParams(params.copy(orientation = it)) },
                    itemContent = { value ->
                        Text(
                            stringResource(
                                when (value) {
                                    PageOrientation.ORIGINAL -> R.string.original
                                    PageOrientation.VERTICAL -> R.string.vertical
                                    PageOrientation.HORIZONTAL -> R.string.horizontal
                                }
                            )
                        )
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            EnhancedSliderItem(
                value = params.marginPercent,
                title = stringResource(id = R.string.margin),
                internalStateTransformation = {
                    it.roundToInt()
                },
                onValueChange = {
                    component.updateParams(params.copy(marginPercent = it))
                },
                valueRange = 0f..50f,
                shape = ShapeDefaults.large,
                valueSuffix = "%"
            )
        }
    )
}
