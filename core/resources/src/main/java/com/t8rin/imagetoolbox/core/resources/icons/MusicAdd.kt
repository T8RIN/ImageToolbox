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

val Icons.Rounded.MusicAdd: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Rounded.MusicAdd",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(480f, 520f)
            quadTo(503f, 520f, 522.5f, 525.5f)
            quadTo(542f, 531f, 560f, 542f)
            verticalLineTo(160f)
            quadTo(560f, 143f, 571.5f, 131.5f)
            quadTo(583f, 120f, 600f, 120f)
            horizontalLineTo(760f)
            quadTo(777f, 120f, 788.5f, 131.5f)
            quadTo(800f, 143f, 800f, 160f)
            verticalLineTo(240f)
            quadTo(800f, 257f, 788.5f, 268.5f)
            quadTo(777f, 280f, 760f, 280f)
            horizontalLineTo(640f)
            verticalLineTo(680f)
            quadTo(640f, 746f, 593f, 793f)
            quadTo(546f, 840f, 480f, 840f)
            quadTo(414f, 840f, 367f, 793f)
            quadTo(320f, 746f, 320f, 680f)
            quadTo(320f, 614f, 367f, 567f)
            quadTo(414f, 520f, 480f, 520f)
            close()
            moveTo(280f, 320f)
            horizontalLineTo(200f)
            quadTo(183f, 320f, 171.5f, 308.5f)
            quadTo(160f, 297f, 160f, 280f)
            quadTo(160f, 263f, 171.5f, 251.5f)
            quadTo(183f, 240f, 200f, 240f)
            horizontalLineTo(280f)
            verticalLineTo(160f)
            quadTo(280f, 143f, 291.5f, 131.5f)
            quadTo(303f, 120f, 320f, 120f)
            quadTo(337f, 120f, 348.5f, 131.5f)
            quadTo(360f, 143f, 360f, 160f)
            verticalLineTo(240f)
            horizontalLineTo(440f)
            quadTo(457f, 240f, 468.5f, 251.5f)
            quadTo(480f, 263f, 480f, 280f)
            quadTo(480f, 297f, 468.5f, 308.5f)
            quadTo(457f, 320f, 440f, 320f)
            horizontalLineTo(360f)
            verticalLineTo(400f)
            quadTo(360f, 417f, 348.5f, 428.5f)
            quadTo(337f, 440f, 320f, 440f)
            quadTo(303f, 440f, 291.5f, 428.5f)
            quadTo(280f, 417f, 280f, 400f)
            close()
        }
    }.build()
}