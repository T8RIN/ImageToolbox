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

package com.t8rin.imagetoolbox.feature.markup_layers.domain

import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.Outline
import com.t8rin.imagetoolbox.core.settings.domain.model.FontType

data class MarkupLayer(
    val type: LayerType,
    val position: LayerPosition,
    val contentSize: IntegerSize = IntegerSize.Zero,
    val visibleLineCount: Int? = null,
    val cornerRadiusPercent: Int = 0,
    val isLocked: Boolean = false,
    val isBackground: Boolean = false,
    val blendingMode: BlendingMode = BlendingMode.SrcOver,
    val groupedLayers: List<MarkupLayer> = emptyList()
)

data class LayerPosition(
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val isFlippedHorizontally: Boolean = false,
    val isFlippedVertically: Boolean = false,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val alpha: Float = 1f,
    val currentCanvasSize: IntegerSize,
    val coerceToBounds: Boolean,
    val isVisible: Boolean
)

typealias DomainTextDecoration = LayerType.Text.Decoration

data class TextGeometricTransform(
    val scaleX: Float = 1f,
    val skewX: Float = 0f
)

data class DropShadow(
    val color: Int = 0xFF000000.toInt(),
    val offsetX: Float = 0f,
    val offsetY: Float = 6f,
    val blurRadius: Float = 12f
) {
    companion object {
        val Default = DropShadow()

        val BlurRadiusRange: ClosedFloatingPointRange<Float>
            get() = 0f..100f

        val OffsetXRange: ClosedFloatingPointRange<Float>
            get() = -64f..64f

        val OffsetYRange: ClosedFloatingPointRange<Float>
            get() = -64f..64f
    }
}

sealed interface LayerType {
    data class Text(
        val color: Int,
        val size: Float,
        val font: FontType?,
        val backgroundColor: Int,
        val text: String,
        val decorations: List<Decoration>,
        val outline: Outline?,
        val alignment: Alignment,
        val geometricTransform: TextGeometricTransform? = null,
        val shadow: DropShadow? = null,
        val gradientPalette: GradientPalette? = null,
        val backgroundGradientPalette: GradientPalette? = null,
        val outlineGradientPalette: GradientPalette? = null,
        val backgroundGradientGeometry: GradientGeometry = GradientGeometry(),
        val widthRatio: Float? = null,
        val heightRatio: Float? = null,
        val lineSpacing: Float = 1f,
        val wordSpacing: Float = 1f,
        val letterSpacing: Float = 0f,
        val textPadding: Float = 0f,
        val spans: List<Span> = emptyList()
    ) : LayerType {

        data class Span(
            val start: Int,
            val end: Int,
            val decorations: Set<Decoration>,
            val color: Int? = null,
            val highlight: Int? = null,
            val font: FontType? = null,
            val size: Float? = null,
            val letterSpacing: Float? = null,
            val gradientPalette: GradientPalette? = null
        )

        enum class Decoration {
            Bold, Italic, Underline, DoubleUnderline, WavyUnderline,
            Overline, LineThrough, Superscript, Subscript
        }

        enum class Alignment {
            Start, Center, End, Justify
        }

        companion object {
            val FontScaleRange = 0.01f..1f

            val Default by lazy {
                Text(
                    color = -16777216,
                    size = 0.5f,
                    font = null,
                    backgroundColor = 0,
                    text = "Text",
                    decorations = listOf(),
                    outline = null,
                    alignment = Alignment.Start,
                    geometricTransform = null,
                    shadow = null
                )
            }
        }
    }

    sealed class Picture(
        open val imageData: Any,
        open val shadow: DropShadow? = null
    ) : LayerType {
        data class Image(
            override val imageData: Any,
            override val shadow: DropShadow? = null,
            val originalImageData: Any? = null
        ) : Picture(
            imageData = imageData,
            shadow = shadow
        ) {
            fun withEditedImage(data: Any) = copy(
                imageData = data,
                originalImageData = originalImageData ?: imageData
            )
        }

        data class Sticker(
            override val imageData: Any,
            override val shadow: DropShadow? = null
        ) : Picture(
            imageData = imageData,
            shadow = shadow
        )
    }

    data class Shape(
        val shapeMode: ShapeMode,
        val color: Int,
        val strokeWidth: Float = 16f,
        val widthRatio: Float = 0.35f,
        val heightRatio: Float = 0.35f,
        val isPaddingEnabled: Boolean = true,
        val shadow: DropShadow? = null,
        val gradientPalette: GradientPalette? = null,
        val fillGradientPalette: GradientPalette? = null,
        val gradientGeometry: GradientGeometry = GradientGeometry(),
        val fillGradientGeometry: GradientGeometry = GradientGeometry()
    ) : LayerType {

        companion object {
            val SizeRatioRange = 0.05f..0.5f
            val StrokeWidthRange = 1f..64f

            val Default by lazy {
                Shape(
                    shapeMode = ShapeMode.Star(),
                    color = -16777216,
                    strokeWidth = 16f,
                    widthRatio = 0.35f,
                    heightRatio = 0.35f,
                    shadow = null
                )
            }
        }
    }
}

internal fun LayerType.layerCornerRadiusPercent(value: Int): Int = when (this) {
    is LayerType.Shape -> 0
    else -> value.coerceIn(0, 50)
}
