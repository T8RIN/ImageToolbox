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

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import com.t8rin.imagetoolbox.core.settings.presentation.model.IconShape
import com.t8rin.imagetoolbox.core.settings.presentation.utils.toShape

internal val widgetShapes by lazy {
    with(MaterialShapes) {
        listOf(
            IconShape(CircleShape),
            IconShape(Cookie6Sided.toShape()),
            IconShape(Triangle.toShape()),
            IconShape(Clover8Leaf.toShape()),
            IconShape(Ghostish.toShape()),
            IconShape(Cookie4Sided.toShape()),
            IconShape(Sunny.toShape()),
            IconShape(roundedDiamond),
            IconShape(RectangleShape),
            IconShape(
                RoundedPolygon(
                    numVertices = 6,
                    rounding = CornerRounding(0.2f)
                ).normalized().toShape()
            )
        ) + listOf(
            Flower, Clover4Leaf, Gem, Arch, Heart, Slanted, Puffy, Diamond,
            Cookie7Sided, Cookie9Sided, Cookie12Sided, VerySunny, Oval, Pill, Fan,
            SemiCircle, ClamShell, PuffyDiamond, Bun, SoftBurst, Burst, SoftBoom,
            Boom, Arrow, Pentagon, PixelCircle, PixelTriangle
        ).map { IconShape(it.toShape()) } + IconShape.customShapes + IconShape(RoundedCornerShape(11))
    }
}

private val roundedDiamond = GenericShape { size, _ ->
    val side = size.minDimension * 0.84f
    addRoundRect(
        RoundRect(
            left = 0f,
            top = 0f,
            right = side,
            bottom = side,
            radiusX = side * 0.28f,
            radiusY = side * 0.28f
        )
    )
    transform(
        Matrix().apply {
            translate(size.width / 2, size.height / 2)
            rotateZ(45f)
            translate(-side / 2, -side / 2)
        }
    )
}