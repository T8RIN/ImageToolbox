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

package com.t8rin.imagetoolbox.core.ui.widget.other

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundSurface

@Composable
fun GradientEdge(
    modifier: Modifier,
    orientation: Orientation = Orientation.Vertical,
    startColor: Color,
    endColor: Color
) {
    val backdrop = if (endColor == Color.Transparent) {
        Modifier.appBackgroundSurface(startColor)
    } else Modifier
    val start = if (backdrop == Modifier) startColor else Color.Black
    val stops = arrayOf(0f to start, 0.7f to start, 1f to endColor)
    val brush = when (orientation) {
        Orientation.Vertical -> Brush.verticalGradient(*stops)
        Orientation.Horizontal -> Brush.horizontalGradient(*stops)
    }
    Box(
        modifier = if (backdrop == Modifier) modifier.background(brush)
        else modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(brush, blendMode = BlendMode.DstIn)
            }
            .then(backdrop)
    )
}