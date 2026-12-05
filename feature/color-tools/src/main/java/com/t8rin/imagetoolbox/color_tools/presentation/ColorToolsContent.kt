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

package com.t8rin.imagetoolbox.color_tools.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gigamole.composefadingedges.FadingEdgesGravity
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.colors.parser.ColorWithName
import com.t8rin.dynamic.theme.LocalDynamicThemeState
import com.t8rin.imagetoolbox.color_tools.presentation.components.ColorHarmonies
import com.t8rin.imagetoolbox.color_tools.presentation.components.ColorHistogram
import com.t8rin.imagetoolbox.color_tools.presentation.components.ColorInfo
import com.t8rin.imagetoolbox.color_tools.presentation.components.ColorMixing
import com.t8rin.imagetoolbox.color_tools.presentation.components.ColorPaletteExportSheet
import com.t8rin.imagetoolbox.color_tools.presentation.components.ColorShading
import com.t8rin.imagetoolbox.color_tools.presentation.screenLogic.ColorToolsComponent
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.PushPin
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.provider.rememberAppColorTuple
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundBehind
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.color_picker.ColorPager
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.modifier.negativePadding
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

@Composable
fun ColorToolsContent(
    component: ColorToolsComponent
) {
    var colorPagerColors by remember { mutableStateOf(emptyList<ColorWithName>()) }
    var colorPagerInitialPage by remember { mutableIntStateOf(0) }
    var showColorPager by remember { mutableStateOf(false) }
    var colorPagerSelection by remember { mutableStateOf<Pair<List<Color>, Int>?>(null) }
    val onColorClick: (List<Color>, Int) -> Unit = { colors, index ->
        colorPagerSelection = colors to index
    }

    LaunchedEffect(colorPagerSelection) {
        val (colors, index) = colorPagerSelection ?: return@LaunchedEffect
        colorPagerColors = withContext(Dispatchers.Default) {
            colors.map { color ->
                ensureActive()
                ColorWithName(
                    color = color,
                    name = ColorNameParser.parseColorName(color)
                )
            }
        }
        colorPagerInitialPage = index
        showColorPager = true
    }

    var showPaletteExport by rememberSaveable { mutableStateOf(false) }
    var paletteTitle by rememberSaveable { mutableIntStateOf(R.string.palette) }
    var paletteColors by rememberSaveable { mutableStateOf(longArrayOf()) }
    val onExport: (Int, List<Color>) -> Unit = { title, colors ->
        paletteTitle = title
        paletteColors = LongArray(colors.size) { colors[it].value.toLong() }
        showPaletteExport = true
    }

    val themeState = LocalDynamicThemeState.current
    val settingsState = LocalSettingsState.current
    val allowChangeColor = settingsState.allowChangeColorByImage

    val appColorTuple = rememberAppColorTuple()

    val selectedColor = component.selectedColor.takeOrElse { appColorTuple.primary }

    LaunchedEffect(selectedColor) {
        if (allowChangeColor) {
            themeState.updateColor(selectedColor)
        }
    }

    val isPortrait by isPortraitOrientationAsState()

    val isPinned = component.isPinned

    val colorSelector = @Composable {
        ColorRowSelector(
            value = selectedColor,
            onValueChange = component::updateSelectedColor,
            modifier = Modifier
                .fillMaxWidth()
                .container(
                    color = if (isPinned && !isPortrait) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        Color.Unspecified
                    },
                    shape = ShapeDefaults.large
                ),
            icon = Icons.Rounded.Palette,
            title = stringResource(R.string.selected_color),
            topEndIcon = {
                EnhancedIconButton(
                    onClick = {
                        component.updateIsPinned(!isPinned)
                    }
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = null
                    )
                }
            }
        )
    }

    key(isPinned) {
        AdaptiveLayoutScreen(
            title = {
                Text(
                    text = stringResource(R.string.color_tools),
                    modifier = Modifier.marquee()
                )
            },
            shouldDisableBackHandler = true,
            onGoBack = component.onGoBack,
            actions = {},
            topAppBarPersistentActions = {
                TopAppBarEmoji()
            },
            imagePreview = {
                Column(
                    modifier = if (isPortrait) {
                        Modifier
                            .negativePadding(horizontal = 20.dp)
                            .fadingEdges(
                                scrollableState = null,
                                isVertical = true,
                                length = 16.dp,
                                gravity = FadingEdgesGravity.End
                            )
                            .appBackgroundBehind()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(20.dp)
                    } else {
                        Modifier
                    }
                ) {
                    colorSelector()
                }
            },
            useRegularStickyHeader = true,
            controls = { listState ->
                LaunchedEffect(isPinned) {
                    if (isPinned) {
                        listState.scrollToItem(0)
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isPinned) {
                        if (isPortrait) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        colorSelector()
                        Spacer(modifier = Modifier.fillMaxWidth())
                    }
                    ColorInfo(
                        selectedColor = selectedColor,
                        onColorChange = component::updateSelectedColor,
                        onColorClick = onColorClick
                    )
                    ColorMixing(
                        selectedColor = selectedColor,
                        appColorTuple = appColorTuple,
                        onColorClick = onColorClick,
                        onExport = onExport
                    )
                    ColorHarmonies(
                        selectedColor = selectedColor,
                        onColorClick = onColorClick,
                        onExport = onExport
                    )
                    ColorShading(
                        selectedColor = selectedColor,
                        onColorClick = onColorClick,
                        onExport = onExport
                    )
                    ColorHistogram()
                }
            },
            buttons = {},
            placeImagePreview = isPinned,
            canShowScreenData = true
        )
    }

    ColorPaletteExportSheet(
        visible = showPaletteExport,
        title = stringResource(paletteTitle),
        colors = remember(paletteColors) { paletteColors.map { Color(it.toULong()) } },
        onDismiss = { showPaletteExport = false },
        onSave = component::savePalette
    )

    ColorPager(
        visible = showColorPager,
        colors = colorPagerColors,
        initialPage = colorPagerInitialPage,
        onDismiss = {
            showColorPager = false
            colorPagerSelection = null
        }
    )
}