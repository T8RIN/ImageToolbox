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

package com.t8rin.imagetoolbox.feature.ai_tools.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.License
import com.t8rin.imagetoolbox.core.ui.widget.other.ModelBadge
import com.t8rin.imagetoolbox.core.ui.widget.other.ModelRamBadge
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel

@Composable
internal fun NeuralModelBadges(
    model: NeuralModel,
    totalRam: Long,
    isInverted: Boolean?,
    showSize: Boolean = true
) {
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        model.type?.let { type ->
            NeuralModelTypeBadge(
                type = type,
                isInverted = isInverted
            )
        }
        model.speed?.let { speed ->
            NeuralModelSpeedBadge(
                speed = speed,
                isInverted = isInverted
            )
        }
        AnimatedVisibility(visible = showSize) {
            NeuralModelSizeBadge(
                model = model,
                isInverted = isInverted == true
            )
        }
        if (model.source?.license?.nonCommercial == true) {
            ModelBadge(
                text = stringResource(R.string.non_commercial),
                icon = Icons.Outlined.License,
                selected = isInverted == true
            )
        }
        model.recommendedRamGb?.let {
            ModelRamBadge(
                recommendedRamGb = it,
                totalRam = totalRam,
                selected = isInverted == true
            )
        }
    }
}
