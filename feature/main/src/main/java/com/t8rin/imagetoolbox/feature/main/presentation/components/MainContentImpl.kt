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

package com.t8rin.imagetoolbox.feature.main.presentation.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import com.t8rin.imagetoolbox.core.settings.domain.model.SnowfallMode
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundBehind
import com.t8rin.imagetoolbox.core.ui.utils.helper.ProvidesValue
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.provider.rememberCurrentLifecycleEvent
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.modifier.realisticSnowfall
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
internal fun MainContentImpl(
    layoutDirection: LayoutDirection,
    isSheetSlideable: Boolean,
    sideSheetState: DrawerState,
    sheetExpanded: Boolean,
    isGrid: Boolean,
    onGetClipList: (List<Uri>) -> Unit,
    onNavigate: (Screen) -> Unit,
    onToggleFavorite: (Screen) -> Unit,
    onReorderScreens: (List<Screen>, Boolean) -> Unit,
    onReorderDragStateChange: (Boolean) -> Unit,
    onShowFeaturesFall: () -> Unit,
    onTryGetUpdate: () -> Unit,
    isUpdateAvailable: Boolean,
    lastUsedTools: List<UiLastUsedTool>
) {
    val settingsState = LocalSettingsState.current

    var selectedNavigationItem by rememberSaveable { mutableIntStateOf(0) }
    val showFavoriteTabInGroupedMode =
        settingsState.groupOptionsByTypes && settingsState.showFavoriteToolsInGroupedMode
    val favoriteIndex = when {
        !settingsState.showFavoriteAsLast -> 0
        settingsState.groupOptionsByTypes -> Screen.typedEntries.size
        else -> 1
    }
    val floating = settingsState.useFloatingNavigationBar
    val canSearchScreens = settingsState.screensSearchEnabled
    var showScreenSearch by rememberSaveable(canSearchScreens) { mutableStateOf(false) }
    var screenSearchKeyword by rememberSaveable(canSearchScreens) { mutableStateOf("") }
    val currentScreenList by filteredScreenListFor(
        screenSearchKeyword = screenSearchKeyword,
        selectedNavigationItem = selectedNavigationItem,
        showScreenSearch = showScreenSearch
    )

    LaunchedEffect(
        settingsState.groupOptionsByTypes,
        showFavoriteTabInGroupedMode,
        settingsState.showFavoriteAsLast,
        selectedNavigationItem
    ) {
        val lastNavigationIndex = when {
            showFavoriteTabInGroupedMode -> Screen.typedEntries.size
            settingsState.groupOptionsByTypes -> Screen.typedEntries.lastIndex
            else -> 1
        }

        if (selectedNavigationItem > lastNavigationIndex) {
            selectedNavigationItem = lastNavigationIndex
        }
    }

    LocalLayoutDirection.ProvidesValue(layoutDirection) {
        val snowfallMode = settingsState.snowfallMode

        val event = rememberCurrentLifecycleEvent()

        val showSnowfall by remember(snowfallMode, event) {
            derivedStateOf {
                when (snowfallMode) {
                    SnowfallMode.Auto -> {
                        LocalDate.now().run {
                            (monthValue == 12 && dayOfMonth >= 22) || (monthValue == 1 && dayOfMonth <= 11)
                        }
                    }

                    SnowfallMode.Enabled -> true
                    SnowfallMode.Disabled -> false
                }
            }
        }

        var blockTopBarScroll by remember { mutableStateOf(false) }
        val scrollBehavior = if (showSnowfall) {
            TopAppBarDefaults.pinnedScrollBehavior(
                canScroll = { !blockTopBarScroll }
            )
        } else {
            TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
                canScroll = { !blockTopBarScroll }
            )
        }
        val scrollConnection = remember(scrollBehavior) {
            object : NestedScrollConnection by scrollBehavior.nestedScrollConnection {
                override suspend fun onPostFling(
                    consumed: Velocity,
                    available: Velocity
                ): Velocity = if (blockTopBarScroll) {
                    Velocity.Zero
                } else {
                    scrollBehavior.nestedScrollConnection.onPostFling(consumed, available)
                }
            }
        }

        val topBar: @Composable () -> Unit = {
            MainTopAppBar(
                scrollBehavior = scrollBehavior,
                onShowFeaturesFall = onShowFeaturesFall,
                sideSheetState = sideSheetState,
                isSheetSlideable = isSheetSlideable,
                onNavigate = onNavigate,
                type = if (showSnowfall) {
                    EnhancedTopAppBarType.Medium
                } else {
                    EnhancedTopAppBarType.Large
                },
                modifier = Modifier.realisticSnowfall(
                    color = MaterialTheme.colorScheme.primary,
                    enabled = showSnowfall
                )
            )
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        blockTopBarScroll = false
                    }
                }
                .nestedScroll(scrollConnection),
            topBar = {
                val colorScheme = MaterialTheme.colorScheme

                var key by remember {
                    mutableStateOf(colorScheme.primary)
                }

                LaunchedEffect(colorScheme) {
                    delay(200)
                    key = colorScheme.primary
                }

                if (showSnowfall) {
                    key(key) {
                        topBar()
                    }
                } else {
                    topBar()
                }
            },
            bottomBar = {
                AnimatedVisibility(
                    visible = (!floating && (!isGrid || sheetExpanded)) || (showScreenSearch && canSearchScreens),
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    AnimatedContent(
                        targetState = Triple(
                            first = settingsState.groupOptionsByTypes,
                            second = showFavoriteTabInGroupedMode,
                            third = Pair(
                                settingsState.showFavoriteAsLast,
                                showScreenSearch && canSearchScreens
                            )
                        ),
                        transitionSpec = { fadeIn() togetherWith fadeOut() }
                    ) { [groupOptionsByTypes, showFavorite, favoriteState] ->
                        val [showFavoriteAsLast, searching] = favoriteState

                        Box(Modifier.appBackgroundBehind(), propagateMinConstraints = true) {
                            if (groupOptionsByTypes && !searching) {
                                MainNavigationBar(
                                    selectedIndex = selectedNavigationItem,
                                    showFavorite = showFavorite,
                                    showFavoriteAsLast = showFavoriteAsLast,
                                    onValueChange = { selectedNavigationItem = it }
                                )
                            } else if (!searching) {
                                MainNavigationBarForFavorites(
                                    selectedIndex = selectedNavigationItem,
                                    showFavoriteAsLast = showFavoriteAsLast,
                                    onValueChange = { selectedNavigationItem = it }
                                )
                            } else {
                                SearchableBottomBar(
                                    searching = true,
                                    updateAvailable = isUpdateAvailable,
                                    onTryGetUpdate = onTryGetUpdate,
                                    screenSearchKeyword = screenSearchKeyword,
                                    onUpdateSearch = {
                                        screenSearchKeyword = it
                                    },
                                    onCloseSearch = {
                                        showScreenSearch = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets()
        ) { contentPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                val showNavRail =
                    isGrid && screenSearchKeyword.isEmpty() && !sheetExpanded

                AnimatedVisibility(
                    visible = showNavRail,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    AnimatedContent(
                        targetState = floating to Triple(
                            first = settingsState.groupOptionsByTypes,
                            second = showFavoriteTabInGroupedMode,
                            third = settingsState.showFavoriteAsLast
                        ),
                        transitionSpec = {
                            if (initialState.first != targetState.first) {
                                navigationTransition()
                            } else fadeIn() togetherWith fadeOut()
                        }
                    ) { [useFloatingBar, options] ->
                        val [groupOptionsByTypes, showFavorite, showFavoriteAsLast] = options

                        if (useFloatingBar) {
                            MainFloatingNavigation(
                                selectedIndex = selectedNavigationItem,
                                grouped = groupOptionsByTypes,
                                showFavorite = showFavorite,
                                showFavoriteAsLast = showFavoriteAsLast,
                                vertical = true,
                                onValueChange = { selectedNavigationItem = it }
                            )
                        } else if (groupOptionsByTypes) {
                            MainNavigationRail(
                                selectedIndex = selectedNavigationItem,
                                showFavorite = showFavorite,
                                showFavoriteAsLast = showFavoriteAsLast,
                                onValueChange = {
                                    selectedNavigationItem = it
                                }
                            )
                        } else {
                            MainNavigationRailForFavorites(
                                selectedIndex = selectedNavigationItem,
                                showFavoriteAsLast = showFavoriteAsLast,
                                onValueChange = {
                                    selectedNavigationItem = it
                                }
                            )
                        }
                    }
                }

                val isFavoriteTab = (!settingsState.groupOptionsByTypes || showFavoriteTabInGroupedMode) &&
                        selectedNavigationItem == favoriteIndex
                val reorderGroupedScreens by rememberUpdatedState(
                    settingsState.groupOptionsByTypes && !isFavoriteTab
                )

                ScreenPreferenceSelection(
                    currentScreenList = currentScreenList,
                    canReorderScreens = !showScreenSearch && screenSearchKeyword.isEmpty() &&
                            currentScreenList.size > 1,
                    showScreenSearch = showScreenSearch,
                    screenSearchKeyword = screenSearchKeyword,
                    isGrid = isGrid,
                    isSheetSlideable = isSheetSlideable,
                    showNavRail = showNavRail,
                    floatingBar = if (floating && !showScreenSearch && (!isGrid || sheetExpanded)) {
                        {
                            MainFloatingNavigation(
                                selectedIndex = selectedNavigationItem,
                                grouped = settingsState.groupOptionsByTypes,
                                showFavorite = showFavoriteTabInGroupedMode,
                                showFavoriteAsLast = settingsState.showFavoriteAsLast,
                                vertical = false,
                                onValueChange = { selectedNavigationItem = it }
                            )
                        }
                    } else null,
                    onChangeShowScreenSearch = {
                        showScreenSearch = it
                    },
                    onGetClipList = onGetClipList,
                    onNavigateToScreenWithPopUpTo = onNavigate,
                    onNavigationBarItemChange = { selectedNavigationItem = it },
                    onToggleFavorite = onToggleFavorite,
                    onReorderScreens = {
                        onReorderScreens(it, reorderGroupedScreens)
                    },
                    onReorderDragStateChange = {
                        if (it) blockTopBarScroll = true
                        onReorderDragStateChange(it)
                    },
                    lastUsedTools = if (screenSearchKeyword.isEmpty()) lastUsedTools else emptyList()
                )
            }
        }
    }
}

internal fun AnimatedContentTransitionScope<*>.navigationTransition(): ContentTransform {
    val spec = tween<Float>(durationMillis = 220, delayMillis = 90)
    val enter = fadeIn(spec) + scaleIn(animationSpec = spec, initialScale = 0.92f)
    return (enter togetherWith fadeOut(tween(90))).using(SizeTransform(clip = false))
}