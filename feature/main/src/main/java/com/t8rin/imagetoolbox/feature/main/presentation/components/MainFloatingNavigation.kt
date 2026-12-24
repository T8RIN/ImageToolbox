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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.VerticalFloatingToolbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.Bookmark
import com.t8rin.imagetoolbox.core.resources.icons.ServiceToolbox
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundBehind
import com.t8rin.imagetoolbox.core.ui.theme.toAmoled
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButtonType
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.longPress
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shapeByInteraction
import kotlin.math.PI
import kotlin.math.roundToInt

@Composable
internal fun FloatingNavigationRow(
    modifier: Modifier,
    navigation: @Composable () -> Unit,
    actions: @Composable () -> Unit
) {
    val insets = WindowInsets.displayCutout.union(WindowInsets.navigationBars)
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    .union(WindowInsets(bottom = FloatingToolbarDefaults.ScreenOffset))
            )
            .padding(horizontal = FloatingToolbarDefaults.ScreenOffset)
            .padding(bottom = 6.dp),
        content = {
            Box { navigation() }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions()
            }
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val bar = measurables[0].measure(loose)
        val buttons = measurables[1].measure(loose)
        val width = constraints.maxWidth
        val gap = if (buttons.width == 0) 0 else 12.dp.roundToPx()
        val freeSpace = width - bar.width - gap - buttons.width
        val extraPadding = 4.dp.roundToPx()
        if (freeSpace >= 0) {
            val inset = minOf(extraPadding, freeSpace / 2)
            val fabHeight = EnhancedFloatingActionButtonType.Primary.height.roundToPx()
            val bottomInset = (bar.height - minOf(buttons.height, fabHeight)) / 2
            val height = maxOf(bar.height, buttons.height + bottomInset)
            layout(width, height) {
                bar.placeRelative(inset, height - bar.height)
                buttons.placeRelative(
                    width - buttons.width - inset,
                    height - buttons.height - bottomInset
                )
            }
        } else {
            val barTop = buttons.height + 8.dp.roundToPx()
            val inset = minOf(extraPadding, width - maxOf(bar.width, buttons.width))
            layout(width, barTop + bar.height) {
                bar.placeRelative(width - bar.width - inset, barTop)
                buttons.placeRelative(width - buttons.width - inset, 0)
            }
        }
    }
}

@Composable
internal fun MainFloatingNavigation(
    selectedIndex: Int,
    grouped: Boolean,
    showFavorite: Boolean,
    showFavoriteAsLast: Boolean,
    vertical: Boolean,
    onValueChange: (Int) -> Unit
) {
    val count = if (grouped) Screen.typedEntries.size + (if (showFavorite) 1 else 0) else 2
    val favoriteIndex = when {
        grouped && !showFavorite -> -1
        showFavoriteAsLast -> count - 1
        else -> 0
    }
    val selected = selectedIndex.coerceIn(0, count - 1)
    val settings = LocalSettingsState.current
    val haptics = LocalHapticFeedback.current
    val onSelect = { index: Int ->
        onValueChange(index)
        haptics.longPress()
    }
    val colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
        toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.toAmoled()
    )
    val elevation = if (settings.drawAppBarShadows) 4.dp else 0.dp
    val background = Modifier.appBackgroundBehind(shape = FloatingToolbarDefaults.ContainerShape)
    val itemColors = NavigationBarItemDefaults.colors()
    val item = @Composable { index: Int, modifier: Modifier ->
        val active = index == selected
        val icon = when {
            index == favoriteIndex -> if (active) Icons.Rounded.Bookmark else Icons.Outlined.Bookmark
            grouped -> Screen.typedEntries[if (favoriteIndex == 0) index - 1 else index].icon(active)
            active -> Icons.Rounded.ServiceToolbox
            else -> Icons.Outlined.ServiceToolbox
        }
        val tint by animateColorAsState(
            targetValue = if (active) itemColors.selectedIconColor else itemColors.unselectedIconColor,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
        )
        Box(
            modifier = modifier.selectable(
                selected = active,
                role = Role.Tab,
                interactionSource = null,
                indication = null,
                onClick = { onSelect(index) }
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(24.dp), tint)
        }
    }

    val content = @Composable {
        NavigationIndicator(
            count = count,
            selected = selected,
            vertical = vertical,
            onSelect = onSelect
        ) {
            if (vertical) {
                Column(modifier = Modifier.heightIn(max = 48.dp * count)) {
                    repeat(count) { index ->
                        item(index, Modifier
                            .width(48.dp)
                            .weight(1f))
                    }
                }
            } else {
                Row(modifier = Modifier.widthIn(max = 48.dp * count)) {
                    repeat(count) { index ->
                        item(index, Modifier
                            .height(48.dp)
                            .weight(1f))
                    }
                }
            }
        }
    }
    if (vertical) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(
                    WindowInsets.displayCutout.union(WindowInsets.navigationBars)
                        .only(WindowInsetsSides.Start + WindowInsetsSides.Bottom)
                )
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            VerticalFloatingToolbar(
                expanded = true,
                modifier = background,
                colors = colors,
                expandedShadowElevation = elevation
            ) {
                content()
            }
        }
    } else {
        HorizontalFloatingToolbar(
            expanded = true,
            modifier = background,
            colors = colors,
            expandedShadowElevation = elevation
        ) {
            content()
        }
    }
}

@Composable
private fun NavigationIndicator(
    count: Int,
    selected: Int,
    vertical: Boolean,
    onSelect: (Int) -> Unit,
    content: @Composable () -> Unit
) {
    val settings = LocalSettingsState.current
    val reversed = !vertical && LocalLayoutDirection.current == LayoutDirection.Rtl
    val onRelease by rememberUpdatedState(onSelect)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = shapeByInteraction(
        shape = FloatingToolbarDefaults.ContainerShape,
        pressedShape = ShapeDefaults.pressed,
        interactionSource = interactionSource
    )
    var pressedIndex by remember(count, vertical) { mutableStateOf<Int?>(null) }
    var dragPosition by remember(count, vertical) { mutableStateOf<Float?>(null) }
    val position = animateFloatAsState(
        targetValue = dragPosition ?: (pressedIndex ?: selected).toFloat(),
        animationSpec = if (dragPosition != null) {
            navigationSpring(0.9f, 0.13f)
        } else navigationSpring(0.62f, 0.36f)
    )
    val scale = animateFloatAsState(
        targetValue = if (pressedIndex != null) 0.94f else 1f,
        animationSpec = if (pressedIndex != null) {
            navigationSpring(0.85f, 0.16f)
        } else navigationSpring(0.45f, 0.32f)
    )

    Box(
        modifier = Modifier
            .selectableGroup()
            .pointerInput(count, vertical, reversed) {
                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                    val length = if (vertical) size.height else size.width
                    if (length == 0) return@awaitEachGesture
                    down.consume()
                    fun positionOf(point: Offset): Float {
                        val offset = when {
                            vertical -> point.y
                            reversed -> size.width - point.x
                            else -> point.x
                        }
                        return (offset * count / length - 0.5f).coerceIn(0f, count - 1f)
                    }

                    val press = PressInteraction.Press(down.position)
                    interactionSource.tryEmit(press)
                    val index = positionOf(down.position).roundToInt()
                    pressedIndex = index
                    var released = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (change.changedToUp()) {
                                released = true
                                onRelease(if (dragPosition == null) index else positionOf(change.position).roundToInt())
                                change.consume()
                                break
                            }
                            if (!change.pressed) break
                            if (dragPosition != null ||
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                            ) {
                                dragPosition = positionOf(change.position)
                            }
                            change.consume()
                        }
                    } finally {
                        interactionSource.tryEmit(
                            if (released) PressInteraction.Release(press)
                            else PressInteraction.Cancel(press)
                        )
                        pressedIndex = null
                        dragPosition = null
                    }
                }
            }
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .layout { measurable, constraints ->
                    val width = constraints.maxWidth
                    val height = constraints.maxHeight
                    val step = (if (vertical) height else width).toFloat() / count
                    val diameter = (minOf(width.toFloat(), height.toFloat(), step) - 8.dp.toPx())
                        .roundToInt().coerceAtLeast(0)
                    val indicator = measurable.measure(Constraints.fixed(diameter, diameter))
                    layout(width, height) {
                        val edge = (step - diameter) / 2f
                        val center = step / 2f + (position.value * step)
                            .coerceIn(-edge, (count - 1) * step + edge)
                        indicator.placeRelativeWithLayer(
                            x = if (vertical) (width - diameter) / 2 else (center - diameter / 2f).roundToInt(),
                            y = if (vertical) (center - diameter / 2f).roundToInt() else (height - diameter) / 2
                        ) {
                            scaleX = scale.value
                            scaleY = scale.value
                        }
                    }
                }
                .container(
                    shape = shape,
                    color = NavigationBarItemDefaults.colors().selectedIndicatorColor,
                    resultPadding = 0.dp,
                    autoShadowElevation = if (settings.drawButtonShadows) 0.5.dp else 0.dp,
                    isStandaloneContainer = false,
                    useAppBackground = false
                )
        )
        content()
    }
}

private fun navigationSpring(damping: Float, response: Float): SpringSpec<Float> {
    val frequency = 2 * PI / response
    return spring(
        dampingRatio = damping,
        stiffness = (frequency * frequency).toFloat()
    )
}