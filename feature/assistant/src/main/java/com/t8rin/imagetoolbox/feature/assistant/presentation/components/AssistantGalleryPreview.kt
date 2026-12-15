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

package com.t8rin.imagetoolbox.feature.assistant.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.shareUris
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagePager
import com.t8rin.imagetoolbox.feature.assistant.presentation.screenLogic.AssistantComponent

@Composable
internal fun AssistantGalleryPreview(
    component: AssistantComponent
) {
    if (component.galleryPreviewUris.isEmpty()) return

    val context = LocalContext.current
    val uris = remember(component.galleryPreviewUris) {
        component.galleryPreviewUris.map { it.toUri() }
    }
    ImagePager(
        visible = component.galleryPreviewUri != null,
        selectedUri = component.galleryPreviewUri?.toUri(),
        uris = uris,
        onUriSelected = { component.updateGalleryPreviewUri(it?.toString()) },
        onDismiss = { component.updateGalleryPreviewUri(null) },
        onShare = { context.shareUris(listOf(it)) },
        onNavigate = component::openGalleryTool
    )
}