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

import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition

@VideoFilterDefinition(group = FilterGroups.COLOR)
internal val ToneCurvesFilter = VideoEffect(
    info = FilterInfo(
        title = R.string.tone_curves,
        help = R.string.filter_help_tone_curves
    )
)

@VideoFilterDefinition(group = FilterGroups.LUT)
internal val CubeLutFilter = VideoEffect(
    info = FilterInfo(
        title = R.string.cube_lut,
        help = R.string.video_filter_help_cube_lut
    )
)

@VideoFilterDefinition(group = FilterGroups.TEMPORAL)
internal val MotionHeatmapFilter = VideoEffect(
    info = FilterInfo(
        title = R.string.video_heatmap,
        help = R.string.video_heatmap_sub
    )
)