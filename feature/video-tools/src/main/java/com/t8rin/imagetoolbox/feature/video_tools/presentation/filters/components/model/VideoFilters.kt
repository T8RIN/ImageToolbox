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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model

import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Lut
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy

internal fun VideoFilter<*>.toUiFilter(): UiVideoFilter<*> =
    this as? UiVideoFilter<*> ?: GeneratedVideoFilterCatalog.toUiFilter(this)

internal fun VideoFilter<*>.withValue(value: Filter.ParameterValue = this.value) =
    toUiFilter().copy(value) as UiVideoFilter<*>

internal fun VideoFilter<*>.withLut(lut: Lut) = withValue(
    when (val params = value) {
        is VideoFilter.CubeLut.Value -> params.copy(file = FileModel(lut.path), lut = lut)
        is VideoFilter.LUT512x512.Value -> params.copy(image = ImageModel(lut.path), lut = lut)
        else -> error(this::class)
    }
)