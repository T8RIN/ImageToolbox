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

package com.t8rin.imagetoolbox.feature.single_edit.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundBehind
import com.t8rin.imagetoolbox.core.ui.theme.toAmoled
import com.t8rin.imagetoolbox.core.ui.utils.helper.PredictiveBackObserver
import com.t8rin.imagetoolbox.core.ui.utils.helper.shouldUseFloatingButtons
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.buttons.FloatingButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitBackHandler
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBottomSheetDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.ScrollAnchoredColumn
import com.t8rin.imagetoolbox.core.ui.widget.modifier.AutoCornersShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.clearFocusOnTap
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.drawHorizontalStroke
import com.t8rin.imagetoolbox.core.ui.widget.modifier.onSwipeDown
import com.t8rin.imagetoolbox.core.ui.widget.modifier.toShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.withLayoutCorners
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FullscreenEditOption(
    visible: Boolean,
    canGoBack: Boolean,
    onDismiss: () -> Unit,
    useScaffold: Boolean,
    modifier: Modifier = Modifier,
    showControls: Boolean = true,
    controls: @Composable (BottomSheetScaffoldState?) -> Unit,
    fabButtons: (@Composable () -> Unit)?,
    fabButtonsVisible: Boolean = true,
    actions: @Composable RowScope.() -> Unit,
    topAppBar: @Composable (closeButton: @Composable () -> Unit) -> Unit,
    scaffoldState: BottomSheetScaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
            enabledValues = setOf(
                SheetValue.PartiallyExpanded,
                if (showControls) SheetValue.Expanded else SheetValue.PartiallyExpanded
            ),
            confirmValueChange = {
                when (it) {
                    SheetValue.Hidden -> false
                    SheetValue.Expanded -> showControls
                    else -> true
                }
            }
        )
    ),
    content: @Composable () -> Unit
) {
    val settingsState = LocalSettingsState.current
    val useFloatingButtons = shouldUseFloatingButtons()
    val fabVisibility = remember(visible) {
        MutableTransitionState(fabButtons != null && fabButtonsVisible)
    }.apply {
        targetState = fabButtons != null && fabButtonsVisible
    }
    val haveFabButtons = fabVisibility.currentState || fabVisibility.targetState

    var predictiveBackProgress by remember {
        mutableFloatStateOf(0f)
    }

    LaunchedEffect(predictiveBackProgress, visible) {
        if (!visible && predictiveBackProgress != 0f) {
            delay(400)
            predictiveBackProgress = 0f
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(tween(400)),
        exit = fadeOut(tween(400))
    ) {
        var showExitDialog by remember(visible) { mutableStateOf(false) }
        val internalOnDismiss = {
            if (!canGoBack) showExitDialog = true
            else onDismiss()
        }
        val direction = LocalLayoutDirection.current
        val density = LocalDensity.current
        var buttonsHeight by remember { mutableStateOf(0.dp) }
        val bottomSheetScope = rememberCoroutineScope()
        val isExpanded by remember {
            derivedStateOf {
                scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded ||
                        scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded
            }
        }
        val animatedPredictiveBackProgress by animateFloatAsState(predictiveBackProgress)
        val scale = (1f - animatedPredictiveBackProgress).coerceAtLeast(0.75f)


        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(0.5f * scale))
        )

        Surface(
            color = if (useScaffold) MaterialTheme.colorScheme.surface else Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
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
                .appBackgroundBehind()
        ) {
            Column {
                if (useScaffold) {
                    val screenHeight = LocalScreenSize.current.height
                    val sheetSwipeEnabled =
                        settingsState.enableSheetGestures ||
                                scaffoldState.bottomSheetState.currentValue == SheetValue.PartiallyExpanded
                                && !scaffoldState.bottomSheetState.isAnimationRunning && showControls

                    var bottomSheetPredictiveBackProgress by remember {
                        mutableFloatStateOf(0f)
                    }
                    val animatedBottomSheetPredictiveBackProgress by animateFloatAsState(
                        bottomSheetPredictiveBackProgress
                    )

                    val clean = {
                        bottomSheetPredictiveBackProgress = 0f
                    }

                    PredictiveBackObserver(
                        onProgress = { progress ->
                            bottomSheetPredictiveBackProgress = progress / 6f
                        },
                        onClean = { isCompleted ->
                            if (isCompleted) {
                                bottomSheetScope.launch {
                                    delay(150)
                                    clean()
                                }
                                scaffoldState.bottomSheetState.partialExpand()
                            }
                            clean()
                        },
                        enabled = isExpanded
                    )

                    BottomSheetScaffold(
                        topBar = {
                            topAppBar {
                                EnhancedIconButton(
                                    onClick = internalOnDismiss
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close)
                                    )
                                }
                            }
                        },
                        scaffoldState = scaffoldState,
                        sheetPeekHeight = 80.dp + WindowInsets.navigationBars.asPaddingValues()
                            .calculateBottomPadding(),
                        sheetDragHandle = null,
                        sheetShape = RectangleShape,
                        containerColor = Color.Transparent,
                        sheetContainerColor = Color.Transparent,
                        sheetShadowElevation = 0.dp,
                        sheetSwipeEnabled = sheetSwipeEnabled,
                        sheetContent = {
                            val animatedShape = AutoCornersShape(
                                (32.dp * (animatedBottomSheetPredictiveBackProgress * 10f))
                                    .coerceIn(0.dp, 32.dp)
                            )

                            Scaffold(
                                modifier = modifier
                                    .heightIn(max = screenHeight * 0.7f)
                                    .graphicsLayer {
                                        val progress = animatedBottomSheetPredictiveBackProgress
                                        scaleX = (1f - progress).coerceAtLeast(0.85f)
                                        scaleY = (1f - progress).coerceAtLeast(0.85f)
                                        transformOrigin = TransformOrigin(
                                            pivotFractionX = 0.5f,
                                            pivotFractionY = 1f
                                        )
                                        shape = animatedShape
                                        clip = progress > 0f
                                    }
                                    .clearFocusOnTap()
                                    .appBackgroundBehind(),
                                topBar = {
                                    val scope = rememberCoroutineScope()
                                    Box(
                                        modifier = Modifier.onSwipeDown(!sheetSwipeEnabled) {
                                            scope.launch {
                                                scaffoldState.bottomSheetState.partialExpand()
                                            }
                                        }
                                    ) {
                                        BottomAppBar(
                                            containerColor = BottomAppBarDefaults.containerColor.toAmoled(),
                                            modifier = Modifier
                                                .drawHorizontalStroke(true)
                                                .drawHorizontalStroke(
                                                    top = false,
                                                    enabled = showControls
                                                )
                                                .appBackgroundBehind(),
                                            actions = {
                                                actions()
                                                if (showControls) {
                                                    EnhancedIconButton(
                                                        onClick = {
                                                            scope.launch {
                                                                if (scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
                                                                    scaffoldState.bottomSheetState.partialExpand()
                                                                } else {
                                                                    scaffoldState.bottomSheetState.expand()
                                                                }
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Tune,
                                                            contentDescription = stringResource(R.string.properties)
                                                        )
                                                    }
                                                }
                                            },
                                            floatingActionButton = {
                                                androidx.compose.animation.AnimatedVisibility(
                                                    visibleState = fabVisibility,
                                                    enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                                                    exit = fadeOut() + shrinkHorizontally(
                                                        shrinkTowards = Alignment.End
                                                    )
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp,
                                                            Alignment.CenterHorizontally
                                                        ),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        fabButtons?.invoke()
                                                    }
                                                }
                                            }
                                        )
                                    }
                                },
                                containerColor = EnhancedBottomSheetDefaults.containerColor,
                            ) { contentPadding ->
                                if (showControls) {
                                    ScrollAnchoredColumn(
                                        contentPadding = contentPadding,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        ProvideContainerDefaults(
                                            color = EnhancedBottomSheetDefaults.contentContainerColor
                                        ) {
                                            controls(scaffoldState)
                                        }
                                    }
                                }
                            }
                        },
                        content = {
                            Box(Modifier.padding(it)) {
                                content()
                            }
                        }
                    )
                } else {
                    Scaffold(
                        topBar = {
                            topAppBar {
                                EnhancedIconButton(
                                    onClick = internalOnDismiss
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close)
                                    )
                                }
                            }
                        },
                        contentWindowInsets = WindowInsets()
                    ) { contentPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(contentPadding)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.then(
                                    if (haveFabButtons && showControls && useFloatingButtons) {
                                        Modifier.windowInsetsPadding(
                                            WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                                                .only(WindowInsetsSides.End)
                                        )
                                    } else Modifier
                                )
                            ) {
                                Box(
                                    Modifier
                                        .container(
                                            shape = RectangleShape,
                                            resultPadding = 0.dp
                                        )
                                        .weight(0.8f)
                                        .fillMaxHeight()
                                        .clipToBounds()
                                ) {
                                    content()
                                }

                                if (showControls) {
                                    ScrollAnchoredColumn(
                                        modifier = Modifier
                                            .weight(0.7f)
                                            .clearFocusOnTap(),
                                        contentPadding = PaddingValues(
                                            bottom = if (haveFabButtons && useFloatingButtons) buttonsHeight else 0.dp,
                                            end = if (!haveFabButtons) {
                                                WindowInsets.displayCutout.asPaddingValues()
                                                    .calculateEndPadding(direction)
                                            } else 0.dp
                                        ),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        ProvideContainerDefaults(
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                                        ) {
                                            controls(null)
                                        }
                                    }
                                }
                                if (!showControls || !useFloatingButtons) {
                                    AnimatedVisibility(
                                        visibleState = fabVisibility,
                                        enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                                        exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End)
                                    ) {
                                        Column(
                                            Modifier
                                                .container(
                                                    shape = RectangleShape,
                                                    resultPadding = 0.dp
                                                )
                                                .padding(horizontal = 20.dp)
                                                .padding(
                                                    end = WindowInsets.displayCutout
                                                        .asPaddingValues()
                                                        .calculateEndPadding(direction)
                                                )
                                                .fillMaxHeight()
                                                .navigationBarsPadding(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(
                                                8.dp,
                                                Alignment.CenterVertically
                                            )
                                        ) {
                                            fabButtons?.invoke()
                                        }
                                    }
                                }
                            }
                            if (showControls && useFloatingButtons) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visibleState = fabVisibility,
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                                    exit = fadeOut() + scaleOut(targetScale = 0.8f)
                                ) {
                                    FloatingButtonsBlock(
                                        showContainer = false,
                                        modifier = Modifier.onSizeChanged {
                                            buttonsHeight = with(density) { it.height.toDp() }
                                        }
                                    ) {
                                        fabButtons?.invoke()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (visible) {
            if (canGoBack) {
                PredictiveBackObserver(
                    onProgress = {
                        predictiveBackProgress = it / 6f
                    },
                    onClean = { isCompleted ->
                        if (isCompleted) {
                            internalOnDismiss()
                            delay(400)
                        }
                        predictiveBackProgress = 0f
                    },
                    enabled = !useScaffold || !isExpanded
                )
            } else {
                ExitBackHandler(
                    enabled = !useScaffold || !isExpanded,
                    onBack = internalOnDismiss
                )
            }

            ExitWithoutSavingDialog(
                onExit = onDismiss,
                onDismiss = { showExitDialog = false },
                visible = showExitDialog
            )
        }
    }
}