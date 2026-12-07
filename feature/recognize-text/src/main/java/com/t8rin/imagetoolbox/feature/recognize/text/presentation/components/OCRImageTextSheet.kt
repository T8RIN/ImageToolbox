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

package com.t8rin.imagetoolbox.feature.recognize.text.presentation.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.derivative.EnhancedZoomableModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.engawapg.lib.zoomable.ZoomState
import net.engawapg.lib.zoomable.rememberZoomState
import kotlin.math.roundToInt

@Composable
internal fun OCRImageTextSheet(
    bitmap: Bitmap,
    hocr: String,
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val imageSize = remember(bitmap) { Size(bitmap.width.toFloat(), bitmap.height.toFloat()) }
    val zoomState = rememberZoomState(contentSize = imageSize, key = bitmap)
    LaunchedEffect(visible, zoomState) {
        if (visible) zoomState.reset()
    }
    EnhancedZoomableModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        zoomState = zoomState,
        selectable = true,
        title = {
            TitleItem(
                text = stringResource(R.string.select_text),
                icon = Icons.Outlined.SelectAll
            )
        }
    ) {
        val lines by produceState<List<OCRImageTextDocument.Line>?>(null, bitmap, hocr) {
            value = withContext(Dispatchers.Default) {
                OCRImageTextDocument.read(bitmap, hocr)
            }
        }

        val textLines = lines
        when {
            textLines == null -> EnhancedLoadingIndicator()
            textLines.isEmpty() -> Text(
                text = stringResource(R.string.picture_has_no_text),
                textAlign = TextAlign.Center
            )

            else -> SelectableOCRImage(bitmap, imageSize, zoomState, textLines)
        }
    }
}

@Composable
private fun SelectableOCRImage(
    bitmap: Bitmap,
    imageSize: Size,
    zoomState: ZoomState,
    lines: List<OCRImageTextDocument.Line>
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val viewport = Size(maxWidth.value, maxHeight.value)
        val scale =
            ContentScale.Fit.computeScaleFactor(imageSize, viewport).scaleX * zoomState.scale
        val imageWidth = (imageSize.width * scale).dp
        val imageHeight = (imageSize.height * scale).dp
        val imageLeft = (maxWidth - imageWidth) / 2
        val imageTop = (maxHeight - imageHeight) / 2

        Picture(
            model = remember(bitmap) { bitmap.asImageBitmap() },
            contentScale = ContentScale.Fit,
            showTransparencyChecker = false,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = zoomState.scale
                    scaleY = zoomState.scale
                    translationX = zoomState.offsetX
                    translationY = zoomState.offsetY
                }
        )
        // SelectionContainer resolves text offsets in layout coordinates, so only the image uses a layer transform.
        Layout(
            modifier = Modifier.matchParentSize(),
            content = {
                lines.forEach { line ->
                    val height = imageHeight * line.bounds.height
                    BasicText(
                        text = line.text,
                        style = TextStyle(
                            color = Color.Transparent,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = with(density) {
                                (height * OCRImageTextDocument.FONT_SIZE_RATIO).toSp()
                            },
                            lineHeight = with(density) { height.toSp() },
                            textDirection = line.direction,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.None
                            )
                        ),
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        ) { measurables, constraints ->
            val textLines = measurables.mapIndexed { index, measurable ->
                val width = (imageWidth * lines[index].bounds.width).roundToPx().coerceAtLeast(1)
                measurable.measure(Constraints.fixedWidth(width))
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                val left = imageLeft.toPx() + zoomState.offsetX
                val top = imageTop.toPx() + zoomState.offsetY
                textLines.forEachIndexed { index, textLine ->
                    val bounds = lines[index].bounds
                    textLine.place(
                        x = (left + imageWidth.toPx() * bounds.left).roundToInt(),
                        y = (top + imageHeight.toPx() * bounds.top).roundToInt()
                    )
                }
            }
        }
    }
}