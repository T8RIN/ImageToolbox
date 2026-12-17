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

package com.t8rin.imagetoolbox.core.ui.widget.image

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
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.rememberFilename
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.PredictiveBackObserver
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.provider.ImageColorInfo
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.utils.provider.colorInfo
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.modifier.toShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.withLayoutCorners
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.modalsheet.FullscreenPopup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.engawapg.lib.zoomable.ScrollGesturePropagation
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable
import kotlin.math.roundToInt


@Composable
fun ImagePager(
    visible: Boolean,
    selectedUri: Uri?,
    uris: List<Uri>?,
    onNavigate: (Screen) -> Unit,
    onUriSelected: (Uri?) -> Unit,
    onShare: (Uri) -> Unit,
    onDismiss: () -> Unit,
    extraDataType: ExtraDataType? = null,
    imageModel: (Uri, Int) -> Any = { uri, _ -> uri }
) {
    val useOpaqueBackground = LocalSettingsState.current.useOpaqueImageViewerBackground

    FullscreenPopup {
        val updateHdrMode = rememberPictureHdrMode(visible)
        var predictiveBackProgress by remember {
            mutableFloatStateOf(0f)
        }
        val animatedPredictiveBackProgress by animateFloatAsState(predictiveBackProgress)
        val scale = (1f - animatedPredictiveBackProgress).coerceAtLeast(0.75f)

        LaunchedEffect(predictiveBackProgress, visible) {
            if (!visible && predictiveBackProgress != 0f) {
                delay(600)
                predictiveBackProgress = 0f
            }
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(500)),
            exit = fadeOut(tween(500))
        ) {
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
                    delay(600)
                    draggableState.snapTo(true)
                }
            }

            val scope = rememberCoroutineScope()
            var editUri by rememberSaveable {
                mutableStateOf<Uri?>(null)
            }
            val pagerState = rememberPagerState(
                initialPage = selectedUri?.let {
                    uris?.indexOf(it)
                }?.takeIf { it >= 0 } ?: 0,
                pageCount = {
                    uris?.size ?: 0
                }
            )
            var currentPreview by remember { mutableStateOf<PagerPreview?>(null) }
            var imageColorInfo by remember { mutableStateOf<Pair<Uri, ImageColorInfo>?>(null) }
            LaunchedEffect(pagerState.currentPage) {
                onUriSelected(
                    uris?.getOrNull(pagerState.currentPage)
                )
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
                val imageErrorPages = remember {
                    mutableStateListOf<Int>()
                }
                var hideControls by remember(animatedPredictiveBackProgress) {
                    mutableStateOf(false)
                }
                val selectedUriFilename = selectedUri?.let { rememberFilename(it) }
                val tiffDocuments = if (extraDataType == ExtraDataType.Pdf) emptyMap()
                else rememberTiffPages(
                    pagerState = pagerState,
                    uriAt = { uris?.getOrNull(it) }
                )
                val tiffPages = tiffDocuments[pagerState.currentPage]
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = if (extraDataType == ExtraDataType.Pdf) 1 else 5,
                    pageSpacing = if (pagerState.pageCount > 1) 16.dp
                    else 0.dp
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
                        val uri = uris?.getOrNull(page)
                        val tiff = tiffDocuments[page]
                        val model = tiff?.model ?: uri?.let { imageModel(it, page) }
                        var preview by remember(model) { mutableStateOf<PagerPreview?>(null) }
                        val isImageLoaded = preview != null
                        var pageColorInfo by remember(uri) { mutableStateOf<ImageColorInfo?>(null) }
                        if (page == pagerState.currentPage) {
                            val colorInfo = pageColorInfo
                            val pagePreview = preview
                            SideEffect {
                                currentPreview = pagePreview
                                imageColorInfo =
                                    if (uri != null && colorInfo != null) uri to colorInfo else null
                            }
                        }
                        val zoomState = rememberZoomState()
                        LaunchedEffect(isImageLoaded) {
                            if (!isImageLoaded) zoomState.reset()
                        }
                        Picture(
                            showTransparencyChecker = false,
                            shimmerEnabled = false,
                            model = model,
                            modifier = Modifier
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
                                    zoomEnabled = isImageLoaded,
                                    zoomState = zoomState,
                                    scrollGesturePropagation = ScrollGesturePropagation.NotZoomed,
                                    onTap = {
                                        if (!pagerState.isScrollInProgress && page == pagerState.currentPage) {
                                            hideControls = !hideControls
                                        }
                                    }
                                )
                                .pagerRegions(
                                    model = model,
                                    preview = preview,
                                    enabled = visible && page == pagerState.currentPage
                                ),
                            enableUltraHDRSupport = visible && page == pagerState.currentPage,
                            onHdrGainmapChanged = updateHdrMode,
                            contentScale = ContentScale.Fit,
                            shape = RectangleShape,
                            onLoading = {
                                preview = null
                                if (tiff == null) pageColorInfo = null
                                imageErrorPages.remove(page)
                            },
                            onSuccess = {
                                preview = PagerPreview(it, zoomState)
                                pageColorInfo = it.result.image.colorInfo()
                                tiff?.onLoaded(it.result)
                                imageErrorPages.remove(page)
                            },
                            onError = {
                                preview = null
                                pageColorInfo = null
                                if (page !in imageErrorPages) imageErrorPages.add(page)
                            },
                            error = { ImageViewerError() }
                        )
                        if (tiff == null) {
                            val loading = !isImageLoaded && page !in imageErrorPages
                            var aspectRatio by remember(model) { mutableStateOf<Float?>(null) }
                            if (loading && page == pagerState.currentPage && model is Uri) {
                                LaunchedEffect(model) {
                                    aspectRatio = withContext(Dispatchers.IO) {
                                        model.imageSize()?.aspectRatio
                                    }
                                }
                            }
                            ImageViewerShimmer(
                                visible = loading,
                                aspectRatio = aspectRatio
                            )
                        }
                    }
                }
                val showTopBar by remember(draggableState, hideControls) {
                    derivedStateOf {
                        draggableState.offset == 0f && !hideControls
                    }
                }
                val selectedUriFileSize = selectedUri?.let { rememberFileSize(it) }
                val showBottomHist = pagerState.currentPage !in imageErrorPages
                val showBottomBar by remember(draggableState, hideControls) {
                    derivedStateOf {
                        draggableState.offset == 0f && !hideControls
                    }
                }

                AnimatedVisibility(
                    visible = showTopBar,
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
                                uri = selectedUri,
                                colorInfo = imageColorInfo?.takeIf { it.first == selectedUri }?.second,
                                onShare = onShare,
                                name = { selectedUriFilename },
                                fileSize = {
                                    selectedUriFileSize?.takeIf { it > 0 }
                                        ?.let { humanFileSize(it) }
                                }
                            )
                        },
                        actions = {
                            AnimatedVisibility(
                                visible = !uris.isNullOrEmpty(),
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut()
                            ) {
                                EnhancedIconButton(
                                    onClick = {
                                        if (tiffPages == null) {
                                            editUri = selectedUri
                                        } else scope.launch {
                                            runCatching {
                                                withContext(Dispatchers.IO) {
                                                    tiffPages.document.cachePage(tiffPages.page)
                                                }
                                            }.onSuccess { editUri = it }
                                                .onFailure(AppToastHost::showFailureToast)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EditAlt,
                                        contentDescription = stringResource(R.string.edit),
                                        tint = White
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            AnimatedVisibility(!uris.isNullOrEmpty()) {
                                EnhancedIconButton(
                                    onClick = {
                                        onDismiss()
                                        onUriSelected(null)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.exit),
                                        tint = White
                                    )
                                }
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showBottomBar,
                    modifier = Modifier.align(Alignment.BottomEnd),
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.scrim.copy(0.5f))
                            .navigationBarsPadding()
                            .padding(
                                WindowInsets.displayCutout
                                    .only(
                                        WindowInsetsSides.Horizontal
                                    )
                                    .asPaddingValues()
                            )
                            .padding(16.dp)
                    ) {
                        TiffPageSelector(tiffDocuments[pagerState.settledPage])
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ImageViewerTitle(
                                    uri = selectedUri,
                                    name = selectedUriFilename ?: stringResource(R.string.image),
                                    page = pagerState.currentPage,
                                    pageCount = pagerState.pageCount,
                                    modifier = Modifier.weight(1f, false)
                                )
                            }
                            if (showBottomHist) {
                                ImageViewerHistogram(
                                    preview = currentPreview,
                                    model = if (tiffPages != null) tiffPages.histogramBitmap
                                    else currentPreview?.histogramModel
                                )
                            } else {
                                Spacer(Modifier.height(50.dp))
                            }
                        }
                    }
                }
            }

            ProcessImagesPreferenceSheet(
                uris = listOfNotNull(editUri),
                extraDataType = extraDataType,
                visible = editUri != null,
                onDismiss = {
                    editUri = null
                },
                onNavigate = onNavigate
            )

            PredictiveBackObserver(
                onProgress = {
                    predictiveBackProgress = it / 6f
                },
                onClean = { isCompleted ->
                    if (isCompleted) {
                        onDismiss()
                        onUriSelected(null)
                        delay(400)
                    }
                    predictiveBackProgress = 0f
                },
                enabled = visible
            )
        }
    }
}