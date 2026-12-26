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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import kotlinx.collections.immutable.persistentMapOf
import kotlin.math.roundToInt

@Composable
internal fun VideoIntSlider(
    value: Int,
    title: String,
    range: IntRange,
    icon: ImageVector? = null,
    suffix: String = "",
    shape: Shape = ShapeDefaults.extraLarge,
    steps: Int = 0,
    zeroText: String? = null,
    onChange: (Int) -> Unit
) {
    EnhancedSliderItem(
        value = value,
        title = title,
        icon = icon,
        valueRange = range.first.toFloat()..range.last.coerceAtLeast(range.first + 1).toFloat(),
        enabled = range.first < range.last,
        steps = steps,
        valueSuffix = suffix,
        valuesPreviewMapping = if (zeroText != null) {
            persistentMapOf(0f to zeroText)
        } else persistentMapOf(),
        internalStateTransformation = Float::roundToInt,
        onValueChange = { onChange(it.roundToInt()) },
        shape = shape
    )
}