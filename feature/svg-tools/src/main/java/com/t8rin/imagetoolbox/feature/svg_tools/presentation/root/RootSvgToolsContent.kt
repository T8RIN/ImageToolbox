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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.root

import android.net.Uri
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.components.SvgToolsGrid
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.components.svgTools
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.root.components.SvgToolsSelectionSheet
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.root.screenLogic.RootSvgToolsComponent

@Composable
fun RootSvgToolsContent(
    component: RootSvgToolsComponent
) {
    var selection by rememberSaveable { mutableStateOf(emptyList<Uri>()) }
    val picker = rememberFilePicker(
        mimeType = MimeType.Svg,
        onSuccess = { uris: List<Uri> ->
            val tool = SvgToolsScreen.options(uris).singleOrNull()
            if (tool != null) component.onNavigate(tool)
            else selection = uris
        }
    )

    AdaptiveLayoutScreen(
        title = {
            Text(
                text = stringResource(R.string.svg_tools),
                modifier = Modifier.marquee()
            )
        },
        onGoBack = component.onGoBack,
        shouldDisableBackHandler = true,
        topAppBarPersistentActions = { TopAppBarEmoji() },
        actions = {},
        imagePreview = {},
        controls = null,
        buttons = {
            BottomButtonsBlock(
                isNoData = true,
                showNullDataButtonAsContainer = true,
                isPrimaryButtonVisible = false,
                onSecondaryButtonClick = picker::pickFile,
                onPrimaryButtonClick = {},
                actions = {},
                secondaryButtonIcon = Icons.Rounded.FileOpen,
                secondaryButtonText = stringResource(R.string.pick_files)
            )
        },
        enableNoDataScroll = false,
        noDataControls = {
            SvgToolsGrid {
                svgTools(SvgToolsScreen.options, component.onNavigate)
            }
        },
        canShowScreenData = false
    )

    SvgToolsSelectionSheet(
        uris = selection,
        onDismiss = { selection = emptyList() },
        onNavigate = component.onNavigate
    )
}