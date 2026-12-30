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

package com.t8rin.imagetoolbox.feature.gif_tools.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.modifier.withModifier
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.feature.gif_tools.presentation.GifToolsScreen

@Composable
internal fun GifToolsNoDataControls(
    onClickType: (GifToolsScreen.Type) -> Unit
) {
    val isPortrait by isPortraitOrientationAsState()

    val types = remember {
        GifToolsScreen.Type.entries
    }
    val preference1 = @Composable {
        PreferenceItem(
            title = stringResource(types[0].title),
            subtitle = stringResource(types[0].subtitle),
            startIcon = types[0].icon,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onClickType(types[0])
            }
        )
    }
    val preference2 = @Composable {
        PreferenceItem(
            title = stringResource(types[1].title),
            subtitle = stringResource(types[1].subtitle),
            startIcon = types[1].icon,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onClickType(types[1])
            }
        )
    }
    val preference3 = @Composable {
        PreferenceItem(
            title = stringResource(types[2].title),
            subtitle = stringResource(types[2].subtitle),
            startIcon = types[2].icon,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onClickType(types[2])
            }
        )
    }
    val preference4 = @Composable {
        PreferenceItem(
            title = stringResource(types[3].title),
            subtitle = stringResource(types[3].subtitle),
            startIcon = types[3].icon,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onClickType(types[3])
            }
        )
    }
    val preference5 = @Composable {
        PreferenceItem(
            title = stringResource(types[4].title),
            subtitle = stringResource(types[4].subtitle),
            startIcon = types[4].icon,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onClickType(types[4])
            }
        )
    }
    val preference6 = @Composable {
        PreferenceItem(
            title = stringResource(types[5].title),
            subtitle = stringResource(types[5].subtitle),
            startIcon = types[5].icon,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onClickType(types[5])
            }
        )
    }
    if (isPortrait) {
        Column {
            preference1()
            Spacer(modifier = Modifier.height(8.dp))
            preference2()
            Spacer(modifier = Modifier.height(8.dp))
            preference3()
            Spacer(modifier = Modifier.height(8.dp))
            preference4()
            Spacer(modifier = Modifier.height(8.dp))
            preference5()
            Spacer(modifier = Modifier.height(8.dp))
            preference6()
        }
    } else {
        val cutout = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal).asPaddingValues()

        Column(
            Modifier.padding(cutout)
        ) {
            Row {
                preference1.withModifier(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                preference2.withModifier(modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                preference3.withModifier(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                preference4.withModifier(modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                preference5.withModifier(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                preference6.withModifier(modifier = Modifier.weight(1f))
            }
        }
    }
}