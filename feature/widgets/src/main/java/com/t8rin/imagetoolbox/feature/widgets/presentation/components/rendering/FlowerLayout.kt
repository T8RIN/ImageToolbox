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

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import com.t8rin.imagetoolbox.core.ui.utils.helper.rotate

internal val flowerLayouts = mapOf(
    flowerLayout(petals = 2, distance = 0.26f, diameter = 0.34f, startAngle = -90.0),
    flowerLayout(
        petals = 2,
        distance = 0.26f,
        diameter = 0.34f,
        startAngle = -90.0,
        vertical = true
    ),
    flowerLayout(petals = 3, distance = 0.25f, diameter = 0.32f),
    flowerLayout(petals = 4, distance = 0.28f, diameter = 0.3f, startAngle = -45.0),
    flowerLayout(petals = 5, distance = 0.29f, diameter = 0.26f),
    flowerLayout(petals = 6, distance = 0.292f, diameter = 0.228f),
    flowerLayout(petals = 7, distance = 0.31f, diameter = 0.213f),
    flowerLayout(petals = 8, distance = 0.325f, diameter = 0.194f, startAngle = -22.5)
)

private fun flowerLayout(
    petals: Int,
    distance: Float,
    diameter: Float,
    startAngle: Double = 0.0,
    vertical: Boolean = false
): Pair<Pair<Int, Boolean>, ToolLayout> {
    val step = 360.0 / petals
    val radius = 0.5f - distance
    val centers = List(petals) { Offset(0f, -distance).rotate(startAngle + it * step) }

    return (petals to vertical) to ToolLayout(
        centers = centers + Offset.Zero,
        diameter = diameter,
        angle = if (vertical) 90f else 0f,
        petalRadius = radius.takeUnless { petals == 6 }
    ) {
        if (petals == 6) return@ToolLayout widgetShapes[1].shape

        GenericShape { size, _ ->
            val side = size.minDimension
            val reach = Offset(0f, -radius * side)
            val sweep = step / 2 + 26.0
            centers.forEachIndexed { index, point ->
                val angle = startAngle + step * index
                val center = size.center + point * side
                val next = size.center + centers[(index + 1) % petals] * side
                arcTo(
                    rect = Rect(center, radius * side),
                    startAngleDegrees = (angle - sweep - 90).toFloat(),
                    sweepAngleDegrees = (sweep * 2).toFloat(),
                    forceMoveTo = index == 0
                )

                // Join the circular lobes along their tangents for a smooth inward curve.
                val from = center + reach.rotate(angle + sweep)
                val to = next + reach.rotate(angle + step - sweep)
                val handle = Offset((to - from).getDistance() * 0.4f, 0f)
                val first = from + handle.rotate(angle + sweep)
                val second = to - handle.rotate(angle + step - sweep)
                cubicTo(first.x, first.y, second.x, second.y, to.x, to.y)
            }
            close()
        }
    }
}