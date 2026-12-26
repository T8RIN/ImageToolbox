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

val Icons.Rounded.ReplaceAudio: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Rounded.ReplaceAudio",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(20f, 8f)
            horizontalLineTo(16f)
            quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
            quadTo(15f, 7.43f, 15f, 7f)
            reflectiveQuadToRelative(0.29f, -0.71f)
            reflectiveQuadTo(16f, 6f)
            horizontalLineToRelative(0.9f)
            quadToRelative(-0.98f, -0.98f, -2.25f, -1.49f)
            reflectiveQuadTo(12f, 4f)
            quadTo(10.23f, 4f, 8.68f, 4.84f)
            quadTo(7.13f, 5.68f, 6.18f, 7.13f)
            quadTo(5.83f, 7.63f, 5.43f, 7.7f)
            reflectiveQuadTo(4.68f, 7.6f)
            quadTo(4.33f, 7.43f, 4.19f, 7.07f)
            reflectiveQuadTo(4.25f, 6.4f)
            quadToRelative(1.2f, -2.02f, 3.26f, -3.21f)
            quadTo(9.58f, 2f, 12f, 2f)
            quadToRelative(2.05f, 0f, 3.89f, 0.88f)
            reflectiveQuadTo(19f, 5.35f)
            verticalLineTo(3f)
            quadToRelative(0f, -0.43f, 0.29f, -0.71f)
            reflectiveQuadTo(20f, 2f)
            quadToRelative(0.43f, 0f, 0.71f, 0.29f)
            reflectiveQuadTo(21f, 3f)
            verticalLineTo(7f)
            quadToRelative(0f, 0.43f, -0.29f, 0.71f)
            reflectiveQuadTo(20f, 8f)
            close()
            moveTo(8.03f, 20.98f)
            quadTo(7f, 19.95f, 7f, 18.5f)
            reflectiveQuadToRelative(1.03f, -2.48f)
            reflectiveQuadTo(10.5f, 15f)
            quadToRelative(0.4f, 0f, 0.78f, 0.07f)
            reflectiveQuadTo(12f, 15.33f)
            verticalLineTo(10f)
            horizontalLineToRelative(5f)
            verticalLineToRelative(2f)
            horizontalLineTo(14f)
            verticalLineToRelative(6.5f)
            quadToRelative(0f, 1.45f, -1.02f, 2.48f)
            reflectiveQuadTo(10.5f, 22f)
            reflectiveQuadTo(8.03f, 20.98f)
            close()
        }
    }.build()
}