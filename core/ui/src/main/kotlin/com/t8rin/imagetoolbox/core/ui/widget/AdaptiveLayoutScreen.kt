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

package com.t8rin.imagetoolbox.core.ui.widget

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.animation.fancySlideTransition
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.shouldUseFloatingButtons
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitBackHandler
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.ScrollAnchoredLazyColumn
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.scrollAnchoredItem
import com.t8rin.imagetoolbox.core.ui.widget.image.imageStickyHeader
import com.t8rin.imagetoolbox.core.ui.widget.modifier.clearFocusOnTap
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.drawHorizontalStroke
import com.t8rin.imagetoolbox.core.ui.widget.utils.isExpanded
import com.t8rin.imagetoolbox.core.ui.widget.utils.rememberAvailableHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AdaptiveLayoutScreen(
    title: @Composable () -> Unit,
    onGoBack: () -> Unit,
    shouldDisableBackHandler: Boolean,
    actions: @Composable RowScope.() -> Unit,
    topAppBarPersistentActions: @Composable RowScope.() -> Unit = {},
    imagePreview: @Composable () -> Unit,
    controls: (@Composable ColumnScope.(LazyListState) -> Unit)?,
    buttons: @Composable (actions: @Composable RowScope.() -> Unit) -> Unit,
    noDataControls: @Composable () -> Unit = {},
    enableNoDataScroll: Boolean = true,
    canShowScreenData: Boolean,
    forceImagePreviewToMax: Boolean = false,
    contentPadding: Dp = 20.dp,
    showImagePreviewAsStickyHeader: Boolean = true,
    autoClearFocus: Boolean = true,
    placeImagePreview: Boolean = true,
    useRegularStickyHeader: Boolean = false,
    addHorizontalCutoutPaddingIfNoPreview: Boolean = true,
    showActionsInTopAppBar: Boolean = true,
    underTopAppBarContent: (@Composable ColumnScope.() -> Unit)? = null,
    insetsForNoData: WindowInsets = WindowInsets.navigationBars.union(
        WindowInsets.displayCutout.only(
            WindowInsetsSides.Horizontal
        )
    ),
    listState: LazyListState = rememberLazyListState(),
    placeControlsSeparately: Boolean = false,
    portraitTopPadding: Dp = 0.dp,
    isLoading: Boolean = false
) {
    val isPortrait by isPortraitOrientationAsState()
    val useFloatingButtons = shouldUseFloatingButtons()
    val showLoading = !canShowScreenData && isLoading
    val showButtons = !showLoading
    val density = LocalDensity.current
    var buttonsHeight by remember { mutableStateOf(0.dp) }
    val settingsState = LocalSettingsState.current

    val imageState = settingsState.imageHeaderState
    val isImagePreviewExpanded = imageState.isExpanded() && !useRegularStickyHeader

    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = topAppBarState, canScroll = { !isImagePreviewExpanded && !forceImagePreviewToMax }
    )

    LaunchedEffect(isImagePreviewExpanded, forceImagePreviewToMax) {
        if (isImagePreviewExpanded || forceImagePreviewToMax) {
            val limit = snapshotFlow { topAppBarState.heightOffsetLimit }
                .first { it > -Float.MAX_VALUE }
            val start = topAppBarState.heightOffset
            if (start > limit) {
                animate(
                    initialValue = start,
                    targetValue = limit,
                    animationSpec = tween(
                        durationMillis = ((start - limit) / 5f).roundToInt().coerceAtLeast(1),
                        easing = LinearEasing
                    )
                ) { value, _ ->
                    topAppBarState.heightOffset = value
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.clearFocusOnTap(autoClearFocus)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    Column(
                        modifier = Modifier.drawHorizontalStroke(enabled = underTopAppBarContent != null)
                    ) {
                        EnhancedTopAppBar(
                            type = EnhancedTopAppBarType.Large,
                            scrollBehavior = scrollBehavior,
                            title = title,
                            drawHorizontalStroke = underTopAppBarContent == null,
                            navigationIcon = {
                                EnhancedIconButton(
                                    onClick = onGoBack
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.exit)
                                    )
                                }
                            },
                            actions = {
                                if (!isPortrait && canShowScreenData && showActionsInTopAppBar) actions()
                                topAppBarPersistentActions()
                            }
                        )
                        underTopAppBarContent?.invoke(this)
                    }
                },
                contentWindowInsets = WindowInsets()
            ) { scaffoldPadding ->
                val screenWidthPx = LocalScreenSize.current.widthPx
                AnimatedContent(
                    targetState = canShowScreenData,
                    transitionSpec = {
                        fancySlideTransition(
                            isForward = targetState,
                            screenWidthPx = screenWidthPx
                        )
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(scaffoldPadding)
                ) { canShowScreenData ->
                    val listState = if (canShowScreenData) listState else rememberLazyListState()

                    if (!canShowScreenData && isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (showLoading) EnhancedLoadingIndicator()
                        }
                        return@AnimatedContent
                    }
                    if (!canShowScreenData && !enableNoDataScroll) {
                        Box(Modifier.fillMaxSize()) {
                            noDataControls()
                        }
                        return@AnimatedContent
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.then(
                            if (useFloatingButtons && canShowScreenData) {
                                Modifier.windowInsetsPadding(
                                    WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.End)
                                )
                            } else Modifier
                        )
                    ) {
                        val direction = LocalLayoutDirection.current
                        if (!isPortrait && canShowScreenData && placeImagePreview) {
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (controls != null) {
                                            Modifier.container(
                                                shape = RectangleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerLow
                                            )
                                        } else Modifier
                                    )
                                    .fillMaxHeight()
                                    .padding(
                                        start = WindowInsets
                                            .displayCutout
                                            .asPaddingValues()
                                            .calculateStartPadding(direction)
                                    )
                                    .weight(1.2f)
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                imagePreview()
                            }
                        }

                        if (placeControlsSeparately && controls != null && canShowScreenData) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clipToBounds()
                                    .padding(bottom = if (useFloatingButtons) buttonsHeight else 0.dp)
                            ) {
                                controls(listState)
                            }
                        } else {
                            val internalHeight = rememberAvailableHeight(
                                imageState = imageState,
                                expanded = forceImagePreviewToMax
                            )
                            val cutout =
                                if (!placeImagePreview && addHorizontalCutoutPaddingIfNoPreview) {
                                    WindowInsets
                                        .displayCutout
                                        .asPaddingValues()
                                        .calculateStartPadding(direction)
                                } else 0.dp

                            var isScrolled by rememberSaveable(canShowScreenData) {
                                mutableStateOf(false)
                            }
                            val scope = rememberCoroutineScope {
                                Dispatchers.Main.immediate
                            }

                            val bottomInset = WindowInsets.navigationBars.union(WindowInsets.ime)
                                .asPaddingValues().calculateBottomPadding()
                            ScrollAnchoredLazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    bottom = (if (useFloatingButtons && canShowScreenData) {
                                        maxOf(bottomInset, buttonsHeight)
                                    } else bottomInset) + (if (!isPortrait && canShowScreenData) contentPadding else 100.dp),
                                    top = if (!canShowScreenData || !isPortrait) contentPadding else portraitTopPadding,
                                    start = contentPadding + cutout,
                                    end = contentPadding
                                ),
                                modifier = Modifier
                                    .weight(
                                        if (controls == null) 0.01f
                                        else 1f
                                    )
                                    .fillMaxHeight()
                                    .clipToBounds(),
                                flingBehavior = enhancedFlingBehavior()
                            ) {
                                if (useRegularStickyHeader && isPortrait && canShowScreenData && showImagePreviewAsStickyHeader && placeImagePreview) {
                                    stickyHeader {
                                        imagePreview()
                                    }
                                } else {
                                    imageStickyHeader(
                                        visible = isPortrait && canShowScreenData && showImagePreviewAsStickyHeader && placeImagePreview,
                                        isBlocked = settingsState.imageHeaderState.isBlocked,
                                        internalHeight = internalHeight,
                                        imageBlock = imagePreview,
                                        onGloballyPositioned = {
                                            if (!isScrolled) {
                                                scope.launch {
                                                    delay(200)
                                                    listState.animateScrollToItem(0)
                                                    isScrolled = true
                                                }
                                            }
                                        }
                                    )
                                }
                                scrollAnchoredItem(
                                    key = "controls",
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (canShowScreenData) {
                                        AnimatedVisibility(
                                            visible = !showImagePreviewAsStickyHeader && isPortrait && placeImagePreview
                                        ) {
                                            imagePreview()
                                        }
                                        if (controls != null) controls(listState)
                                    } else {
                                        Box(
                                            modifier = Modifier.windowInsetsPadding(
                                                insetsForNoData
                                            )
                                        ) {
                                            noDataControls()
                                        }
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(showButtons && !isPortrait && !useFloatingButtons && canShowScreenData) {
                            buttons(actions)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showButtons && (isPortrait || useFloatingButtons || !canShowScreenData),
                modifier = Modifier
                    .align(
                        if (useFloatingButtons && canShowScreenData) Alignment.BottomEnd
                        else settingsState.fabAlignment
                    )
                    .onSizeChanged {
                        buttonsHeight = with(density) { it.height.toDp() }
                    }
            ) {
                buttons(actions)
            }

            ExitBackHandler(
                enabled = !shouldDisableBackHandler,
                onBack = onGoBack
            )
        }
    }
}