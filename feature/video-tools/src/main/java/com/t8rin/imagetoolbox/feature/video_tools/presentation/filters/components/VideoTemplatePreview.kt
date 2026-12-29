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

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.size.Scale
import coil3.toBitmap
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.presentation.widget.rememberFilterPreviewRequest
import com.t8rin.imagetoolbox.core.ui.widget.image.SimplePicture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.CornerSides
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.only
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoTemplatePreview(
    component: FiltersVideoToolComponent,
    image: ImageModel,
    portrait: Boolean,
    isTemplateEditor: Boolean
) {
    val filters = if (isTemplateEditor) component.templateFilters else component.params.filters
    var bitmap by remember(image) { mutableStateOf<Bitmap?>(null) }
    val request = rememberFilterPreviewRequest(
        key = filters,
        size = 1000,
        scale = Scale.FIT,
        transformations = {
            filters.filter { it.isVisible }
                .map { component.filterToTransformation(it.toUiFilter()) }
        }
    )
    var loading by remember(request) { mutableStateOf(true) }
    LaunchedEffect(request) {
        bitmap = appContext.imageLoader.execute(request).image?.toBitmap()
        loading = false
    }

    if (!isTemplateEditor) {
        AnimatedContent(
            targetState = bitmap == null,
            transitionSpec = { fadeIn() togetherWith fadeOut() }
        ) { isEmpty ->
            if (isEmpty) {
                Box(
                    modifier = Modifier
                        .aspectRatio(1 / 2f)
                        .clip(ShapeDefaults.mini)
                        .shimmer(loading)
                )
            } else {
                SimplePicture(
                    bitmap = bitmap,
                    loading = loading
                )
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(
                if (portrait) ShapeDefaults.extraLarge.only(CornerSides.Bottom)
                else RectangleShape
            )
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(0.8f))
            .shimmer(bitmap == null && loading),
        contentAlignment = Alignment.Center
    ) {
        SimplePicture(
            enableContainer = false,
            boxModifier = Modifier.padding(24.dp),
            bitmap = bitmap,
            loading = loading
        )
    }
}