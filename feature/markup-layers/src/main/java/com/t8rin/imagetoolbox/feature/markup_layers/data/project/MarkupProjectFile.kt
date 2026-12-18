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

package com.t8rin.imagetoolbox.feature.markup_layers.data.project

import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode

data class MarkupProjectFile(
    val version: Int = MarkupProjectVersion,
    val background: BackgroundSnapshot,
    val layers: List<LayerSnapshot>,
    val lastLayers: List<LayerSnapshot>,
    val undoneLayers: List<LayerSnapshot>,
    val history: List<EditorSnapshot> = emptyList(),
    val redoHistory: List<EditorSnapshot> = emptyList(),
)

data class EditorSnapshot(
    val background: BackgroundSnapshot,
    val layers: List<LayerSnapshot>,
)

data class BackgroundSnapshot(
    val type: BackgroundType,
    val assetPath: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val color: Int? = null,
    val gradientPalette: String? = null,
    val gradientAngle: Float = 0f,
    val gradientType: String? = null,
    val gradientCenterX: Float = 0.5f,
    val gradientCenterY: Float = 0.5f,
    val gradientRadius: Float = 1f,
)

data class LayerSnapshot(
    val type: LayerSnapshotType,
    val position: PositionSnapshot,
    val contentWidth: Int? = null,
    val contentHeight: Int? = null,
    val visibleLineCount: Int? = null,
    val cornerRadiusPercent: Int = 0,
    val isLocked: Boolean = false,
    val isBackground: Boolean = false,
    val blendingMode: Int = BlendingMode.SrcOver.value,
    val text: TextSnapshot? = null,
    val picture: PictureSnapshot? = null,
    val shape: ShapeSnapshot? = null,
    val groupedLayers: List<LayerSnapshot> = emptyList(),
)

data class PositionSnapshot(
    val scale: Float,
    val rotation: Float,
    val isFlippedHorizontally: Boolean = false,
    val isFlippedVertically: Boolean = false,
    val offsetX: Float,
    val offsetY: Float,
    val alpha: Float,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val coerceToBounds: Boolean,
    val isVisible: Boolean,
)

data class TextSnapshot(
    val color: Int,
    val size: Float,
    val font: FontSnapshot?,
    val backgroundColor: Int,
    val text: String,
    val decorations: List<String>,
    val outline: OutlineSnapshot?,
    val alignment: String,
    val geometricTransform: TextGeometricTransformSnapshot? = null,
    val shadow: DropShadowSnapshot? = null,
    val gradientPalette: String? = null,
    val backgroundGradientPalette: String? = null,
    val outlineGradientPalette: String? = null,
    val backgroundGradientType: String? = null,
    val backgroundGradientAngle: Float = 0f,
    val backgroundGradientCenterX: Float = 0.5f,
    val backgroundGradientCenterY: Float = 0.5f,
    val backgroundGradientRadius: Float = 1f,
    val widthRatio: Float? = null,
    val heightRatio: Float? = null,
    val lineSpacing: Float = 1f,
    val wordSpacing: Float = 1f,
    val letterSpacing: Float = 0f,
    val textPadding: Float = 0f,
    val spans: List<TextSpanSnapshot> = emptyList()
)

data class TextSpanSnapshot(
    val start: Int,
    val end: Int,
    val decorations: List<String>,
    val color: Int? = null,
    val highlight: Int? = null,
    val font: FontSnapshot? = null,
    val size: Float? = null,
    val letterSpacing: Float? = null,
    val gradientPalette: String? = null
)

data class PictureSnapshot(
    val assetPath: String? = null,
    val value: String? = null,
    val shadow: DropShadowSnapshot? = null,
    val originalAssetPath: String? = null,
)

data class ShapeSnapshot(
    val modeName: String? = null,
    val modeOrdinal: Int = 0,
    val color: Int,
    val strokeWidth: Float,
    val widthRatio: Float,
    val heightRatio: Float,
    val isPaddingEnabled: Boolean = true,
    val fillColor: Int? = null,
    val rotationDegrees: Int? = null,
    val cornerRadius: Float? = null,
    val vertices: Int? = null,
    val isRegular: Boolean? = null,
    val innerRadiusRatio: Float? = null,
    val sizeScale: Float? = null,
    val angle: Float? = null,
    val shadow: DropShadowSnapshot? = null,
    val gradientPalette: String? = null,
    val fillGradientPalette: String? = null,
    val gradientType: String? = null,
    val fillGradientType: String? = null,
    val gradientAngle: Float = 0f,
    val gradientCenterX: Float = 0.5f,
    val gradientCenterY: Float = 0.5f,
    val gradientRadius: Float = 1f,
    val fillGradientAngle: Float = 0f,
    val fillGradientCenterX: Float = 0.5f,
    val fillGradientCenterY: Float = 0.5f,
    val fillGradientRadius: Float = 1f,
)

data class FontSnapshot(
    val type: FontSnapshotType,
    val resourceId: Int? = null,
    val path: String? = null,
    val resourceName: String? = null,
    val familyKey: String? = null,
    val assetPath: String? = null,
    val filename: String? = null,
)

data class OutlineSnapshot(
    val color: Int,
    val width: Float,
)

data class TextGeometricTransformSnapshot(
    val scaleX: Float = 1f,
    val skewX: Float = 0f,
)

data class DropShadowSnapshot(
    val color: Int,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val blurRadius: Float = 0f,
)

enum class BackgroundType {
    None, Image, Color
}

enum class LayerSnapshotType {
    Text, Image, Sticker, Shape
}

enum class FontSnapshotType {
    File, Resource
}
