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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.RadioButtonChecked
import com.t8rin.imagetoolbox.core.resources.icons.RadioButtonUnchecked
import com.t8rin.imagetoolbox.core.resources.icons.SwipeVertical
import com.t8rin.imagetoolbox.core.settings.domain.model.OverscrollType
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerBorderColor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem

@Composable
internal fun OverscrollTypeSettingItem(
    onValueChange: (OverscrollType) -> Unit,
    shape: Shape = ShapeDefaults.center,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val settingsState = LocalSettingsState.current
    var showSheet by rememberSaveable { mutableStateOf(false) }

    PreferenceItem(
        modifier = modifier,
        title = stringResource(R.string.overscroll_type),
        startIcon = Icons.Outlined.SwipeVertical,
        subtitle = stringResource(settingsState.overscrollType.title),
        onClick = { showSheet = true },
        shape = shape,
        endIcon = Icons.Rounded.MiniEdit
    )

    EnhancedModalBottomSheet(
        visible = showSheet,
        onDismiss = { showSheet = it },
        title = {
            TitleItem(
                text = stringResource(R.string.overscroll_type),
                icon = Icons.Outlined.SwipeVertical
            )
        },
        confirmButton = {
            EnhancedButton(
                onClick = { showSheet = false },
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .enhancedVerticalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            val entries = OverscrollType.entries
            entries.forEachIndexed { index, type ->
                val selected = type == settingsState.overscrollType
                val itemShape = ShapeDefaults.byIndex(index, entries.size)
                PreferenceItem(
                    onClick = { onValueChange(type) },
                    title = stringResource(type.title),
                    subtitle = stringResource(type.subtitle),
                    containerColor = selectableContainerColor(selected),
                    borderColor = selectableContainerBorderColor(selected),
                    shape = itemShape,
                    modifier = Modifier.fillMaxWidth(),
                    endIcon = if (selected) {
                        Icons.Rounded.RadioButtonChecked
                    } else Icons.Rounded.RadioButtonUnchecked
                )
            }
        }
    }
}

private val OverscrollType.title: Int
    get() = when (this) {
        OverscrollType.DEFAULT -> R.string.def
        OverscrollType.ANDROID_NATIVE -> R.string.android_native
        OverscrollType.STRETCH -> R.string.stretch
        OverscrollType.SOFT_STRETCH -> R.string.overscroll_soft_stretch
        OverscrollType.BOUNCE -> R.string.overscroll_bounce
        OverscrollType.SOFT_BOUNCE -> R.string.overscroll_soft_bounce
        OverscrollType.SPRING -> R.string.overscroll_spring
        OverscrollType.IOS_STYLE -> R.string.ios_style
        OverscrollType.COMPRESS -> R.string.overscroll_compress
        OverscrollType.ZOOM_OUT -> R.string.overscroll_zoom_out
        OverscrollType.GLOW -> R.string.glow
        OverscrollType.EDGE_HIGHLIGHT -> R.string.overscroll_edge_highlight
        OverscrollType.DISABLED -> R.string.disabled
    }

private val OverscrollType.subtitle: Int
    get() = when (this) {
        OverscrollType.DEFAULT -> R.string.overscroll_default_sub
        OverscrollType.ANDROID_NATIVE -> R.string.overscroll_android_sub
        OverscrollType.STRETCH -> R.string.overscroll_stretch_sub
        OverscrollType.SOFT_STRETCH -> R.string.overscroll_soft_stretch_sub
        OverscrollType.BOUNCE -> R.string.overscroll_bounce_sub
        OverscrollType.SOFT_BOUNCE -> R.string.overscroll_soft_bounce_sub
        OverscrollType.SPRING -> R.string.overscroll_spring_sub
        OverscrollType.IOS_STYLE -> R.string.overscroll_ios_sub
        OverscrollType.COMPRESS -> R.string.overscroll_compress_sub
        OverscrollType.ZOOM_OUT -> R.string.overscroll_zoom_out_sub
        OverscrollType.GLOW -> R.string.overscroll_glow_sub
        OverscrollType.EDGE_HIGHLIGHT -> R.string.overscroll_edge_highlight_sub
        OverscrollType.DISABLED -> R.string.overscroll_disabled_sub
    }
