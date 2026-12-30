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
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.DashboardCustomize
import com.t8rin.imagetoolbox.core.resources.icons.Image
import com.t8rin.imagetoolbox.core.resources.icons.RestartAlt
import com.t8rin.imagetoolbox.core.resources.icons.Timer
import com.t8rin.imagetoolbox.core.resources.icons.ViewColumn
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberPrevious
import com.t8rin.imagetoolbox.core.ui.widget.controls.ImageReorderCarousel
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerBorderColor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PhotoLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PhotoToolShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.RandomShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.photoGrid
import kotlin.math.roundToInt

@Composable
internal fun PhotoCollectionControls(
    config: WidgetConfig,
    photos: List<Bitmap?>,
    onChange: (WidgetConfig) -> Unit,
    onSelectPhoto: (Int) -> Unit,
    onReorder: (List<Uri>) -> Unit,
    onAdd: () -> Unit
) {
    val images = remember(config.photos) { config.photos.map { it.uri.toUri() } }
    ImageReorderCarousel(
        images = images,
        onReorder = onReorder,
        onNeedToAddImage = onAdd,
        onNeedToRemoveImageAt = { index ->
            onReorder(images.toMutableList().apply { removeAt(index) })
        },
        onNavigate = {},
        minimumImageCount = 1,
        onImageClick = onSelectPhoto
    )
    if (config.layout == WidgetLayout.Slideshow) {
        val locale = LocalConfiguration.current.locales[0]
        val format = remember(locale) {
            MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
        }
        AnimatedVisibility(visible = images.size > 1) {
            DataSelector(
                value = config.intervalMinutes,
                entries = remember { listOf(0, 15, 30, 60, 180, 360, 720, 1440) },
                onValueChange = { onChange(config.copy(intervalMinutes = it)) },
                title = stringResource(R.string.widget_photo_interval),
                titleIcon = Icons.Outlined.Timer,
                itemContentText = {
                    when {
                        it == 0 -> stringResource(R.string.disabled)
                        it < 60 -> format.format(Measure(it, MeasureUnit.MINUTE))
                        else -> format.format(Measure(it / 60, MeasureUnit.HOUR))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                spanCount = 1
            )
        }
    } else {
        AnimatedVisibility(visible = images.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoLayoutSelector(
                    config = config,
                    photos = photos,
                    onChange = onChange
                )
                val grid = config.photoLayout == PhotoLayout.Grid
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EnhancedSliderItem(
                        visible = grid,
                        value = config.columns,
                        title = stringResource(R.string.columns),
                        icon = Icons.Outlined.ViewColumn,
                        valueRange = 1f..6f,
                        steps = 4,
                        internalStateTransformation = Float::roundToInt,
                        onValueChange = { onChange(config.copy(columns = it.roundToInt())) },
                        shape = ShapeDefaults.top
                    )
                    WidgetSlider(
                        value = config.spacing,
                        title = R.string.spacing,
                        range = 0f..2f,
                        shape = if (grid) ShapeDefaults.bottom else ShapeDefaults.large,
                        onChange = { onChange(config.copy(spacing = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoLayoutSelector(
    config: WidgetConfig,
    photos: List<Bitmap?>,
    onChange: (WidgetConfig) -> Unit
) {
    val layouts = remember(photos.size) {
        if (photos.size == 2) {
            listOf(
                PhotoLayout.Left, PhotoLayout.Right, PhotoLayout.Top,
                PhotoLayout.Bottom, PhotoLayout.Row, PhotoLayout.Column
            )
        } else PhotoLayout.entries
    }
    val state = rememberLazyListState(layouts.indexOf(config.photoLayout).coerceAtLeast(0))

    Column(
        modifier = Modifier.container(
            shape = ShapeDefaults.large,
            resultPadding = 0.dp
        )
    ) {
        TitleItem(
            icon = Icons.Outlined.DashboardCustomize,
            text = stringResource(R.string.layout),
            modifier = Modifier.padding(start = 16.dp, top = 12.dp)
        )
        LazyRow(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .fadingEdges(state),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            flingBehavior = enhancedFlingBehavior()
        ) {
            items(layouts) { option ->
                val selected = config.photoLayout == option
                Layout(
                    modifier = Modifier
                        .size(104.dp, 58.dp)
                        .container(
                            shape = ShapeDefaults.default,
                            color = selectableContainerColor(
                                selected = selected,
                                unselectedColor = MaterialTheme.colorScheme.surface
                            ),
                            borderColor = selectableContainerBorderColor(selected),
                            resultPadding = 0.dp
                        )
                        .hapticsClickable { onChange(config.copy(photoLayout = option)) }
                        .padding(6.dp),
                    content = {
                        photos.forEach { photo ->
                            if (photo == null) Box(Modifier)
                            else Image(
                                bitmap = photo.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.clip(RoundedCornerShape(15))
                            )
                        }
                    }
                ) { measurables, constraints ->
                    val width = constraints.maxWidth
                    val height = constraints.maxHeight
                    val bounds = Rect(0f, 0f, width.toFloat(), height.toFloat())
                    val targets = config.copy(photoLayout = option).photoGrid(bounds).targets
                    val children = measurables.zip(targets) { child, target ->
                        val rect = target.bounds
                        val size =
                            Constraints.fixed(rect.width.roundToInt(), rect.height.roundToInt())
                        child.measure(size) to rect.topLeft
                    }
                    layout(width, height) {
                        children.forEach { [child, position] ->
                            child.place(position.x.roundToInt(), position.y.roundToInt())
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PhotoShapeSheet(
    config: WidgetConfig,
    selectedPhoto: Int?,
    onChange: (WidgetConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val previous = rememberPrevious(selectedPhoto) { _, index -> index != null }
    val index = selectedPhoto ?: previous ?: return
    val combined = config.layout == WidgetLayout.PhotoTools
    val photo = config.photos.getOrNull(index)
    if (!combined && photo == null) return

    fun setShape(value: Int?) {
        val updated = if (combined) {
            config.copy(photoShape = value ?: PhotoToolShape)
        } else {
            val photos = config.photos.toMutableList()
            photos[index] = photos[index].copy(shape = value)
            config.copy(photos = photos)
        }
        onChange(if (value == RandomShape) updated.shuffleShape(value) else updated)
    }

    EnhancedModalBottomSheet(
        visible = selectedPhoto != null,
        onDismiss = { if (!it) onDismiss() },
        title = {
            TitleItem(
                icon = Icons.Outlined.Image,
                text = stringResource(R.string.collage_slot)
            )
        },
        confirmButton = {
            EnhancedIconButton(
                onClick = { setShape(null) },
                containerColor = MaterialTheme.colorScheme.errorContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null
                )
            }
            EnhancedButton(
                onClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        Column(Modifier.padding(12.dp)) {
            WidgetShapeSelector(
                shape = if (combined) config.photoShape else photo?.shape ?: config.shape,
                onChange = { setShape(it) }
            )
        }
    }
}