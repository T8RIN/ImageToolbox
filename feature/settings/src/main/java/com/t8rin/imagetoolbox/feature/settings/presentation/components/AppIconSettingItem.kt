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

package com.t8rin.imagetoolbox.feature.settings.presentation.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.Bookmark
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.HomeAndGarden
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Search
import com.t8rin.imagetoolbox.core.resources.icons.SearchOff
import com.t8rin.imagetoolbox.core.resources.shapes.AppIconShape
import com.t8rin.imagetoolbox.core.resources.utils.animation.animateColorAsState
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSimpleSettingsInteractor
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getStringEnglish
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBadge
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBottomSheetDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsCombinedClickable
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerBorderColor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.other.GradientEdge
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRow
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.settings.presentation.components.additional.AppIconPreview
import kotlinx.coroutines.launch

@Composable
internal fun AppIconSettingItem(
    onValueChange: (AppIcon) -> Unit,
    onToggleUseThemedAppIcon: () -> Unit,
    shape: Shape = ShapeDefaults.bottom,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val settings = LocalSettingsState.current
    val value = settings.appIcon
    val themed = settings.useThemedAppIcon
    val title = stringResource(R.string.app_icon)
    val name = stringResource(value.title)
    var showPickerSheet by rememberSaveable { mutableStateOf(false) }

    PreferenceRow(
        modifier = modifier,
        shape = shape,
        title = title,
        subtitle = name,
        onClick = { showPickerSheet = true },
        startIcon = Icons.Outlined.HomeAndGarden,
        endContent = {
            AppIconPreview(
                icon = value,
                size = 64.dp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    )

    var isSearching by rememberSaveable(showPickerSheet) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(showPickerSheet) { mutableStateOf("") }

    EnhancedModalBottomSheet(
        visible = showPickerSheet,
        onDismiss = { showPickerSheet = it },
        confirmButton = {},
        title = {
            AnimatedContent(
                targetState = isSearching
            ) { searching ->
                if (searching) {
                    BackHandler { isSearching = false }
                    RoundedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        hint = { Text(stringResource(R.string.search_here)) },
                        maxLines = 1,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        shape = ShapeDefaults.circle,
                        startIcon = {
                            EnhancedIconButton(
                                onClick = { isSearching = false },
                                modifier = Modifier.padding(start = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.close),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        endIcon = {
                            AnimatedVisibility(
                                visible = searchQuery.isNotEmpty(),
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut()
                            ) {
                                EnhancedIconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TitleItem(
                            icon = Icons.Outlined.HomeAndGarden,
                            text = title,
                            subtitle = name,
                            modifier = Modifier
                                .weight(1f)
                                .padding(16.dp)
                        )
                        EnhancedIconButton(
                            onClick = {
                                searchQuery = ""
                                isSearching = true
                            },
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null
                            )
                        }
                        EnhancedButton(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            onClick = { showPickerSheet = false }
                        ) {
                            Text(stringResource(R.string.close))
                        }
                    }
                }
            }
        }
    ) {
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val favorites = settings.favoriteAppIcons
        val favoriteIcons = remember(favorites) {
            AppIcon.entries.filter { it.name in favorites }
        }
        val interactor = LocalSimpleSettingsInteractor.current
        val scope = rememberCoroutineScope()

        AnimatedVisibility(
            visible = !isSearching,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(EnhancedBottomSheetDefaults.containerBackground)
                    .padding(start = 16.dp, top = 20.dp, bottom = 8.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PreferenceRowSwitch(
                        title = stringResource(R.string.themed_app_icon),
                        containerColor = animateColorAsState(
                            if (themed) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer
                        ).value,
                        shape = ShapeDefaults.extremeLarge,
                        checked = themed,
                        startIcon = Icons.Outlined.Palette,
                        onClick = { onToggleUseThemedAppIcon() }
                    )
                }
                EnhancedButtonGroup(
                    modifier = Modifier.fillMaxWidth(),
                    itemCount = 2,
                    selectedIndex = selectedTab,
                    itemContent = { index ->
                        val count = if (index == 0) AppIcon.entries.size else favoriteIcons.size

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (index == 0) R.string.all else R.string.gallery_favorites
                                ),
                                fontSize = 13.sp
                            )
                            AnimatedVisibility(count > 0) {
                                EnhancedBadge(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(count.toString())
                                }
                            }
                        }
                    },
                    onIndexChange = { selectedTab = it },
                    isScrollable = false,
                    contentPadding = PaddingValues(0.dp),
                    inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainer
                )
            }
        }

        val icons = if (selectedTab == 0) AppIcon.entries else favoriteIcons
        val keyword = if (isSearching) searchQuery.trim() else ""

        val filteredIcons = if (isSearching) {
            val titles = remember(LocalConfiguration.current) {
                AppIcon.entries.associateWith { icon ->
                    val title = appContext.getString(icon.title)
                    val english = appContext.getStringEnglish(icon.title)
                    "$title $english"
                }
            }
            remember(icons, keyword, titles) {
                if (keyword.isEmpty()) icons
                else icons.filter { titles.getValue(it).contains(keyword, ignoreCase = true) }
            }
        } else icons

        val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = value.ordinal)
        val themeTransition = updateTransition(themed)
        val opaque = MaterialTheme.colorScheme.surface.alpha == 1f

        BoxWithConstraints {
            AnimatedContent(
                targetState = filteredIcons to keyword.isNotEmpty(),
                contentKey = { [entries, searching] -> if (entries.isEmpty()) searching else null },
                modifier = Modifier.animateContentSizeNoClip()
            ) { [entries, searching] ->
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(68.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(16.dp),
                    flingBehavior = enhancedFlingBehavior()
                ) {
                    if (entries.isEmpty()) {
                        item(
                            span = {
                                GridItemSpan(maxCurrentLineSpan)
                            },
                            key = "EMPTY"
                        ) {
                            Column(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .heightIn(
                                        min = maxHeight / 2,
                                        max = maxHeight
                                    )
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(
                                    space = 8.dp,
                                    alignment = Alignment.CenterVertically
                                )
                            ) {
                                Text(
                                    text = stringResource(
                                        if (searching) R.string.nothing_found_by_search
                                        else R.string.app_icon_favorites_hint
                                    ),
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                                Icon(
                                    imageVector = if (searching) Icons.Outlined.SearchOff else Icons.Outlined.Bookmark,
                                    contentDescription = null,
                                    modifier = Modifier.size(140.dp)
                                )
                            }
                        }
                    }
                    items(
                        items = entries,
                        key = AppIcon::name
                    ) { icon ->
                        val selected = icon == value
                        val color = selectableContainerColor(selected)

                        Box(
                            modifier = Modifier
                                .container(
                                    color = color,
                                    borderColor = selectableContainerBorderColor(selected),
                                    resultPadding = 0.dp
                                )
                                .hapticsCombinedClickable(
                                    onClick = { onValueChange(icon) },
                                    onLongClick = {
                                        scope.launch { interactor.toggleFavoriteAppIcon(icon) }
                                    }
                                )
                                .animateItem(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                themeTransition.AnimatedContent { isThemed ->
                                    AppIconPreview(
                                        icon = icon,
                                        size = 48.dp,
                                        shape = AppIconShape,
                                        themed = isThemed
                                    )
                                }
                                Text(
                                    text = stringResource(icon.title),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 1,
                                    modifier = Modifier.marquee(
                                        edgesColor = if (opaque) color else Color.Unspecified
                                    )
                                )
                            }
                            BoxAnimatedVisibility(
                                visible = icon.name in favorites,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = CircleShape
                                        )
                                        .padding(3.dp)
                                )
                            }
                        }
                    }
                }
            }

            GradientEdge(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                startColor = EnhancedBottomSheetDefaults.containerColor,
                endColor = Color.Transparent
            )
        }
    }
}