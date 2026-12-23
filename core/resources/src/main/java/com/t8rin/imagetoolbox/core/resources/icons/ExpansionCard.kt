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

val Icons.Outlined.ExpansionCard: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Outlined.ExpansionCard",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(160f, 720f)
            quadToRelative(-17f, 0f, -28.5f, -11.5f)
            reflectiveQuadTo(120f, 680f)
            verticalLineTo(320f)
            horizontalLineToRelative(-20f)
            quadToRelative(-17f, 0f, -28.5f, -11.5f)
            reflectiveQuadTo(60f, 280f)
            quadToRelative(0f, -17f, 11.5f, -28.5f)
            reflectiveQuadTo(100f, 240f)
            horizontalLineToRelative(60f)
            quadToRelative(17f, 0f, 28.5f, 11.5f)
            reflectiveQuadTo(200f, 280f)
            verticalLineToRelative(400f)
            quadToRelative(0f, 17f, -11.5f, 28.5f)
            reflectiveQuadTo(160f, 720f)
            close()
            moveTo(360f, 720f)
            quadToRelative(-17f, 0f, -28.5f, -11.5f)
            reflectiveQuadTo(320f, 680f)
            quadToRelative(-25f, 0f, -42.5f, -17.5f)
            reflectiveQuadTo(260f, 620f)
            verticalLineTo(320f)
            quadToRelative(0f, -33f, 23.5f, -56.5f)
            reflectiveQuadTo(340f, 240f)
            horizontalLineToRelative(480f)
            quadToRelative(33f, 0f, 56.5f, 23.5f)
            reflectiveQuadTo(900f, 320f)
            verticalLineToRelative(280f)
            quadToRelative(0f, 33f, -23.5f, 56.5f)
            reflectiveQuadTo(820f, 680f)
            horizontalLineTo(580f)
            quadToRelative(0f, 17f, -11.5f, 28.5f)
            reflectiveQuadTo(540f, 720f)
            horizontalLineTo(360f)
            close()
            moveTo(340f, 600f)
            horizontalLineToRelative(480f)
            verticalLineTo(320f)
            horizontalLineTo(340f)
            verticalLineToRelative(280f)
            close()
            moveTo(680f, 540f)
            quadToRelative(-33f, 0f, -56.5f, -23.5f)
            reflectiveQuadTo(600f, 460f)
            quadToRelative(0f, -33f, 23.5f, -56.5f)
            reflectiveQuadTo(680f, 380f)
            quadToRelative(33f, 0f, 56.5f, 23.5f)
            reflectiveQuadTo(760f, 460f)
            quadToRelative(0f, 33f, -23.5f, 56.5f)
            reflectiveQuadTo(680f, 540f)
            close()
        }
    }.build()
}