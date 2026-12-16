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

val Icons.Rounded.Tiff: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Rounded.Tiff",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 9f)
            horizontalLineTo(8f)
            verticalLineTo(10.5f)
            horizontalLineTo(6.25f)
            verticalLineTo(15f)
            horizontalLineTo(4.75f)
            verticalLineTo(10.5f)
            horizontalLineTo(3f)
            close()
            moveTo(9f, 9f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(6f)
            horizontalLineTo(9f)
            close()
            moveTo(11.75f, 9f)
            horizontalLineToRelative(4.125f)
            verticalLineToRelative(1.5f)
            horizontalLineTo(13.25f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(2.25f)
            verticalLineTo(13f)
            horizontalLineToRelative(-2.25f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(-1.5f)
            close()
            moveTo(16.875f, 9f)
            horizontalLineTo(21f)
            verticalLineToRelative(1.5f)
            horizontalLineToRelative(-2.625f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(2.25f)
            verticalLineTo(13f)
            horizontalLineToRelative(-2.25f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(-1.5f)
            close()
        }
    }.build()
}