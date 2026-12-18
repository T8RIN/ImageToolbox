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

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withSave
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.t8rin.imagetoolbox.core.data.image.utils.drawBitmap
import com.t8rin.imagetoolbox.core.data.image.utils.static
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiFont
import com.t8rin.imagetoolbox.core.ui.theme.toColor
import com.t8rin.imagetoolbox.core.ui.utils.helper.toBrush
import com.t8rin.imagetoolbox.core.ui.widget.image.SubcomposePicture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.AutoCornersShape
import com.t8rin.imagetoolbox.core.ui.widget.text.OutlineParams
import com.t8rin.imagetoolbox.core.ui.widget.text.OutlinedText
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.MinTextBoxSize
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.ShapeContentInsetDp
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.buildPictureShadowRenderData
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.buildShapeShadowRenderData
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.buildTextShadowRenderData
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.calculateShadowPadding
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.calculateTextLayerMetrics
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.createTextLayerTypeface
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.drawShapeLayer
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.drawTextHighlights
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.drawTextLines
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.forOutline
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.justifiedText
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.letterSpacing
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.resolveLayerShadowRasterScale
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.resolveShapeLayerRenderData
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.styledText
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.textAlign
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.textDirection
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.updateSpanGradients
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.withDecorations
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.withWordSpacing
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.renderCopy
import kotlin.math.roundToInt
import androidx.compose.ui.text.style.TextGeometricTransform as ComposeTextGeometricTransform

@Composable
internal fun LayerContent(
    modifier: Modifier = Modifier,
    type: LayerType,
    groupedLayers: List<UiMarkupLayer> = emptyList(),
    textFullSize: Int,
    textBoxWidth: Int? = null,
    textBoxHeight: Int? = null,
    contentSize: IntSize = IntSize.Zero,
    layerScale: Float = 1f,
    maxLines: Int = Int.MAX_VALUE,
    cornerRadiusPercent: Int = 0,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null
) {
    if (groupedLayers.isNotEmpty()) {
        GroupLayerContent(
            modifier = modifier,
            groupedLayers = groupedLayers,
            referenceSize = textFullSize
        )
    } else {
        when (type) {
            is LayerType.Picture -> PictureLayerContent(
                modifier = modifier,
                type = type,
                cornerRadiusPercent = cornerRadiusPercent,
                layerScale = layerScale
            )

            is LayerType.Text -> TextLayerContent(
                modifier = modifier,
                type = type,
                textFullSize = textFullSize,
                textBoxWidth = textBoxWidth,
                textBoxHeight = textBoxHeight,
                layerScale = layerScale,
                maxLines = maxLines,
                onTextLayout = onTextLayout
            )

            is LayerType.Shape -> ShapeLayerContent(
                modifier = modifier,
                type = type,
                textFullSize = textFullSize,
                contentSize = contentSize,
                layerScale = layerScale
            )
        }
    }
}

@Composable
private fun GroupLayerContent(
    modifier: Modifier,
    groupedLayers: List<UiMarkupLayer>,
    referenceSize: Int
) {
    val renderLayers = remember(groupedLayers) {
        groupedLayers.map(UiMarkupLayer::renderCopy)
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        renderLayers.forEach { layer ->
            Layer(
                component = null,
                layer = layer,
                onActivate = null,
                onShowContextOptions = null,
                onUpdateLayer = null,
                referenceSizeOverride = referenceSize
            )
        }
    }
}

@Composable
private fun ShapeLayerContent(
    modifier: Modifier,
    type: LayerType.Shape,
    textFullSize: Int,
    contentSize: IntSize,
    layerScale: Float
) {
    val density = LocalDensity.current
    val shapeContentInsetPx = with(density) { ShapeContentInsetDp.dp.toPx() }
    val shadowRasterScale = remember(layerScale) {
        resolveLayerShadowRasterScale(layerScale)
    }
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val renderData = remember(
            type,
            textFullSize,
            contentSize,
            constraints.maxWidth,
            constraints.maxHeight,
            shapeContentInsetPx
        ) {
            resolveShapeLayerRenderData(
                type = type,
                referenceSize = textFullSize.toFloat(),
                contentSize = contentSize.toIntegerSize(),
                maxWidth = constraints.maxWidth.toFloat(),
                maxHeight = constraints.maxHeight.toFloat(),
                contentInsetPx = shapeContentInsetPx
            )
        }

        Box(
            modifier = Modifier
                .requiredSize(
                    width = with(density) { renderData.width.toDp() },
                    height = with(density) { renderData.height.toDp() }
                )
                .drawWithCache {
                    val shadow = buildShapeShadowRenderData(
                        type = type,
                        data = renderData,
                        rasterScale = shadowRasterScale
                    )

                    onDrawWithContent {
                        shadow?.let { shadowData ->
                            drawContext.canvas.nativeCanvas.apply {
                                withSave {
                                    val rasterScale = shadowData.rasterScale.coerceAtLeast(1f)
                                    scale(1f / rasterScale, 1f / rasterScale)
                                    drawBitmap(
                                        shadowData.bitmap,
                                        renderData.contentLeft * rasterScale + shadowData.left,
                                        renderData.contentTop * rasterScale + shadowData.top,
                                        null
                                    )
                                }
                            }
                        }
                        drawContent()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = with(density) { renderData.contentLeft.toDp() },
                        top = with(density) { renderData.contentTop.toDp() },
                        end = with(density) { (renderData.width - renderData.contentLeft - renderData.contentWidth).toDp() },
                        bottom = with(density) { (renderData.height - renderData.contentTop - renderData.contentHeight).toDp() }
                    )
            ) {
                drawShapeLayer(
                    type = type,
                    data = renderData
                )
            }
        }
    }
}

@Composable
private fun PictureLayerContent(
    modifier: Modifier,
    type: LayerType.Picture,
    cornerRadiusPercent: Int,
    layerScale: Float
) {
    val density = LocalDensity.current
    var previewBitmap by remember(type.imageData) {
        mutableStateOf<Bitmap?>(null)
    }
    val shadowPadding = remember(type.shadow) {
        calculateShadowPadding(type.shadow)
    }
    val shadowRasterScale = remember(layerScale) {
        resolveLayerShadowRasterScale(layerScale)
    }

    Box(
        modifier = modifier
            .drawWithCache {
                val contentWidth = (
                        size.width -
                                shadowPadding.leftPx -
                                shadowPadding.rightPx
                        )
                    .coerceAtLeast(1f)
                val contentHeight = (
                        size.height -
                                shadowPadding.topPx -
                                shadowPadding.bottomPx
                        )
                    .coerceAtLeast(1f)
                val shadow = previewBitmap?.let { bitmap ->
                    buildPictureShadowRenderData(
                        sourceBitmap = bitmap,
                        shadow = type.shadow,
                        targetWidth = contentWidth,
                        targetHeight = contentHeight,
                        cornerRadiusPercent = cornerRadiusPercent,
                        rasterScale = shadowRasterScale
                    )
                }

                onDrawWithContent {
                    shadow?.let { shadowData ->
                        drawContext.canvas.nativeCanvas.apply {
                            withSave {
                                val rasterScale = shadowData.rasterScale.coerceAtLeast(1f)
                                scale(1f / rasterScale, 1f / rasterScale)
                                drawBitmap(
                                    shadowData.bitmap,
                                    shadowPadding.leftPx * rasterScale + shadowData.left,
                                    shadowPadding.topPx * rasterScale + shadowData.top,
                                    null
                                )
                            }
                        }
                    }
                    drawContent()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        SubcomposePicture(
            model = remember(type.imageData) {
                ImageRequest.Builder(appContext)
                    .data(type.imageData)
                    .static()
                    .allowHardware(false)
                    .size(1600)
                    .build()
            },
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(
                    start = with(density) { shadowPadding.leftPx.toDp() },
                    top = with(density) { shadowPadding.topPx.toDp() },
                    end = with(density) { shadowPadding.rightPx.toDp() },
                    bottom = with(density) { shadowPadding.bottomPx.toDp() }
                )
                .clip(AutoCornersShape(cornerRadiusPercent)),
            showTransparencyChecker = false,
            allowHardware = false,
            onSuccess = {
                previewBitmap = it.result.image.toBitmap()
            },
            onError = {
                previewBitmap = null
            }
        )
    }
}

@Composable
private fun TextLayerContent(
    modifier: Modifier,
    type: LayerType.Text,
    textFullSize: Int,
    textBoxWidth: Int?,
    textBoxHeight: Int?,
    layerScale: Float,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val style = LocalTextStyle.current
    val fontFamily = type.font.toUiFont().fontFamily
    val typeface = remember(type.font, type.decorations) { createTextLayerTypeface(type) }
    val textMetrics = remember(
        type.size,
        typeface,
        type.geometricTransform,
        type.shadow,
        type.lineSpacing,
        type.textPadding,
        textFullSize,
        density
    ) {
        context.calculateTextLayerMetrics(
            type = type,
            textFullSize = textFullSize,
            typeface = typeface
        )
    }
    val padding =
        if (textBoxWidth != null || textBoxHeight != null) textMetrics.padding.rounded() else textMetrics.padding
    val mergedStyle = remember(
        style,
        type,
        fontFamily,
        textMetrics,
        density
    ) {
        style.copy(
            color = type.color.toColor(),
            fontSize = with(density) { textMetrics.fontSizePx.toSp() },
            lineHeight = with(density) { textMetrics.lineHeightPx.toSp() },
            letterSpacing = type.letterSpacing(
                textMetrics.fontSizePx,
                density,
                style.letterSpacing
            ),
            fontFamily = fontFamily,
            textGeometricTransform = type.geometricTransform?.let {
                ComposeTextGeometricTransform(
                    scaleX = it.scaleX,
                    skewX = it.skewX
                )
            },
            textAlign = type.textAlign,
            textDirection = type.textDirection(style.textDirection)
        ).withDecorations(type).let { textStyle ->
            type.gradientPalette?.takeIf { type.spans.isEmpty() }?.let { palette ->
                textStyle.copy(
                    brush = Brush.horizontalGradient(palette.colors.map { Color(it.colorInt) })
                )
            } ?: textStyle
        }
    }
    val outlineParams = remember(type) {
        type.outline?.let {
            OutlineParams(
                color = Color(it.color),
                brush = type.outlineGradientPalette?.let { palette ->
                    Brush.horizontalGradient(palette.colors.map { Color(it.colorInt) })
                },
                stroke = Stroke(
                    width = it.width,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
    val shadowRasterScale = remember(layerScale) {
        resolveLayerShadowRasterScale(layerScale)
    }
    var textLayoutResult by remember(
        type,
        textFullSize,
        maxLines,
        density
    ) {
        mutableStateOf<TextLayoutResult?>(null)
    }

    val content = @Composable { layoutText: AnnotatedString ->
        OutlinedText(
            text = layoutText,
            outlineText = if (outlineParams != null && type.spans.isNotEmpty()) {
                remember(layoutText) { layoutText.forOutline() }
            } else layoutText,
            style = mergedStyle,
            outlineParams = outlineParams,
            maxLines = maxLines,
            propagateMinConstraints = true,
            onTextLayout = { result ->
                result.updateSpanGradients()
                textLayoutResult = result
                onTextLayout?.invoke(result)
            },
            modifier = with(density) {
                Modifier
                    .then(textBoxWidth?.let { Modifier.width(it.toDp()) }
                        ?: Modifier.widthIn(min = MinTextBoxSize))
                    .then(textBoxHeight?.let { Modifier.height(it.toDp()) }
                        ?: Modifier.heightIn(min = MinTextBoxSize))
            }
                .drawWithCache {
                    val textLeft = padding.leftPx
                    val innerHeight = size.height - padding.verticalPx
                    val textTop =
                        padding.topPx + ((innerHeight - (textLayoutResult?.size?.height ?: 0)) / 2f)
                            .roundToInt().coerceAtLeast(0)
                    val shadow = textLayoutResult?.let {
                        buildTextShadowRenderData(
                            type = type,
                            textMetrics = textMetrics,
                            textLayoutResult = it,
                            rasterScale = shadowRasterScale
                        )
                    }

                    val backgroundBrush = type.backgroundGradientPalette?.let { palette ->
                        type.backgroundGradientGeometry.withPalette(palette).toBrush()
                    }
                    onDrawWithContent {
                        if (backgroundBrush != null) drawRect(backgroundBrush)
                        else drawRect(type.backgroundColor.toColor())
                        shadow?.let { shadowData ->
                            drawContext.canvas.nativeCanvas.apply {
                                withSave {
                                    scale(
                                        1f / shadowData.rasterScale,
                                        1f / shadowData.rasterScale
                                    )
                                    drawBitmap(
                                        bitmap = shadowData.bitmap,
                                        top = textTop * shadowData.rasterScale + shadowData.top,
                                        left = textLeft * shadowData.rasterScale + shadowData.left
                                    )
                                }
                            }
                        }
                        textLayoutResult?.let {
                            translate(textLeft, textTop) { drawTextHighlights(type, it) }
                        }
                        drawContent()
                        textLayoutResult?.let {
                            translate(textLeft, textTop) { drawTextLines(type, it) }
                        }
                    }
                }
                .padding(
                    start = with(density) { padding.leftPx.toDp() },
                    top = with(density) { padding.topPx.toDp() },
                    end = with(density) { padding.rightPx.toDp() },
                    bottom = with(density) { padding.bottomPx.toDp() }
                )
                .wrapContentHeight()
        )
    }
    if (type.alignment == LayerType.Text.Alignment.Justify) {
        val textMeasurer = rememberTextMeasurer(cacheSize = 0)
        val layoutDirection = LocalLayoutDirection.current
        BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
            val boxWidth = minOf(textBoxWidth ?: constraints.maxWidth, constraints.maxWidth)
            val layoutWidth =
                (boxWidth - padding.leftPx.roundToInt() - padding.rightPx.roundToInt())
                    .coerceAtLeast(1)
            val layoutText =
                remember(type, mergedStyle, layoutWidth, textMeasurer) {
                    type.styledText().justifiedText(
                        wordSpacing = type.wordSpacing,
                        textMeasurer = textMeasurer,
                        style = mergedStyle,
                        maxWidth = layoutWidth,
                        density = density,
                        layoutDirection = layoutDirection
                    )
                }
            content(layoutText)
        }
    } else {
        val layoutText = remember(type) {
            type.styledText().withWordSpacing(type.wordSpacing)
        }
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            content(layoutText)
        }
    }
}

private fun IntSize.toIntegerSize(): IntegerSize = IntegerSize(
    width = width.coerceAtLeast(0),
    height = height.coerceAtLeast(0)
)
