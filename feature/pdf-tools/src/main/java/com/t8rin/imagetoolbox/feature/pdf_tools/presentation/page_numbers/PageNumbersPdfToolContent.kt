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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.page_numbers

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.t8rin.colors.util.roundToTwoDigits
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.PositionSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolContent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.page_numbers.components.PageNumbersPreview
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.page_numbers.screenLogic.PageNumbersPdfToolComponent

@Composable
fun PageNumbersPdfToolContent(
    component: PageNumbersPdfToolComponent
) {
    val params = component.params

    BatchPdfToolContent(
        component = component,
        title = stringResource(R.string.page_numbers),
        imagePreview = {
            PageNumbersPreview(
                uri = component.previewUri,
                params = params,
                pageCount = component.pageCount
            )
        },
        controls = {
            RoundedTextField(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .container(
                        shape = MaterialTheme.shapes.large,
                        resultPadding = 8.dp
                    ),
                value = params.labelFormat,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                singleLine = false,
                onValueChange = {
                    component.updateParams(
                        params.copy(
                            labelFormat = it
                        )
                    )
                },
                label = {
                    Text(stringResource(R.string.label_format))
                }
            )
            Spacer(Modifier.height(8.dp))
            PositionSelector(
                value = params.position,
                onValueChange = {
                    component.updateParams(
                        params.copy(
                            position = it
                        )
                    )
                },
                color = Color.Unspecified
            )
            Spacer(Modifier.height(8.dp))
            EnhancedSliderItem(
                value = params.fontSize,
                title = stringResource(R.string.just_size),
                internalStateTransformation = {
                    it.roundToTwoDigits()
                },
                onValueChange = {
                    component.updateParams(
                        params.copy(
                            fontSize = it
                        )
                    )
                },
                valueRange = 5f..100f,
                shape = ShapeDefaults.large
            )
            Spacer(Modifier.height(8.dp))
            ColorRowSelector(
                value = Color(params.color),
                onValueChange = {
                    component.updateParams(
                        params.copy(
                            color = it.toArgb()
                        )
                    )
                },
                title = stringResource(R.string.text_color),
                modifier = Modifier.container(
                    shape = ShapeDefaults.large
                )
            )
        }
    )
}
