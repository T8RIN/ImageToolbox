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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.zip_convert

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.util.fastCoerceAtLeast
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolContent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.zip_convert.screenLogic.ZipConvertPdfToolComponent
import kotlin.math.roundToInt

@Composable
fun ZipConvertPdfToolContent(
    component: ZipConvertPdfToolComponent
) {
    BatchPdfToolContent(
        component = component,
        title = stringResource(R.string.zip_pdf),
        controls = {
            EnhancedSliderItem(
                value = component.interval,
                title = stringResource(R.string.interval),
                internalStateTransformation = {
                    it.roundToInt()
                },
                onValueChange = {
                    component.updateInterval(it.roundToInt())
                },
                valueRange = 1f..component.maxPageCount.fastCoerceAtLeast(1).toFloat(),
                shape = ShapeDefaults.large
            )
        }
    )
}
