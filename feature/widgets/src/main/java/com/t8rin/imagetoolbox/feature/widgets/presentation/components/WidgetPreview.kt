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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toIntSize
import com.t8rin.imagetoolbox.core.ui.utils.animation.animate
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.widget.modifier.tappable
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetColors
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetRender
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.renderWidget
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.toolLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun WidgetPreview(
    config: WidgetConfig,
    photos: List<Bitmap?>,
    slide: Int,
    onSelectPhoto: (Int) -> Unit,
    onSelectTool: (Int) -> Unit
) {
    val context = LocalContext.current
    val colors = WidgetColors(context)
    var page by rememberSaveable(
        config.layout,
        config.toolLayout,
        config.tools.size,
        config.columns,
        config.rows
    ) {
        mutableIntStateOf(0)
    }
    val currentPage = if (config.layout == WidgetLayout.Slideshow) slide else page
    val ratio = when (config.layout) {
        WidgetLayout.Featured, WidgetLayout.Oval, WidgetLayout.PhotoTools, WidgetLayout.PhotoGrid -> 2f
        WidgetLayout.Flower -> when {
            config.petals != 2 -> 1f
            config.verticalFlower -> 0.5f
            else -> 2f
        }

        WidgetLayout.Line -> config.tools.size.coerceIn(1, 6).toFloat()
        WidgetLayout.Arc -> 1.67f
        WidgetLayout.Zigzag -> 1.85f
        WidgetLayout.Mosaic -> 4f / 3f
        WidgetLayout.Grid -> config.columns.toFloat() / config.rows
        else -> 1f
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val width = minOf(constraints.maxWidth.toFloat(), constraints.maxHeight * ratio)
        val imageSize = IntSize(width.roundToInt(), (width / ratio).roundToInt())

        val frame by produceState<WidgetRender?>(
            initialValue = null,
            config,
            photos,
            imageSize,
            currentPage,
            colors
        ) {
            if (imageSize.width == 0 || imageSize.height == 0) return@produceState
            value = withContext(Dispatchers.Default) {
                renderWidget(
                    context = context,
                    config = config,
                    width = imageSize.width,
                    height = imageSize.height,
                    colors = colors,
                    photos = photos,
                    page = currentPage
                )
            }
        }
        val preview = frame ?: return@BoxWithConstraints

        AnimatedContent(
            modifier = Modifier.aspectRatio(preview.bitmap.safeAspectRatio.animate()),
            targetState = preview,
            contentKey = { render ->
                with(render.config) {
                    listOf(
                        layout,
                        columns,
                        rows,
                        toolLayout,
                        shape,
                        shapeSeed,
                        photoLayout,
                        photoShape,
                        photoUri,
                        this.photos, fit, tools.map { it.id to it.shape }, render.page
                    )
                }
            },
            transitionSpec = { fadeIn() togetherWith fadeOut() using null },
            contentAlignment = Alignment.Center
        ) { render ->
            val current =
                render === preview && render.config == config && render.page == currentPage
            val taps = if (current) {
                Modifier.tappable(render) { offset ->
                    if (config.layout == WidgetLayout.Slideshow) {
                        if (config.photos.size > 1) {
                            val step = if (offset.x < size.width / 2f) -1 else 1
                            onSelectPhoto((slide + step).mod(config.photos.size))
                        }
                        return@tappable
                    }
                    val point = Offset(offset.x / size.width, offset.y / size.height)
                    val target =
                        render.targets.find { it.bounds.contains(point) } ?: return@tappable
                    when {
                        target.photoIndex != null -> onSelectPhoto(target.photoIndex)
                        target.toolIndex != null -> onSelectTool(target.toolIndex)
                        else -> page = (page + 1) % render.pageCount
                    }
                }
            } else {
                Modifier
            }

            Canvas(
                modifier = Modifier
                    .wrapContentSize()
                    .aspectRatio(render.bitmap.safeAspectRatio)
                    .then(taps)
            ) {
                drawImage(
                    image = render.bitmap.asImageBitmap(),
                    dstSize = size.toIntSize()
                )
            }
        }
    }
}