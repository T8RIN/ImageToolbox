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

val Icons.Rounded.FormatOverline: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Rounded.FormatOverline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(240f, 200f)
            quadToRelative(-17f, 0f, -28.5f, -11.5f)
            reflectiveQuadTo(200f, 160f)
            quadToRelative(0f, -17f, 11.5f, -28.5f)
            reflectiveQuadTo(240f, 120f)
            horizontalLineToRelative(480f)
            quadToRelative(17f, 0f, 28.5f, 11.5f)
            reflectiveQuadTo(760f, 160f)
            quadToRelative(0f, 17f, -11.5f, 28.5f)
            reflectiveQuadTo(720f, 200f)
            lineTo(240f, 200f)
            close()
            moveTo(281.5f, 758.5f)
            quadTo(200f, 677f, 200f, 560f)
            reflectiveQuadToRelative(81.5f, -198.5f)
            quadTo(363f, 280f, 480f, 280f)
            reflectiveQuadToRelative(198.5f, 81.5f)
            quadTo(760f, 443f, 760f, 560f)
            reflectiveQuadToRelative(-81.5f, 198.5f)
            quadTo(597f, 840f, 480f, 840f)
            reflectiveQuadToRelative(-198.5f, -81.5f)
            close()
            moveTo(607.5f, 687.5f)
            quadTo(660f, 635f, 660f, 560f)
            reflectiveQuadToRelative(-52.5f, -127.5f)
            quadTo(555f, 380f, 480f, 380f)
            reflectiveQuadToRelative(-127.5f, 52.5f)
            quadTo(300f, 485f, 300f, 560f)
            reflectiveQuadToRelative(52.5f, 127.5f)
            quadTo(405f, 740f, 480f, 740f)
            reflectiveQuadToRelative(127.5f, -52.5f)
            close()
        }
    }.build()
}