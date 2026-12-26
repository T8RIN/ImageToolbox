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

package com.t8rin.imagetoolbox.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons

val Icons.Rounded.PlayArrow: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Rounded.PlayArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(320f, 687f)
            verticalLineToRelative(-414f)
            quadToRelative(0f, -17f, 12f, -28.5f)
            reflectiveQuadToRelative(28f, -11.5f)
            quadToRelative(5f, 0f, 10.5f, 1.5f)
            reflectiveQuadTo(381f, 239f)
            lineToRelative(326f, 207f)
            quadToRelative(9f, 6f, 13.5f, 15f)
            reflectiveQuadToRelative(4.5f, 19f)
            quadToRelative(0f, 10f, -4.5f, 19f)
            reflectiveQuadTo(707f, 514f)
            lineTo(381f, 721f)
            quadToRelative(-5f, 3f, -10.5f, 4.5f)
            reflectiveQuadTo(360f, 727f)
            quadToRelative(-16f, 0f, -28f, -11.5f)
            reflectiveQuadTo(320f, 687f)
            close()
        }
    }.build()
}