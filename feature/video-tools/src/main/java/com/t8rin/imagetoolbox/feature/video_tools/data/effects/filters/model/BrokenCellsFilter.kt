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

import com.t8rin.imagetoolbox.core.filters.data.ShaderEffects
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.FieldEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.BrokenCells.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class BrokenCellsFilter(
    override val value: Value
) : FieldEffectFilter(
    uniforms = parameters.uniforms(value),
    body = ShaderEffects.brokenCells
), VideoFilter.BrokenCells {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.broken_cells, R.string.filter_help_broken_cells)

        override val parameters = structuredParameters {
            Value::intensity.float(R.string.texture_intensity, 0.5f, 0f..1f, roundTo = 3)
            Value::distortion.float(R.string.distortion, 0.2f, -1f..1f, roundTo = 3)
            Value::variability.float(R.string.procedural_variability, 0.5f, 0f..1f, roundTo = 3)
            Value::frequency.float(R.string.frequency, 8f, 1f..40f, roundTo = 3)
            Value::seed.seed(R.string.procedural_seed, 0, 0..1000)
            Value::offsetX.float(R.string.offset_x, 0f, -1f..1f, roundTo = 3)
            Value::offsetY.float(R.string.offset_y, 0f, -1f..1f, roundTo = 3)
            Value::scale.float(R.string.scale, 1f, 0.05f..8f, roundTo = 3)
            Value::rotation.float(R.string.rotation, 0f, -180f..180f, roundTo = 3)
        }
    }
}