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

val Icons.Outlined.TiffBox: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Outlined.TiffBox",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.89f, 3f, 3f, 3.89f, 3f, 5f)
            verticalLineToRelative(14f)
            curveToRelative(0f, 1.1046f, 0.8954f, 2f, 2f, 2f)
            horizontalLineToRelative(14f)
            curveToRelative(1.1046f, 0f, 2f, -0.8954f, 2f, -2f)
            verticalLineTo(5f)
            curveToRelative(0f, -1.11f, -0.9f, -2f, -2f, -2f)
            close()
            moveTo(19f, 5f)
            verticalLineToRelative(14f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 10f)
            horizontalLineToRelative(3.3333f)
            verticalLineToRelative(1f)
            horizontalLineTo(8.1667f)
            verticalLineToRelative(3f)
            horizontalLineToRelative(-1f)
            verticalLineToRelative(-3f)
            horizontalLineTo(6f)
            close()
            moveTo(10f, 10f)
            horizontalLineToRelative(1f)
            verticalLineToRelative(4f)
            horizontalLineToRelative(-1f)
            close()
            moveTo(11.8333f, 10f)
            horizontalLineToRelative(2.75f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.75f)
            verticalLineToRelative(0.6667f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(14f)
            horizontalLineToRelative(-1f)
            close()
            moveTo(15.25f, 10f)
            horizontalLineTo(18f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.75f)
            verticalLineToRelative(0.6667f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(14f)
            horizontalLineToRelative(-1f)
            close()
        }
    }.build()
}

val Icons.TwoTone.TiffBox: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "TwoTone.TiffBox",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            fillAlpha = 0.3f
        ) {
            moveTo(5f, 5f)
            horizontalLineToRelative(14f)
            verticalLineToRelative(14f)
            horizontalLineTo(5f)
            close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.89f, 3f, 3f, 3.89f, 3f, 5f)
            verticalLineToRelative(14f)
            curveToRelative(0f, 1.1046f, 0.8954f, 2f, 2f, 2f)
            horizontalLineToRelative(14f)
            curveToRelative(1.1046f, 0f, 2f, -0.8954f, 2f, -2f)
            verticalLineTo(5f)
            curveToRelative(0f, -1.11f, -0.9f, -2f, -2f, -2f)
            close()
            moveTo(19f, 5f)
            verticalLineToRelative(14f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 10f)
            horizontalLineToRelative(3.3333f)
            verticalLineToRelative(1f)
            horizontalLineTo(8.1667f)
            verticalLineToRelative(3f)
            horizontalLineToRelative(-1f)
            verticalLineToRelative(-3f)
            horizontalLineTo(6f)
            close()
            moveTo(10f, 10f)
            horizontalLineToRelative(1f)
            verticalLineToRelative(4f)
            horizontalLineToRelative(-1f)
            close()
            moveTo(11.8333f, 10f)
            horizontalLineToRelative(2.75f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.75f)
            verticalLineToRelative(0.6667f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(14f)
            horizontalLineToRelative(-1f)
            close()
            moveTo(15.25f, 10f)
            horizontalLineTo(18f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.75f)
            verticalLineToRelative(0.6667f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(14f)
            horizontalLineToRelative(-1f)
            close()
        }
    }.build()
}