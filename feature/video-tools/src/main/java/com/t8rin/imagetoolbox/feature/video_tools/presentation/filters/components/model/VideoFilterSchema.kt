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

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterParam
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterParameterSchema
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.registration
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type

internal class VideoFilterSchema(
    type: Type,
    editor: UiFilter<*>?
) : Filter.Schema<VideoFilter>, FilterParameterSchema<VideoFilter> {
    private val effect = type.registration.effect
    override val info = editor?.info ?: requireNotNull(effect.info)
    override val parameters: FilterParameterSchema<VideoFilter> get() = this
    override val isSerializable = true

    override val controls = editor?.schema?.parameters?.controls ?: buildList {
        when (type) {
            Type.ToneCurves, Type.ChromaKey, Type.MotionHeatmap, Type.CubeLut -> return@buildList
            else -> Unit
        }
        val amount = FilterParam(
            title = effect.amountTitle ?: R.string.strength,
            valueRange = type.limits.first / type.amountScale..type.limits.last / type.amountScale,
            roundTo = if (type.amountScale == 1f) 0 else 2
        )
        if (!type.hasStrength) add(amount)
        if (type.detail != null) {
            add(
                FilterParam(
                    title = effect.detailTitle ?: R.string.radius,
                    valueRange = type.detailLimits.first.toFloat()..type.detailLimits.last.toFloat(),
                    roundTo = 0,
                    options = if (type == Type.Deinterlace) {
                        listOf(R.string.video_filter_top_field, R.string.video_filter_bottom_field)
                    } else emptyList()
                )
            )
        }
        if (type.hasStrength) add(amount)
    }
}

internal val Type.amountScale: Float
    get() = if (hasStrength || isMatrix) 100f else 1f

internal val Type.hasStrength: Boolean
    get() = when (this) {
        Type.Denoise, Type.Deinterlace, Type.TemporalDenoise, Type.Scanlines -> true
        else -> false
    }