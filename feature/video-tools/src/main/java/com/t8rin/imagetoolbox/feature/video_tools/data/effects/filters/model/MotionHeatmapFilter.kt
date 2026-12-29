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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model

import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.MotionHeatmap.Value

@FilterDefinition(group = FilterGroups.TEMPORAL)
internal class MotionHeatmapFilter(
    override val value: Value
) : VideoFilter.MotionHeatmap {

    companion object : Filter.Schema.Custom<Value> {
        override val info = FilterInfo(
            title = R.string.video_heatmap,
            help = R.string.video_heatmap_sub
        )

        override val parameters = structuredParameters {
            Value::sensitivity.int(R.string.video_motion_sensitivity, 55, 0..100)
            Value::trailMs.int(R.string.video_motion_trail, 400, 0..3000)
            Value::opacity.int(R.string.video_motion_opacity, 85, 0..100)
            Value::palette.palette { GradientPalette.Heatmap }
        }
    }
}