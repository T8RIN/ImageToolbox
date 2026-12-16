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

package com.t8rin.imagetoolbox.feature.filters.data.model

import android.graphics.Bitmap
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter.Desqueeze.Value
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.transformation.FilterTransformation
import kotlin.math.roundToInt

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class DesqueezeFilter(
    override val value: Value
) : FilterTransformation, Filter.Desqueeze {

    override suspend fun transform(
        input: Bitmap,
        size: IntegerSize
    ): Bitmap = if (value.vertical) {
        input.scale(
            width = input.width,
            height = (input.height * value.factor).roundToInt().coerceAtLeast(1)
        )
    } else {
        input.scale(
            width = (input.width * value.factor).roundToInt().coerceAtLeast(1),
            height = input.height
        )
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.desqueeze, R.string.filter_help_desqueeze)

        override val parameters = structuredParameters {
            Value::factor.float(R.string.scale, 1.6f, 0.1f..4f, 2)
            Value::vertical.boolean(R.string.scale_vertically, false)
        }
    }
}