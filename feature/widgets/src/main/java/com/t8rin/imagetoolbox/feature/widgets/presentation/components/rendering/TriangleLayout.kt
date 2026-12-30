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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering

import androidx.compose.ui.geometry.Offset

internal val triangleLayouts = listOf(5, 3).flatMap { count ->
    listOf(195, 0, 180).map { angle ->
        (count to angle) to triangleLayout(
            count = count,
            angle = angle
        )
    }
}.toMap()

private fun triangleLayout(
    count: Int,
    angle: Int
): ToolLayout {
    fun List<Offset>.ordered() = if (angle == 0) asReversed() else this

    val centers = if (count == 3) {
        // The centroid of MaterialShapes.Triangle is below the center of the square.
        listOf(
            Offset(0.234f, 0.232f), Offset(-0.234f, 0.232f), Offset(0f, -0.173f)
        ).ordered() + Offset(0f, 0.097f)
    } else {
        listOf(
            Offset(0.288f, 0.263f), Offset(0f, 0.263f), Offset(-0.288f, 0.263f),
            Offset(0.144f, 0.014f), Offset(-0.144f, 0.014f), Offset(0f, -0.235f)
        ).ordered()
    }

    return ToolLayout(
        centers = centers,
        diameter = if (count == 3) 0.3f else 0.239f,
        angle = angle.toFloat(),
        more = if (count == 3) 3 else 4
    ) { widgetShapes[2].shape }
}