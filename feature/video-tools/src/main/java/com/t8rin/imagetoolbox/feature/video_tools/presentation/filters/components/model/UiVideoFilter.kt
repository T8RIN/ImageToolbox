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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.t8rin.curves.ImageCurvesEditorState
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterValues
import com.t8rin.imagetoolbox.core.filters.presentation.model.FilterParameterEditor
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.FilterParamItem
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.ToneCurvesParamsItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSlider
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.HeatmapParamsItem
import kotlin.math.roundToInt

internal val UiFilter<*>.layer: VideoFilter
    get() = value as VideoFilter

internal fun VideoFilter.cubeLutFilter() = createUiFilter(
    type = Filter.CubeLut::class,
    value = FilterValues.cubeLut(
        intensity = amount / 100f,
        file = FileModel(lut?.path.orEmpty())
    )
)

private val videoFilterSchemas = Type.entries.associateWith { type ->
    VideoFilterSchema(
        type = type,
        editor = type.ui.editor(VideoFilter(type))
    )
}

internal fun Type.newFilter(): VideoFilter {
    val layer = VideoFilter(this)
    val editor = ui.editor(layer) ?: return layer
    return ui.update(layer, editor.value)
}

internal val Type.info get() = videoFilterSchemas.getValue(this).info

internal class UiVideoFilter(
    value: VideoFilter
) : UiFilter<VideoFilter>(
    schema = videoFilterSchemas.getValue(value.type),
    serializationKey = "video_${value.type.name}",
    value = value
), FilterParameterEditor {

    init {
        isVisible = value.enabled
    }

    override fun recreate(value: Any?) =
        UiVideoFilter(value as? VideoFilter ?: this.value.type.newFilter())

    private val controls = requireNotNull(schema.parameters).controls
    private val editor = value.type.ui.editor(value)
    private val amount = value.amount / value.type.amountScale

    override val singleNumber =
        editor?.singleNumber ?: amount.takeIf { editor == null && controls.size == 1 }

    override fun withSingleNumber(value: Float) = editor?.let {
        this.value.type.ui.update(this.value, it.withSingleNumber(value))
    } ?: this.value.copy(amount = (value * this.value.type.amountScale).roundToInt())

    @Composable
    override fun ParamsItem(
        onFilterChange: (Any) -> Unit,
        previewOnly: Boolean
    ) {
        if (editor is FilterParameterEditor) {
            editor.ParamsItem(
                onFilterChange = { onFilterChange(value.type.ui.update(value, it)) },
                previewOnly = previewOnly
            )
            return
        }
        when (value.type) {
            Type.ChromaKey -> Unit
            Type.CubeLut -> {
                val editor = value.cubeLutFilter() as FilterParameterEditor
                editor.ParamsItem(
                    onFilterChange = {
                        val params = it as Filter.CubeLut.Value
                        val path = params.file.uri
                        val lut = if (path == value.lut?.path.orEmpty()) value.lut
                        else VideoParams.Filters.Lut(path)
                        onFilterChange(
                            value.copy(
                                amount = (params.intensity * 100).roundToInt(),
                                lut = lut
                            )
                        )
                    },
                    previewOnly = previewOnly
                )
            }

            Type.ToneCurves -> ToneCurvesParamsItem(
                value = FilterValues.toneCurves(
                    controlPoints = value.controlPoints.ifEmpty { ImageCurvesEditorState.Default.controlPoints }
                ),
                onFilterChange = { onFilterChange(value.copy(controlPoints = it.controlPoints)) },
                previewOnly = previewOnly
            )

            Type.MotionHeatmap -> HeatmapParamsItem(
                params = requireNotNull(value.heatmap),
                onValueChange = { onFilterChange(value.copy(heatmap = it)) },
                previewOnly = previewOnly
            )

            else -> NumberParamsItem(
                onFilterChange = onFilterChange,
                previewOnly = previewOnly
            )
        }
    }

    @Composable
    private fun NumberParamsItem(
        onFilterChange: (Any) -> Unit,
        previewOnly: Boolean
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            if (controls.size == 1) {
                EnhancedSlider(
                    value = amount,
                    valueRange = controls.single().valueRange,
                    enabled = !previewOnly,
                    isAnimated = false,
                    onValueChange = { onFilterChange(withSingleNumber(it)) }
                )
            } else {
                val amountIndex = if (value.type.hasStrength) 1 else 0
                controls.forEachIndexed { index, info ->
                    val isAmount = index == amountIndex
                    FilterParamItem(
                        value = if (isAmount) amount else value.detail.toFloat(),
                        info = info,
                        previewOnly = previewOnly,
                        onValueChange = {
                            val updated = if (isAmount) withSingleNumber(it)
                            else value.copy(detail = it.roundToInt())
                            onFilterChange(updated)
                        }
                    )
                }
            }
        }
    }

    companion object {
        val filters by lazy {
            Type.entries.associateWith { UiVideoFilter(it.newFilter()) }
        }

        val groups by lazy {
            val grouped = filters.values
                .map { it to getString(it.title) }
                .sortedBy { it.second }
                .groupBy(
                    keySelector = { it.first.value.type.ui.group },
                    valueTransform = { it.first }
                )

            (UiFilter.groups + Cinema + Temporal)
                .filter(grouped::containsKey)
                .associateWith(grouped::getValue)
        }
    }
}