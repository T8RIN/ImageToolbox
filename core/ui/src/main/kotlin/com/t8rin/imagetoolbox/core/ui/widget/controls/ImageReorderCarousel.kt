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

package com.t8rin.imagetoolbox.core.ui.widget.controls

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Add
import com.t8rin.imagetoolbox.core.resources.icons.MoreVert
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeForPreview
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.shareUris
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.longPress
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagePager
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.utils.sortedByType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem

@Composable
fun ImageReorderCarousel(
    images: List<Uri>?,
    onReorder: (List<Uri>) -> Unit,
    modifier: Modifier = Modifier
        .container(ShapeDefaults.extraLarge),
    onNeedToAddImage: () -> Unit,
    onNeedToRemoveImageAt: (Int) -> Unit,
    onNavigate: (Screen) -> Unit,
    title: String = stringResource(R.string.images_order),
    minimumImageCount: Int = 2,
    onImageClick: ((Int) -> Unit)? = null
) {
    val data = remember { mutableStateOf(images.orEmpty().withReorderKeys()) }

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reorderScroll = rememberReorderScroll(listState)
    val state = rememberReorderableRowState(
        listState = listState,
        reorderScroll = reorderScroll,
        order = data,
        key = ReorderableUri::key
    )
    val finishReorder by rememberUpdatedState { key: String ->
        if (reorderScroll.finish(key)) {
            val updated = data.value.map(ReorderableUri::uri)
            if (updated != images) onReorder(updated)
        } else {
            data.value = images.orEmpty().withReorderKeys(data.value)
        }
    }

    LaunchedEffect(images) {
        val updated = images.orEmpty()
        if (data.value.map(ReorderableUri::uri) != updated) {
            val added = updated.size > data.value.size
            data.value = updated.withReorderKeys(data.value)
            if (added) listState.animateScrollToItem(updated.lastIndex)
        }
    }

    var previewUri by rememberSaveable {
        mutableStateOf<Uri?>(null)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        ) {
            Text(
                fontWeight = FontWeight.Medium,
                text = title,
                modifier = Modifier.padding(start = 8.dp),
                fontSize = 18.sp
            )
            EnhancedIconButton(
                onClick = onNeedToAddImage,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                forceMinimumInteractiveComponentSize = false,
                modifier = Modifier
                    .padding(start = 8.dp, end = 8.dp)
                    .size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add),
                    modifier = Modifier.size(20.dp)
                )
            }

            SortButton(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(30.dp),
                onSortTypeSelected = { sortType ->
                    scope.launch(Dispatchers.Default) {
                        val newValue = images
                            .orEmpty()
                            .sortedByType(
                                sortType = sortType
                            )

                        withContext(Dispatchers.Main.immediate) {
                            data.value = newValue.withReorderKeys(data.value)
                            onReorder(newValue)
                        }
                    }
                }
            )
        }
        Box(Modifier.consumeReorderGestures(state)) {
            val dragging = state.isAnyItemDragging
            val showButton = data.value.size > minimumImageCount && !dragging
            LazyRow(
                state = listState,
                userScrollEnabled = !dragging,
                modifier = Modifier.fadingEdges(scrollableState = listState),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                itemsIndexed(
                    items = data.value,
                    key = { _, item -> item.key }
                ) { index, item ->
                    val uri = item.uri
                    ReorderableItem(
                        state = state,
                        key = item.key
                    ) { isDragging ->
                        val alpha by animateFloatAsState(if (isDragging) 0.3f else 0.6f)
                        val shape = animateShape(
                            if (showButton) ShapeDefaults.top
                            else ShapeDefaults.default
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .draggableHandle(
                                        enabled = data.value.size > 1,
                                        dragGestureDetector = reorderScroll.detector(item.key),
                                        onDragStarted = { haptics.longPress() },
                                        onDragStopped = { finishReorder(item.key) }
                                    )
                                    .scale(
                                        animateFloatAsState(
                                            if (isDragging) 1.05f
                                            else 1f
                                        ).value
                                    )
                                    .container(
                                        shape = shape,
                                        color = Color.Transparent,
                                        resultPadding = 0.dp
                                    )
                                    .hapticsClickable {
                                        if (onImageClick == null) previewUri = uri
                                        else onImageClick(index)
                                    }
                            ) {
                                Picture(
                                    model = uri,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RectangleShape,
                                    contentScale = ContentScale.Fit
                                )
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .background(
                                            MaterialTheme.colorScheme
                                                .surfaceContainer
                                                .copy(alpha)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            BoxAnimatedVisibility(
                                visible = showButton,
                                enter = expandVertically(
                                    animationSpec = tween(300),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(tween(300)),
                                exit = shrinkVertically(
                                    animationSpec = tween(300),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(tween(300)),
                                modifier = Modifier.width(120.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .width(120.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EnhancedButton(
                                        contentPadding = PaddingValues(),
                                        onClick = { onNeedToRemoveImageAt(index) },
                                        enabled = showButton,
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(
                                            0.5f
                                        ),
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                        shape = ShapeDefaults.bottomStart,
                                        modifier = Modifier
                                            .height(30.dp)
                                            .width(86.dp)
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.remove),
                                            fontSize = 11.sp
                                        )
                                    }
                                    ReorderItemMoveMenu(
                                        button = { onClick ->
                                            EnhancedButton(
                                                contentPadding = PaddingValues(),
                                                onClick = onClick,
                                                enabled = showButton,
                                                containerColor = MaterialTheme
                                                    .colorScheme.secondaryContainer.copy(0.4f),
                                                contentColor = MaterialTheme
                                                    .colorScheme.onSecondaryContainer.copy(0.8f),
                                                shape = ShapeDefaults.bottomEnd,
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .offset(
                                                            x = (-0.5).dp,
                                                            y = (-0.5).dp
                                                        )
                                                )
                                            }
                                        },
                                        modifier = Modifier.size(30.dp),
                                        canMoveToStart = index > 0,
                                        canMoveToEnd = index < data.value.lastIndex,
                                        onMoveToStart = {
                                            data.value = data.value.toMutableList().apply {
                                                add(0, removeAt(index))
                                            }
                                            onReorder(data.value.map(ReorderableUri::uri))
                                            scope.launch { listState.animateScrollToItem(0) }
                                        },
                                        onMoveToEnd = {
                                            val targetIndex = data.value.lastIndex
                                            data.value = data.value.toMutableList().apply {
                                                add(removeAt(index))
                                            }
                                            onReorder(data.value.map(ReorderableUri::uri))
                                            scope.launch {
                                                listState.animateScrollToItem(targetIndex)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (!LocalInspectionMode.current && onImageClick == null) {
        ImagePager(
            visible = previewUri != null,
            selectedUri = previewUri,
            uris = images,
            onNavigate = onNavigate,
            onUriSelected = { previewUri = it },
            onShare = { context.shareUris(listOf(it)) },
            onDismiss = { previewUri = null }
        )
    }
}

@Preview
@Composable
private fun Preview() = ImageToolboxThemeForPreview(true) {
    ImageReorderCarousel(
        images = List(10) { "$it".toUri() },
        onReorder = {},
        onNeedToAddImage = {},
        onNavigate = {},
        onNeedToRemoveImageAt = {}
    )
}