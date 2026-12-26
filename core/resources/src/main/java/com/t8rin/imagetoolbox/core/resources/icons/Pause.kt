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

val Icons.Rounded.Pause: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Rounded.Pause",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(640f, 760f)
            quadTo(607f, 760f, 583.5f, 736.5f)
            quadTo(560f, 713f, 560f, 680f)
            verticalLineTo(280f)
            quadTo(560f, 247f, 583.5f, 223.5f)
            quadTo(607f, 200f, 640f, 200f)
            quadTo(673f, 200f, 696.5f, 223.5f)
            quadTo(720f, 247f, 720f, 280f)
            verticalLineTo(680f)
            quadTo(720f, 713f, 696.5f, 736.5f)
            quadTo(673f, 760f, 640f, 760f)
            close()
            moveTo(320f, 760f)
            quadTo(287f, 760f, 263.5f, 736.5f)
            quadTo(240f, 713f, 240f, 680f)
            verticalLineTo(280f)
            quadTo(240f, 247f, 263.5f, 223.5f)
            quadTo(287f, 200f, 320f, 200f)
            quadTo(353f, 200f, 376.5f, 223.5f)
            quadTo(400f, 247f, 400f, 280f)
            verticalLineTo(680f)
            quadTo(400f, 713f, 376.5f, 736.5f)
            quadTo(353f, 760f, 320f, 760f)
            close()
        }
    }.build()
}

val Icons.Outlined.Pause: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Outlined.Pause",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(600f, 760f)
            quadTo(567f, 760f, 543.5f, 736.5f)
            quadTo(520f, 713f, 520f, 680f)
            verticalLineTo(280f)
            quadTo(520f, 247f, 543.5f, 223.5f)
            quadTo(567f, 200f, 600f, 200f)
            horizontalLineTo(680f)
            quadTo(713f, 200f, 736.5f, 223.5f)
            quadTo(760f, 247f, 760f, 280f)
            verticalLineTo(680f)
            quadTo(760f, 713f, 736.5f, 736.5f)
            quadTo(713f, 760f, 680f, 760f)
            close()
            moveTo(280f, 760f)
            quadTo(247f, 760f, 223.5f, 736.5f)
            quadTo(200f, 713f, 200f, 680f)
            verticalLineTo(280f)
            quadTo(200f, 247f, 223.5f, 223.5f)
            quadTo(247f, 200f, 280f, 200f)
            horizontalLineTo(360f)
            quadTo(393f, 200f, 416.5f, 223.5f)
            quadTo(440f, 247f, 440f, 280f)
            verticalLineTo(680f)
            quadTo(440f, 713f, 416.5f, 736.5f)
            quadTo(393f, 760f, 360f, 760f)
            close()
            moveTo(600f, 680f)
            horizontalLineTo(680f)
            verticalLineTo(280f)
            horizontalLineTo(600f)
            close()
            moveTo(280f, 680f)
            horizontalLineTo(360f)
            verticalLineTo(280f)
            horizontalLineTo(280f)
            close()
        }
    }.build()
}