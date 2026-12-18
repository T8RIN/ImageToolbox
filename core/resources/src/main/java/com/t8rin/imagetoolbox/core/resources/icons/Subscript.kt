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

val Icons.Rounded.Subscript: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "Rounded.Subscript",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(800f, 800f)
            quadToRelative(-17f, 0f, -28.5f, -11.5f)
            reflectiveQuadTo(760f, 760f)
            verticalLineToRelative(-40f)
            quadToRelative(0f, -17f, 11.5f, -28.5f)
            reflectiveQuadTo(800f, 680f)
            horizontalLineToRelative(80f)
            verticalLineToRelative(-40f)
            lineTo(780f, 640f)
            quadToRelative(-8f, 0f, -14f, -6f)
            reflectiveQuadToRelative(-6f, -14f)
            quadToRelative(0f, -8f, 6f, -14f)
            reflectiveQuadToRelative(14f, -6f)
            horizontalLineToRelative(100f)
            quadToRelative(17f, 0f, 28.5f, 11.5f)
            reflectiveQuadTo(920f, 640f)
            verticalLineToRelative(40f)
            quadToRelative(0f, 17f, -11.5f, 28.5f)
            reflectiveQuadTo(880f, 720f)
            horizontalLineToRelative(-80f)
            verticalLineToRelative(40f)
            horizontalLineToRelative(100f)
            quadToRelative(8f, 0f, 14f, 6f)
            reflectiveQuadToRelative(6f, 14f)
            quadToRelative(0f, 8f, -6f, 14f)
            reflectiveQuadToRelative(-14f, 6f)
            lineTo(800f, 800f)
            close()
            moveTo(317f, 720f)
            quadToRelative(-27f, 0f, -39.5f, -23f)
            reflectiveQuadToRelative(1.5f, -46f)
            lineToRelative(141f, -222f)
            lineToRelative(-128f, -201f)
            quadToRelative(-14f, -22f, -1.5f, -45f)
            reflectiveQuadToRelative(38.5f, -23f)
            quadToRelative(12f, 0f, 22f, 5.5f)
            reflectiveQuadToRelative(16f, 15.5f)
            lineToRelative(111f, 179f)
            horizontalLineToRelative(4f)
            lineToRelative(110f, -179f)
            quadToRelative(6f, -10f, 16.5f, -15.5f)
            reflectiveQuadTo(630f, 160f)
            quadToRelative(27f, 0f, 39f, 23f)
            reflectiveQuadToRelative(-2f, 46f)
            lineTo(539f, 429f)
            lineToRelative(142f, 222f)
            quadToRelative(14f, 23f, 1f, 46f)
            reflectiveQuadToRelative(-39f, 23f)
            quadToRelative(-12f, 0f, -22f, -5.5f)
            reflectiveQuadTo(605f, 699f)
            lineTo(482f, 503f)
            horizontalLineToRelative(-4f)
            lineTo(355f, 699f)
            quadToRelative(-6f, 10f, -16.5f, 15.5f)
            reflectiveQuadTo(317f, 720f)
            close()
        }
    }.build()
}