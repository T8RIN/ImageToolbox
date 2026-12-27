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

package com.t8rin.imagetoolbox.color_tools.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.ColorWithNameItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun PaletteColorItem(
    color: Color,
    index: Int,
    lastIndex: Int,
    onClick: () -> Unit,
    onCopy: (String) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    var measuredHeight by remember { mutableIntStateOf(0) }
    var name by remember(color) { mutableStateOf("") }
    val minHeight = with(LocalDensity.current) { measuredHeight.toDp() }.coerceAtLeast(100.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .onVisibilityChanged(minFractionVisible = 0f) { visible = it }
    ) {
        if (visible) {
            LaunchedEffect(color, ColorNameParser.colorNames) {
                if (name.isEmpty() && ColorNameParser.colorNames.isNotEmpty()) {
                    name = withContext(Dispatchers.Default) {
                        ColorNameParser.parseColorName(color)
                    }
                }
            }
            ColorWithNameItem(
                color = color,
                name = ColorNameParser.customColors[color.toArgb()]?.name ?: name,
                containerShape = ShapeDefaults.byIndex(index = index, size = lastIndex + 1),
                onClick = onClick,
                onCopy = { onCopy(it.ifEmpty { ColorNameParser.parseColorName(color) }) },
                modifier = Modifier.onSizeChanged { measuredHeight = it.height }
            )
        } else {
            val shape = when (index) {
                0 -> ShapeDefaults.top
                lastIndex -> ShapeDefaults.bottom
                else -> ShapeDefaults.center
            }
            Box(Modifier
                .matchParentSize()
                .background(color, shape))
        }
    }
}