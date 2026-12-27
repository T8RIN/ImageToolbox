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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.VideoLookup
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders.fragmentShader
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageLookupFilter

internal val Type.vertexShader: String
    get() = (registration.effect as? VideoGpuEffect)?.vertex
        ?: GPUImageFilter.NO_FILTER_VERTEX_SHADER

internal fun Type.fragmentShader(firstPass: VideoGpuImageFilter?): String =
    when (val effect = registration.effect) {
        is VideoLookup -> GPUImageLookupFilter.LOOKUP_FRAGMENT_SHADER
        is VideoGpuEffect -> effect.fragment(this, firstPass)
        else -> registration.fragmentShader()
    }