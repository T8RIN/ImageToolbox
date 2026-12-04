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

val Icons.Outlined.HdrOn: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Outlined.HdrOn",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(16f, 14.25f)
            lineTo(16f, 9.75f)
            quadToRelative(0f, -0.33f, 0.21f, -0.54f)
            reflectiveQuadTo(16.75f, 9f)
            lineTo(19.5f, 9f)
            quadToRelative(0.6f, 0f, 1.05f, 0.45f)
            reflectiveQuadTo(21f, 10.5f)
            verticalLineToRelative(1f)
            quadToRelative(0f, 0.57f, -0.26f, 0.89f)
            reflectiveQuadTo(20.1f, 12.9f)
            lineToRelative(0.5f, 1.15f)
            quadToRelative(0.15f, 0.35f, -0.05f, 0.65f)
            reflectiveQuadTo(19.95f, 15f)
            quadToRelative(-0.2f, 0f, -0.38f, -0.1f)
            reflectiveQuadToRelative(-0.25f, -0.3f)
            lineTo(18.6f, 13f)
            lineTo(17.5f, 13f)
            verticalLineToRelative(1.25f)
            quadToRelative(0f, 0.32f, -0.21f, 0.54f)
            reflectiveQuadTo(16.75f, 15f)
            reflectiveQuadToRelative(-0.54f, -0.21f)
            reflectiveQuadTo(16f, 14.25f)
            close()
            moveTo(17.5f, 11.5f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(-1f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(1f)
            close()
            moveTo(4.5f, 12.5f)
            verticalLineToRelative(1.75f)
            quadToRelative(0f, 0.32f, -0.21f, 0.54f)
            reflectiveQuadTo(3.75f, 15f)
            reflectiveQuadTo(3.21f, 14.79f)
            reflectiveQuadTo(3f, 14.25f)
            lineTo(3f, 9.75f)
            quadTo(3f, 9.42f, 3.21f, 9.21f)
            reflectiveQuadTo(3.75f, 9f)
            quadTo(4.08f, 9f, 4.29f, 9.21f)
            reflectiveQuadTo(4.5f, 9.75f)
            lineTo(4.5f, 11f)
            horizontalLineToRelative(2f)
            lineTo(6.5f, 9.75f)
            quadToRelative(0f, -0.33f, 0.21f, -0.54f)
            reflectiveQuadTo(7.25f, 9f)
            quadTo(7.58f, 9f, 7.79f, 9.21f)
            reflectiveQuadTo(8f, 9.75f)
            verticalLineToRelative(4.5f)
            quadToRelative(0f, 0.32f, -0.21f, 0.54f)
            reflectiveQuadTo(7.25f, 15f)
            reflectiveQuadTo(6.71f, 14.79f)
            reflectiveQuadTo(6.5f, 14.25f)
            lineTo(6.5f, 12.5f)
            horizontalLineToRelative(-2f)
            close()
            moveTo(13f, 15f)
            lineTo(10.25f, 15f)
            quadToRelative(-0.32f, 0f, -0.54f, -0.21f)
            reflectiveQuadTo(9.5f, 14.25f)
            lineTo(9.5f, 9.75f)
            quadToRelative(0f, -0.33f, 0.21f, -0.54f)
            reflectiveQuadTo(10.25f, 9f)
            lineTo(13f, 9f)
            quadToRelative(0.6f, 0f, 1.05f, 0.45f)
            reflectiveQuadTo(14.5f, 10.5f)
            verticalLineToRelative(3f)
            quadToRelative(0f, 0.6f, -0.45f, 1.05f)
            reflectiveQuadTo(13f, 15f)
            close()
            moveTo(11f, 13.5f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(-3f)
            lineTo(11f, 10.5f)
            verticalLineToRelative(3f)
            close()
        }
    }.build()
}
