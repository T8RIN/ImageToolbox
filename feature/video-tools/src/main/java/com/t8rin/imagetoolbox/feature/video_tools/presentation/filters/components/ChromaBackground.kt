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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BackgroundColor
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.rememberFilename
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoFillSwitch

@Composable
internal fun ChromaBackground(
    params: VideoFilter.ChromaKey.Value,
    filters: VideoParams.Filters,
    onChange: (VideoFilter.ChromaKey.Value) -> Unit
) {
    val background = filters.background?.takeIf { it.uri == params.background.uri }
    val allowMedia = filters.background == null || background != null
    val onSelect = { uri: Uri -> onChange(params.copy(background = FileModel(uri.toString()))) }
    val image = rememberImagePicker(onSuccess = onSelect)
    val video = rememberVideoPicker(
        picker = Picker.Single,
        onSuccess = { it.firstOrNull()?.let(onSelect) }
    )
    Column {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (allowMedia) {
                EnhancedButtonGroup(
                    title = stringResource(R.string.screenshot_framing_background),
                    items = listOf(
                        stringResource(R.string.color),
                        stringResource(R.string.app_background_photo),
                        stringResource(R.string.video)
                    ),
                    selectedIndex = when {
                        background == null -> 0
                        background.info.isImage -> 1
                        else -> 2
                    },
                    isScrollable = false,
                    onIndexChange = {
                        when (it) {
                            0 -> onChange(params.copy(background = FileModel("")))
                            1 -> image.launch()
                            2 -> video.launch()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .container(ShapeDefaults.top)
                )
            }
            AnimatedContent(
                targetState = background,
                modifier = Modifier.fillMaxWidth()
            ) { clip ->
                if (clip == null) {
                    ColorRowSelector(
                        value = Color(params.color),
                        icon = Icons.Outlined.BackgroundColor,
                        onValueChange = { onChange(params.copy(color = it.toArgb())) },
                        allowAlpha = false,
                        modifier = Modifier.container(
                            shape = if (allowMedia) ShapeDefaults.bottom else ShapeDefaults.extraLarge
                        )
                    )
                } else if (clip.info.isImage) {
                    val uri = clip.uri.toUri()
                    ImageSelector(
                        value = uri,
                        subtitle = rememberFilename(uri),
                        onValueChange = onSelect,
                        modifier = Modifier.fillMaxWidth(),
                        shape = ShapeDefaults.bottom
                    )
                } else {
                    PreferenceItem(
                        title = stringResource(R.string.pick_video),
                        subtitle = rememberFilename(clip.uri.toUri()),
                        startIcon = Icons.Outlined.VideoLibrary,
                        endIcon = Icons.Rounded.MiniEdit,
                        onClick = video::launch,
                        modifier = Modifier.fillMaxWidth(),
                        shape = ShapeDefaults.bottom
                    )
                }
            }
        }
        AnimatedVideoControls(visible = background != null) {
            VideoFillSwitch(
                checked = params.crop,
                onChange = { onChange(params.copy(crop = it)) }
            )
        }
    }
}