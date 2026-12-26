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

package com.t8rin.cropper

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.t8rin.cropper.draw.DrawingOverlay
import com.t8rin.cropper.model.OutlineType
import com.t8rin.cropper.model.RectCropShape
import com.t8rin.cropper.settings.CropStyle
import com.t8rin.cropper.state.CropOverlayDrag

@Composable
fun CropOverlay(
    rect: Rect,
    fixedAspectRatio: Boolean,
    cropStyle: CropStyle,
    isOverlayDraggable: Boolean,
    onRectChange: (Rect) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val bounds = Rect(Offset.Zero, Size(width, height))
        val selection = Rect(
            left = rect.left * width,
            top = rect.top * height,
            right = rect.right * width,
            bottom = rect.bottom * height
        )
        val currentRect by rememberUpdatedState(selection)
        val changeRect by rememberUpdatedState(onRectChange)
        var handle by remember { mutableStateOf(TouchRegion.None) }

        val threshold = with(LocalDensity.current) {
            minOf(28.dp.toPx(), selection.size.minDimension / 3)
        }
        val handles = remember(selection, threshold) {
            listOf(
                selection.topLeft, selection.topRight,
                selection.centerLeft, selection.centerRight,
                selection.bottomLeft, selection.bottomRight
            ).fold(Modifier.fillMaxSize()) { modifier, point ->
                modifier.systemGestureExclusion { Rect(point, threshold) }
            }
        }
        val currentThreshold by rememberUpdatedState(threshold)

        DrawingOverlay(
            modifier = handles
                .pointerInput(bounds, fixedAspectRatio, isOverlayDraggable) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var area = currentRect
                        val gesture = CropOverlayDrag(
                            rectTemp = area,
                            position = down.position,
                            threshold = currentThreshold,
                            isOverlayDraggable = isOverlayDraggable
                        )
                        if (gesture.touchRegion == TouchRegion.None) return@awaitEachGesture

                        val ratio = area.width / area.height
                        val minSize = minOf(48.dp.toPx(), area.size.minDimension)
                        val minDimension = if (fixedAspectRatio) {
                            val scale = minSize / area.size.minDimension
                            IntSize((area.width * scale).toInt(), (area.height * scale).toInt())
                        } else {
                            IntSize(minSize.toInt(), minSize.toInt())
                        }

                        handle = gesture.touchRegion
                        try {
                            drag(down.id) { change ->
                                if (currentEvent.changes.size > 1) return@drag
                                area = gesture.updateOverlayRect(
                                    bounds = bounds,
                                    minDimension = minDimension,
                                    overlayRect = area,
                                    position = change.position,
                                    drag = change.positionChangeIgnoreConsumed(),
                                    aspectRatio = ratio,
                                    fixedAspectRatio = fixedAspectRatio
                                )
                                change.consume()
                                changeRect(
                                    Rect(
                                        left = area.left / width,
                                        top = area.top / height,
                                        right = area.right / width,
                                        bottom = area.bottom / height
                                    )
                                )
                            }
                        } finally {
                            handle = TouchRegion.None
                        }
                    }
                },
            drawOverlay = cropStyle.drawOverlay,
            rect = selection,
            cropOutline = remember { RectCropShape(id = 0, title = OutlineType.Rect.name) },
            drawGrid = cropStyle.drawGrid,
            transparentColor = cropStyle.backgroundColor,
            overlayColor = cropStyle.overlayColor,
            handleColor = cropStyle.handleColor,
            strokeWidth = cropStyle.strokeWidth,
            drawHandles = true,
            middleHandleSize = 24f,
            selectedHandle = handle
        )
    }
}