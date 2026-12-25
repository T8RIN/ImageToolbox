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

package com.t8rin.imagetoolbox.core.ui.widget.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FormatLineSpacing
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.ExpandableItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlin.math.roundToInt

@Composable
fun TextSpacingControls(
    lineSpacing: Float,
    wordSpacing: Float,
    letterSpacing: Float,
    textPadding: Float,
    onLineSpacingChange: (Float) -> Unit,
    onWordSpacingChange: (Float) -> Unit,
    onLetterSpacingChange: (Float) -> Unit,
    onTextPaddingChange: (Float) -> Unit,
    onValueChangeFinished: ((Float) -> Unit)? = null,
    expandedState: MutableState<Boolean>? = null
) {
    ExpandableItem(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeDefaults.center,
        color = MaterialTheme.colorScheme.surface,
        expandedState = expandedState,
        visibleContent = {
            TitleItem(
                text = stringResource(R.string.text_spacing),
                icon = Icons.Rounded.FormatLineSpacing,
                modifier = Modifier.padding(8.dp)
            )
        },
        expandableContent = {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                EnhancedSliderItem(
                    value = lineSpacing * 100f,
                    title = stringResource(R.string.line_spacing),
                    valueRange = 50f..300f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onLineSpacingChange(it.roundToInt() / 100f) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.top,
                    containerColor = containerColor
                )
                EnhancedSliderItem(
                    value = wordSpacing * 100f,
                    title = stringResource(R.string.word_spacing),
                    valueRange = 50f..300f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onWordSpacingChange(it.roundToInt() / 100f) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.center,
                    containerColor = containerColor
                )
                EnhancedSliderItem(
                    value = letterSpacing * 100f,
                    title = stringResource(R.string.letter_spacing),
                    valueRange = -10f..50f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onLetterSpacingChange(it.roundToInt() / 100f) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.center,
                    containerColor = containerColor
                )
                EnhancedSliderItem(
                    value = textPadding * 100f,
                    title = stringResource(R.string.text_padding),
                    valueRange = 0f..100f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onTextPaddingChange(it.roundToInt() / 100f) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.bottom,
                    containerColor = containerColor
                )
            }
        }
    )
}