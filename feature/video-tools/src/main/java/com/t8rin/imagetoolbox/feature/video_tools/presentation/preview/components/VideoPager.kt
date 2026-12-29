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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.EditAlt
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.White
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.rememberFilename
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.PredictiveBackObserver
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageViewerTitle
import com.t8rin.imagetoolbox.core.ui.widget.image.MetadataPreviewButton
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.toShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.withLayoutCorners
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.modalsheet.FullscreenPopup
import kotlin.math.roundToInt
import net.engawapg.lib.zoomable.ScrollGesturePropagation
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable

@Composable
internal fun VideoPager(
    uris: List<Uri>,
    selectedUri: Uri?,
    onNavigate: (Screen) -> Unit,
    onShare: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val visible = selectedUri != null && uris.isNotEmpty()
    val useOpaqueBackground = LocalSettingsState.current.useOpaqueImageViewerBackground

    FullscreenPopup {
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(500)),
            exit = fadeOut(tween(500))
        ) {
            var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
            val animatedPredictiveBackProgress by animateFloatAsState(predictiveBackProgress)
            val scale = (1f - animatedPredictiveBackProgress).coerceAtLeast(0.75f)
            val density = LocalDensity.current
            val screenHeight =
                LocalScreenSize.current.height + WindowInsets.systemBars.asPaddingValues()
                    .let { it.calculateTopPadding() + it.calculateBottomPadding() }
            val anchors = with(density) {
                DraggableAnchors {
                    true at 0f
                    false at -screenHeight.toPx()
                }
            }

            val draggableState = remember(anchors) {
                AnchoredDraggableState(
                    initialValue = true,
                    anchors = anchors
                )
            }

            LaunchedEffect(draggableState.settledValue) {
                if (!draggableState.settledValue) {
                    onDismiss()
                }
            }

            val player = VideoPreviewPlayer.remember()
            val pagerState = rememberPagerState(
                initialPage = uris.indexOf(selectedUri).coerceAtLeast(0),
                pageCount = { uris.size }
            )
            val uri = uris.getOrNull(pagerState.currentPage)
            var editUri by rememberSaveable { mutableStateOf<Uri?>(null) }
            var hideControls by remember { mutableStateOf(false) }

            LaunchedEffect(visible, editUri, pagerState.currentPage) {
                if (!visible || editUri != null || pagerState.currentPage != pagerState.settledPage) {
                    player.pause()
                }
            }
            LaunchedEffect(player.playing) {
                hideControls = player.playing
            }

            val progress by remember(draggableState) {
                derivedStateOf {
                    draggableState.progress(
                        from = false,
                        to = true
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .withLayoutCorners { corners ->
                        graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            shape = corners.toShape(animatedPredictiveBackProgress)
                            clip = true
                        }
                    }
                    .background(
                        if (useOpaqueBackground) Color.Black.copy(alpha = progress)
                        else MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f * progress)
                    )
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    pageSpacing = 16.dp
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .offset {
                                IntOffset(
                                    x = 0,
                                    y = -draggableState.requireOffset().roundToInt()
                                )
                            }
                    ) {
                        val video = uris[page]
                        val zoomState = rememberZoomState()
                        val modifier = Modifier
                            .fillMaxSize()
                            .systemBarsPadding()
                            .displayCutoutPadding()
                            .anchoredDraggable(
                                state = draggableState,
                                enabled = zoomState.scale < 1.01f && !pagerState.isScrollInProgress,
                                orientation = Orientation.Vertical,
                                reverseDirection = true,
                                flingBehavior = AnchoredDraggableDefaults.flingBehavior(
                                    animationSpec = tween(500),
                                    state = draggableState
                                )
                            )
                            .zoomable(
                                zoomState = zoomState,
                                scrollGesturePropagation = ScrollGesturePropagation.NotZoomed,
                                onTap = {
                                    if (!pagerState.isScrollInProgress && page == pagerState.currentPage) {
                                        hideControls = !hideControls
                                    }
                                }
                            )
                        if (page == pagerState.settledPage) {
                            player.Content(video, modifier)
                        } else {
                            Picture(
                                model = video,
                                modifier = modifier,
                                showTransparencyChecker = false,
                                shimmerEnabled = false,
                                contentScale = ContentScale.Fit,
                                shape = RectangleShape
                            )
                        }
                    }
                }

                val showControls by remember(draggableState) {
                    derivedStateOf { draggableState.offset == 0f && !hideControls }
                }
                AnimatedVisibility(
                    visible = showControls && !pagerState.isScrollInProgress,
                    modifier = Modifier.align(Alignment.Center),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    player.PlayButton()
                }

                val filename = uri?.let { rememberFilename(it) }
                val fileSize = rememberFileSize(uri)
                AnimatedVisibility(
                    visible = showControls,
                    modifier = Modifier.fillMaxWidth(),
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically()
                ) {
                    EnhancedTopAppBar(
                        colors = EnhancedTopAppBarDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)
                        ),
                        type = EnhancedTopAppBarType.Center,
                        drawHorizontalStroke = false,
                        title = {
                            MetadataPreviewButton(
                                uri = uri,
                                onShare = {
                                    player.pause()
                                    onShare(it)
                                },
                                name = { filename },
                                imageSize = { player.size },
                                fileSize = {
                                    fileSize.takeIf { it > 0 }
                                        ?.let { humanFileSize(it) }
                                }
                            )
                        },
                        actions = {
                            EnhancedIconButton(
                                onClick = { editUri = uri }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditAlt,
                                    contentDescription = null,
                                    tint = White
                                )
                            }
                        },
                        navigationIcon = {
                            EnhancedIconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = White
                                )
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showControls,
                    modifier = Modifier.align(Alignment.BottomEnd),
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.scrim.copy(0.5f))
                            .navigationBarsPadding()
                            .padding(
                                WindowInsets.displayCutout
                                    .only(WindowInsetsSides.Horizontal)
                                    .asPaddingValues()
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ImageViewerTitle(
                            uri = uri,
                            name = filename ?: stringResource(R.string.video),
                            page = pagerState.currentPage,
                            pageCount = pagerState.pageCount,
                            modifier = Modifier.weight(1f)
                        )
                        player.Timeline()
                    }
                }
            }

            ProcessImagesPreferenceSheet(
                uris = listOfNotNull(editUri),
                extraDataType = ExtraDataType.Video,
                visible = editUri != null,
                onDismiss = { editUri = null },
                onNavigate = onNavigate
            )

            PredictiveBackObserver(
                onProgress = { predictiveBackProgress = it / 6f },
                onClean = { isCompleted ->
                    if (isCompleted) onDismiss()
                    predictiveBackProgress = 0f
                },
                enabled = visible
            )
        }
    }
}