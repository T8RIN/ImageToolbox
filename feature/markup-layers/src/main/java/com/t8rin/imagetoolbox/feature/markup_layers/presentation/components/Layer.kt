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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.boxConstraints
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.canvasLeafLayers
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.groupContentSize
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.renderCopy
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.uiCornerRadiusPercent
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent

@Composable
internal fun BoxWithConstraintsScope.Layer(
    component: MarkupLayersComponent?,
    layer: UiMarkupLayer,
    onActivate: (() -> Unit)?,
    onShowContextOptions: (() -> Unit)?,
    onUpdateLayer: ((UiMarkupLayer, Boolean) -> Unit)?,
    referenceSizeOverride: Int? = null
) {
    val canEditLayer = onUpdateLayer != null && component != null

    if (layer.isGroup) {
        GroupLayer(
            component = component,
            layer = layer,
            onActivate = onActivate,
            onShowContextOptions = onShowContextOptions,
            onUpdateLayer = onUpdateLayer,
            canEditLayer = canEditLayer
        )
        return
    }

    val type = layer.type
    val cornerRadiusPercent = layer.uiCornerRadiusPercent()
    val isInteractive = !layer.isLocked && onActivate != null

    EditBox(
        modifier = if (type is LayerType.Text) Modifier.wrapContentSize(unbounded = true) else Modifier,
        state = layer.state,
        cornerRadiusPercent = cornerRadiusPercent,
        blendingMode = layer.blendingMode,
        isInteractive = isInteractive,
        onTap = {
            if (layer.state.isActive && canEditLayer) {
                layer.state.isInEditMode = true
            } else {
                onActivate?.invoke()
            }
        },
        onLongTap = {
            if (!layer.state.isActive) {
                onActivate?.invoke()
            }
            onShowContextOptions?.invoke()
        },
        preserveBoundsOnCanvasResize = type is LayerType.Shape && onUpdateLayer != null,
        content = {
            val savedSize = layer.state.contentSize.takeIf {
                it.width > 0 && it.height > 0 && onUpdateLayer == null
            }
            val density = LocalDensity.current
            val textBounds = (type as? LayerType.Text)?.boxConstraints(
                canvasWidth = this@Layer.constraints.maxWidth,
                canvasHeight = this@Layer.constraints.maxHeight
            )
            val contentModifier = when {
                savedSize != null -> Modifier.requiredSize(
                    width = with(density) { savedSize.width.toDp() },
                    height = with(density) { savedSize.height.toDp() }
                )

                textBounds != null -> with(density) {
                    Modifier.sizeIn(
                        maxWidth = textBounds.maxWidth.toDp(),
                        maxHeight = textBounds.maxHeight.toDp()
                    )
                }

                layer.isGroup || type is LayerType.Shape -> Modifier.sizeIn(
                    maxWidth = this@Layer.maxWidth,
                    maxHeight = this@Layer.maxHeight
                )

                else -> {
                    Modifier.sizeIn(
                        maxWidth = this@Layer.maxWidth / 2,
                        maxHeight = this@Layer.maxHeight / 2
                    )
                }
            }

            val renderContentSize = if (type is LayerType.Shape && onUpdateLayer != null) {
                IntSize.Zero
            } else {
                layer.state.contentSize
            }

            LayerContent(
                modifier = contentModifier,
                type = type,
                groupedLayers = layer.groupedLayers,
                textFullSize = referenceSizeOverride
                    ?: this@Layer.constraints.run { minOf(maxWidth, maxHeight) },
                textBoxWidth = if (type is LayerType.Text && type.widthRatio != null) {
                    savedSize?.width ?: textBounds?.maxWidth
                } else null,
                textBoxHeight = if (type is LayerType.Text && type.heightRatio != null) {
                    savedSize?.height ?: textBounds?.maxHeight
                } else null,
                contentSize = renderContentSize,
                layerScale = layer.state.scale,
                cornerRadiusPercent = cornerRadiusPercent,
                onTextLayout = if (layer.type is LayerType.Text && onUpdateLayer != null) {
                    { result ->
                        val visibleLineCount = if (result.didOverflowHeight) {
                            (0 until result.lineCount).count { lineIndex ->
                                result.getLineBottom(lineIndex) <= result.size.height
                            }
                        } else {
                            result.lineCount
                        }

                        if (visibleLineCount > 0 && layer.visibleLineCount != visibleLineCount) {
                            component?.updateTextLineCount(layer, visibleLineCount)
                        }
                    }
                } else null
            )
        }
    )

    if (canEditLayer) {
        EditLayerSheet(
            component = component,
            visible = layer.state.isInEditMode && !layer.isLocked,
            onDismiss = { layer.state.isInEditMode = it },
            onUpdateLayer = onUpdateLayer,
            layer = layer
        )
    }
}

@Composable
private fun BoxWithConstraintsScope.GroupLayer(
    component: MarkupLayersComponent?,
    layer: UiMarkupLayer,
    onActivate: (() -> Unit)?,
    onShowContextOptions: (() -> Unit)?,
    onUpdateLayer: ((UiMarkupLayer, Boolean) -> Unit)?,
    canEditLayer: Boolean
) {
    val density = LocalDensity.current
    val parentCanvasSize = IntegerSize(
        width = constraints.maxWidth,
        height = constraints.maxHeight
    )
    val activateGroup = if (!layer.isLocked && onActivate != null) {
        {
            if (layer.state.isActive && canEditLayer) {
                layer.state.isInEditMode = true
            } else {
                onActivate()
            }
        }
    } else null

    val leafLayers = layer.canvasLeafLayers(canvasSize = parentCanvasSize)
    Box(
        modifier = Modifier.matchParentSize().layerTapScale(layer),
        contentAlignment = Alignment.Center
    ) {
        leafLayers.forEach { child ->
            this@GroupLayer.Layer(
                component = null,
                layer = child.renderCopy(isActive = layer.state.isActive),
                onActivate = null,
                onShowContextOptions = null,
                onUpdateLayer = null
            )
        }
    }

    if (!layer.isLocked && (activateGroup != null || onShowContextOptions != null)) {
        leafLayers.forEach { child ->
            val hitContentSize = child.state.contentSize
                .takeIf(IntSize::isSpecified)
                ?: IntSize(1, 1)

            EditBox(
                state = child.state.copy(
                    isActive = false,
                    isInEditMode = false
                ),
                cornerRadiusPercent = child.uiCornerRadiusPercent(),
                isInteractive = true,
                tapOwner = layer.state,
                onTap = { activateGroup?.invoke() },
                onLongTap = {
                    if (!layer.state.isActive) {
                        activateGroup?.invoke()
                    }
                    onShowContextOptions?.invoke()
                }
            ) {
                Box(
                    modifier = Modifier.requiredSize(
                        width = with(density) { hitContentSize.width.toDp() },
                        height = with(density) { hitContentSize.height.toDp() }
                    )
                )
            }
        }
    }

    val measuredContentSize = layer.groupContentSize()
        ?.takeIf { it.isSpecified() }
        ?: layer.state.contentSize.takeIf { it.isSpecified() }
        ?: IntSize(1, 1)

    SideEffect {
        layer.state.syncCanvasGeometry(
            canvasSize = parentCanvasSize,
            contentSize = measuredContentSize,
            forceScaleAdjustment = true
        )
    }

    if (canEditLayer && component != null && onUpdateLayer != null) {
        EditLayerSheet(
            component = component,
            visible = layer.state.isInEditMode && !layer.isLocked,
            onDismiss = { layer.state.isInEditMode = it },
            onUpdateLayer = onUpdateLayer,
            layer = layer
        )
    }
}

private fun IntSize.isSpecified(): Boolean = width > 0 && height > 0

internal fun Modifier.layerTapScale(layer: UiMarkupLayer): Modifier = drawWithContent {
    val scale = layer.state.tapScale
    if (scale == 1f) drawContent()
    else {
        val pivot = layer.selectionFrame()?.bounds?.center ?: layer.state.offset
        scale(scale, center + pivot) { this@drawWithContent.drawContent() }
    }
}
