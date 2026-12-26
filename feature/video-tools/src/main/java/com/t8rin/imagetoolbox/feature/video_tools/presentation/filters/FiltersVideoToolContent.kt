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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.filters.presentation.widget.CubeLutSelector
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FilterVintage
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.FileSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Filter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
fun FiltersVideoToolContent(
    component: FiltersVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            Column {
                EnhancedButtonGroup(
                    items = listOf(
                        stringResource(R.string.built_in),
                        stringResource(R.string.cube_lut)
                    ),
                    selectedIndex = if (params.useLut) 1 else 0,
                    onIndexChange = { component.updateParams(params.copy(useLut = it == 1)) },
                    isScrollable = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .container(ShapeDefaults.top)
                )
                AnimatedContent(
                    modifier = Modifier.fillMaxWidth(),
                    targetState = params.useLut
                ) { useLut ->
                    if (useLut) {
                        LutSelector(component = component)
                    } else {
                        DataSelector(
                            value = params.filter,
                            entries = Filter.entries,
                            spanCount = 1,
                            shape = ShapeDefaults.bottom,
                            onValueChange = { component.updateParams(params.copy(filter = it)) },
                            title = stringResource(R.string.filter),
                            titleIcon = Icons.Rounded.FilterVintage,
                            itemContentText = { stringResource(it.title) },
                            key = { it.name }
                        )
                    }
                }
                AnimatedVideoControls(visible = !params.useLut || params.lut != null) {
                    VideoIntSlider(
                        title = stringResource(R.string.strength),
                        icon = Icons.Rounded.Tune,
                        value = params.strength,
                        range = 0..100,
                        suffix = "%",
                        onChange = { component.updateParams(params.copy(strength = it)) }
                    )
                }
            }
        }
    )
}

private val Filter.title: Int
    get() = when (this) {
        Filter.Grayscale -> R.string.grayscale
        Filter.Sepia -> R.string.sepia
        Filter.Negative -> R.string.negative
        Filter.Warm -> R.string.warm
        Filter.Cool -> R.string.cool
        Filter.Vintage -> R.string.vintage
        Filter.Pastel -> R.string.pastel
    }

@Composable
private fun LutSelector(component: FiltersVideoToolComponent) {
    val filters = component.addFiltersSheetComponent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .container(shape = ShapeDefaults.bottom, resultPadding = 0.dp)
    ) {
        FileSelector(
            value = component.params.lut?.path,
            onValueChange = component::selectLut,
            title = stringResource(R.string.target_cube_lut_file),
            subtitle = null,
            autoShadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        )
        CubeLutSelector(
            cubeLutRemoteResources = filters.cubeLutRemoteResources,
            cubeLutDownloadProgress = filters.cubeLutDownloadProgress,
            onCubeLutDownloadRequest = { forceUpdate, downloadOnlyNewData ->
                filters.updateCubeLuts(
                    startDownloadIfNeeded = true,
                    forceUpdate = forceUpdate,
                    onFailure = AppToastHost::showFailureToast,
                    downloadOnlyNewData = downloadOnlyNewData
                )
            },
            shape = ShapeDefaults.large,
            onRequestFilterMapping = filters::filterToTransformation,
            onClick = { component.selectLut(it.value.file.uri.toUri()) }
        )
    }
}