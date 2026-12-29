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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.components

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagesPreviewWithSelection
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.screenLogic.PreviewVideoToolComponent

@Composable
internal fun VideoPreviewGrid(
    component: PreviewVideoToolComponent,
    onPreview: (Uri) -> Unit
) {
    val picker = rememberVideoPicker(onSuccess = component::addUris)
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val isSelecting = component.selection.isNotEmpty()

    Crossfade(component.uris) { uris ->
        ImagesPreviewWithSelection(
            imageUris = uris,
            imageFrames = component.selection,
            onFrameSelectionChange = component::updateSelection,
            isPortrait = false,
            isLoadingImages = false,
            isAutoExpandLayout = false,
            contentPadding = PaddingValues(
                bottom = 88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                top = 12.dp,
                end = 12.dp + cutout.calculateEndPadding(direction),
                start = 12.dp + cutout.calculateStartPadding(direction)
            ),
            isSelectionMode = isSelecting,
            onItemClick = { index ->
                if (!isSelecting) onPreview(uris[index])
            },
            verticalCellSize = 120.dp,
            aboveImageContent = {},
            isAboveImageScrimEnabled = isSelecting,
            endAdditionalItem = if (!isSelecting && uris.isNotEmpty()) {
                {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .aspectRatio(1f)
                            .container(
                                shape = MaterialTheme.shapes.extraSmall,
                                resultPadding = 0.dp,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(0.3f)
                            )
                            .hapticsClickable(onClick = picker::launch),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(0.4f),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer.copy(0.8f)
                        )
                    }
                }
            } else null,
            isContentAlignToCenter = false
        )
    }
}