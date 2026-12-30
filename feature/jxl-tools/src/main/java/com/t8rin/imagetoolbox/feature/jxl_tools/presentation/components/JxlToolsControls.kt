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

package com.t8rin.imagetoolbox.feature.jxl_tools.presentation.components

import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.controls.AnimationMergeControls
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.image.UrisPreview
import com.t8rin.imagetoolbox.core.utils.isJxl
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.JxlToolsScreen
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.screenLogic.JxlToolsComponent

@Composable
internal fun JxlToolsControls(
    component: JxlToolsComponent,
    onAddImages: () -> Unit
) {
    val isPortrait by isPortraitOrientationAsState()

    when (component.type) {
        is JxlToolsScreen.Type.JxlToImage -> {
            Spacer(modifier = Modifier.height(16.dp))
            ImageFormatSelector(
                value = component.imageFormat,
                onValueChange = component::setImageFormat,
                quality = component.params.quality,
            )
            Spacer(modifier = Modifier.height(8.dp))
            QualitySelector(
                imageFormat = component.imageFormat,
                quality = component.params.quality,
                onQualityChange = {
                    component.updateParams(
                        component.params.copy(
                            quality = it
                        )
                    )
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        is JxlToolsScreen.Type.JpegToJxl,
        is JxlToolsScreen.Type.JxlToJpeg,
        is JxlToolsScreen.Type.JxlToGif,
        is JxlToolsScreen.Type.JxlToApng,
        is JxlToolsScreen.Type.JxlToWebp -> {
            val uris = when (val type = component.type) {
                is JxlToolsScreen.Type.JpegToJxl -> type.jpegImageUris
                is JxlToolsScreen.Type.JxlToJpeg -> type.jxlImageUris
                is JxlToolsScreen.Type.ImageToJxl -> type.imageUris
                is JxlToolsScreen.Type.JxlToImage -> listOfNotNull(type.jxlUri)
                is JxlToolsScreen.Type.JxlToGif -> type.jxlUris
                is JxlToolsScreen.Type.JxlToApng -> type.jxlUris
                is JxlToolsScreen.Type.JxlToWebp -> type.jxlUris
                is JxlToolsScreen.Type.MergeJxl -> type.jxlUris
                null -> null
            } ?: emptyList()

            UrisPreview(
                modifier = Modifier
                    .padding(
                        vertical = if (isPortrait) 24.dp else 8.dp
                    ),
                uris = uris,
                isPortrait = true,
                onRemoveUri = component::removeUri,
                onAddUris = onAddImages
            )
            when (component.type) {
                is JxlToolsScreen.Type.JxlToGif -> QualitySelector(
                    imageFormat = ImageFormat.Gif,
                    quality = component.gifQuality,
                    onQualityChange = component::setGifQuality
                )

                is JxlToolsScreen.Type.JxlToWebp -> QualitySelector(
                    imageFormat = ImageFormat.Webp.Lossy,
                    quality = component.webpQuality,
                    onQualityChange = component::setWebpQuality
                )

                else -> Unit
            }
        }

        is JxlToolsScreen.Type.ImageToJxl -> {
            AnimatedJxlParamsSelector(
                value = component.params,
                onValueChange = component::updateParams
            )
        }

        is JxlToolsScreen.Type.MergeJxl -> {
            val type = component.type as JxlToolsScreen.Type.MergeJxl
            AnimationMergeControls(
                uris = type.jxlUris.orEmpty(),
                mimeType = MimeType.Jxl,
                clipsOrderTitle = stringResource(R.string.animation_clips_order),
                outputFormat = ImageFormat.Jxl.Lossy,
                params = component.mergeParams,
                itemFor = component::mergeItem,
                isValidUri = Uri::isJxl,
                onAddUris = component::addMergeUris,
                onReorder = component::reorderMergeUris,
                onRemoveAt = component::removeMergeUriAt,
                onUpdateItem = component::updateMergeItem,
                onUpdateParams = component::updateMergeParams,
                onNavigate = component.onNavigate
            )
        }

        else -> Unit
    }
}
