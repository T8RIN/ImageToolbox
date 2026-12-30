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
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import com.t8rin.imagetoolbox.core.resources.shapes.PillShape
import com.t8rin.imagetoolbox.core.settings.presentation.utils.toShape
import com.t8rin.imagetoolbox.core.ui.utils.helper.rotate
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PolygonShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout

internal class ToolLayout(
    val centers: List<Offset>,
    val diameter: Float,
    val angle: Float = 0f,
    val more: Int = centers.lastIndex,
    val petalRadius: Float? = null,
    val centerByBounds: Boolean = false,
    shape: () -> Shape
) {
    val shape by lazy(shape)
    val capacity = if (more < 0) centers.size else centers.lastIndex

    fun positions(rotation: Float): List<Offset> {
        val points = if (rotation == 0f) centers else centers.map { it.rotate(rotation.toDouble()) }
        if (!centerByBounds) return points
        val offset = points.bounds().center
        return points.map { it - offset }
    }
}

internal val WidgetConfig.toolLayout: ToolLayout?
    get() = when (layout) {
        WidgetLayout.Flower -> flowerLayouts.getValue(petals to verticalFlower)
        WidgetLayout.Triangle -> triangleLayouts.getValue(triangleTools to triangleAngle)
        WidgetLayout.Star -> starLayouts.getValue(starPoints)
        WidgetLayout.Oval -> ovalLayouts.getValue(ovalTools)
        WidgetLayout.Polygon -> polygonLayouts.getValue(polygon)
        WidgetLayout.Capsule -> capsuleLayouts.getValue(capsuleTools)
        else -> null
    }

internal val WidgetConfig.layoutVariants: List<WidgetConfig>
    get() = when (layout) {
        WidgetLayout.Flower -> flowerLayouts.keys.map { [count, vertical] ->
            copy(
                petals = count,
                verticalFlower = vertical
            )
        }

        WidgetLayout.Triangle -> triangleLayouts.keys.map { [count, angle] ->
            copy(
                triangleTools = count,
                triangleAngle = angle
            )
        }

        WidgetLayout.Star -> starLayouts.keys.map { copy(starPoints = it) }
        WidgetLayout.Oval -> ovalLayouts.keys.map { copy(ovalTools = it) }
        WidgetLayout.Polygon -> polygonLayouts.keys.map { copy(polygon = it) }
        WidgetLayout.Capsule -> capsuleLayouts.keys.map { copy(capsuleTools = it) }
        else -> emptyList()
    }

private val starLayouts = mapOf(
    starLayout(
        points = 4,
        distance = 0.263f,
        diameter = 0.22f,
        radius = 0.535f,
        innerRadius = 0.3f,
        rounding = 0.12f
    ),
    starLayout(
        points = 5,
        distance = 0.26f,
        diameter = 0.212f,
        radius = 0.55f,
        innerRadius = 0.32f,
        rounding = 0.1f
    ),
    starLayout(
        points = 6,
        distance = 0.29f,
        diameter = 0.22f,
        radius = 0.54f,
        innerRadius = 0.34f,
        rounding = 0.11f
    ),
    starLayout(
        points = 7,
        distance = 0.316f,
        diameter = 0.198f,
        radius = 0.525f,
        innerRadius = 0.37f,
        rounding = 0.105f
    ),
    starLayout(
        points = 8,
        distance = 0.328f,
        diameter = 0.185f,
        radius = 0.535f,
        innerRadius = 0.38f,
        rounding = 0.102f
    )
)

private fun starLayout(
    points: Int,
    distance: Float,
    diameter: Float,
    radius: Float,
    innerRadius: Float,
    rounding: Float
) = points to ToolLayout(
    centers = List(points) { Offset(distance, 0f).rotate(it * 360.0 / points) } + Offset.Zero,
    diameter = diameter,
    angle = -90f,
    more = -1
) {
    RoundedPolygon.star(
        numVerticesPerRadius = points,
        radius = radius,
        innerRadius = innerRadius,
        rounding = CornerRounding(
            radius = rounding,
            smoothing = 0.55f
        ),
        innerRounding = CornerRounding(
            radius = if (points == 4) 0.2f else 0.09f,
            smoothing = 0.65f
        ),
        centerX = 0.5f,
        centerY = 0.5f
    ).toShape()
}

private val ovalLayouts = mapOf(
    2 to ovalLayout(
        diameter = 0.31f,
        centers = listOf(Offset(-0.255f, 0f), Offset(0.255f, 0f))
    ),
    4 to ovalLayout(
        diameter = 0.18f,
        centers = listOf(
            Offset(-0.21f, -0.11f), Offset(0.21f, -0.11f),
            Offset(0.21f, 0.11f), Offset(-0.21f, 0.11f)
        )
    ),
    6 to ovalLayout(
        diameter = 0.163f,
        centers = listOf(
            Offset(-0.36f, 0f), Offset(-0.18f, -0.12f), Offset(0.18f, -0.12f),
            Offset(0.36f, 0f), Offset(0.18f, 0.12f), Offset(-0.18f, 0.12f)
        )
    ),
    8 to ovalLayout(
        diameter = 0.134f,
        centers = listOf(
            Offset(-0.37f, 0f), Offset(-0.25f, -0.11f), Offset(0f, -0.15f), Offset(0.25f, -0.11f),
            Offset(0.37f, 0f), Offset(0.25f, 0.11f), Offset(0f, 0.15f), Offset(-0.25f, 0.11f)
        )
    )
)

private fun ovalLayout(
    diameter: Float,
    centers: List<Offset>
) = ToolLayout(
    centers = centers + Offset.Zero,
    diameter = diameter
) {
    GenericShape { size, _ -> addOval(Rect(Offset.Zero, size)) }
}

private val polygonLayouts = mapOf(
    PolygonShape.Diamond to polygonLayout(
        sides = 4,
        distance = 0.3f,
        diameter = 0.22f
    ) { widgetShapes[7].shape },
    PolygonShape.Pentagon to polygonLayout(
        sides = 5,
        distance = 0.308f,
        diameter = 0.24f
    ) { MaterialShapes.Pentagon.toShape() },
    PolygonShape.Gem to ToolLayout(
        centers = listOf(
            Offset(0f, -0.33f), Offset(0.26f, -0.165f), Offset(0.295f, 0.165f),
            Offset(0f, 0.33f), Offset(-0.295f, 0.165f), Offset(-0.26f, -0.165f), Offset.Zero
        ),
        diameter = 0.22f
    ) { MaterialShapes.Gem.toShape() },
    PolygonShape.Hexagon to polygonLayout(
        sides = 6,
        distance = 0.32f,
        diameter = 0.225f,
        angle = 30.0
    ) { widgetShapes[9].shape },
    PolygonShape.Octagon to polygonLayout(
        sides = 8,
        distance = 0.345f,
        diameter = 0.205f
    ) {
        RoundedPolygon(
            numVertices = 8,
            rounding = CornerRounding(0.22f)
        ).normalized().toShape()
    }
)

private fun polygonLayout(
    sides: Int,
    distance: Float,
    diameter: Float,
    angle: Double = 0.0,
    shape: () -> Shape
) = ToolLayout(
    centers = List(sides) {
        Offset(
            0f,
            -distance
        ).rotate(angle + it * 360.0 / sides)
    } + Offset.Zero,
    diameter = diameter,
    centerByBounds = sides % 2 != 0,
    shape = shape
)

private val capsuleLayouts = mapOf(
    2 to capsuleLayout(
        diameter = 0.35f,
        centers = listOf(Offset(0f, -0.28f), Offset(0f, 0.28f))
    ),
    4 to capsuleLayout(
        diameter = 0.265f,
        centers = listOf(
            Offset(0f, -0.302f), Offset(0.232f, 0f),
            Offset(0f, 0.302f), Offset(-0.232f, 0f)
        )
    ),
    6 to capsuleLayout(
        diameter = 0.223f,
        centers = listOf(
            Offset(0f, -0.337f), Offset(0.223f, -0.158f), Offset(0.223f, 0.158f),
            Offset(0f, 0.337f), Offset(-0.223f, 0.158f), Offset(-0.223f, -0.158f)
        )
    ),
    8 to capsuleLayout(
        diameter = 0.183f,
        centers = List(8) { index ->
            val point = Offset(0f, -1f).rotate(index * 45.0)
            Offset(point.x * 0.274f, point.y * 0.359f)
        }
    )
)

private fun capsuleLayout(
    diameter: Float,
    centers: List<Offset>
) = ToolLayout(
    centers = centers.map { it.rotate(45.0) } + Offset.Zero,
    diameter = diameter
) { PillShape }