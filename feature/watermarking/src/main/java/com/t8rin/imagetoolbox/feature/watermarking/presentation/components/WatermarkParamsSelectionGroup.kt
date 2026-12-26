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

package com.t8rin.imagetoolbox.feature.watermarking.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.ExpandableItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.CommonParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.DigitalParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.ImageParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.StampParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.TextParamsContent

@Composable
fun WatermarkParamsSelectionGroup(
    value: WatermarkParams,
    onValueChange: (WatermarkParams) -> Unit,
    modifier: Modifier = Modifier,
    isOverlay: Boolean = false
) {
    ExpandableItem(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        visibleContent = {
            TitleItem(
                text = stringResource(id = R.string.properties),
                icon = Icons.Rounded.Tune
            )
        },
        expandableContent = {
            Column(
                modifier = Modifier.padding(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = 4.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val lastShape = if (isOverlay) ShapeDefaults.bottom else ShapeDefaults.center

                CommonParamsContent(
                    params = value,
                    onValueChange = onValueChange,
                    isOverlay = isOverlay
                )

                TextParamsContent(
                    params = value,
                    onValueChange = onValueChange,
                    lastShape = lastShape
                )

                ImageParamsContent(
                    params = value,
                    onValueChange = onValueChange,
                    shape = lastShape
                )

                if (!isOverlay) {
                    DigitalParamsContent(
                        params = value,
                        onValueChange = onValueChange
                    )
                }

                StampParamsContent(
                    params = value,
                    onValueChange = onValueChange
                )
            }
        },
        shape = ShapeDefaults.extraLarge
    )
}