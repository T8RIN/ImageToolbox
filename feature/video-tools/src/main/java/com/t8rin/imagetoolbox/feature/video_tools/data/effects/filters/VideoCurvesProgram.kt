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

import com.t8rin.curves.ImageCurvesEditorState
import com.t8rin.curves.buildFilters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilter

internal class VideoCurvesProgram(
    hdr: Boolean,
    private val at: (Long) -> VideoFilter<*>?
) : VideoFilterChainProgram(hdr) {
    private var points = emptyList<List<Float>>()
    override var filters = emptyList<GPUImageFilter>()
        private set

    override fun activeFilters(timeUs: Long): List<GPUImageFilter> {
        val filter = at(timeUs) as? VideoFilter.ToneCurves ?: return emptyList()
        if (points != filter.value.controlPoints) {
            val previous = filters
            points = filter.value.controlPoints
            filters = ImageCurvesEditorState(points).buildFilters(previous)
            previous.forEach { if (it !in filters) it.destroy() }
            configureFilters()
        }
        return filters
    }
}