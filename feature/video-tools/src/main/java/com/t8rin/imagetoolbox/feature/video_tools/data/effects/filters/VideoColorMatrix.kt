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

import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.VideoMatrix
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter

internal fun VideoFilter.matrix(): FloatArray {
    val target = (type.registration.effect as VideoMatrix).matrix(this)
    if (amount == 100) return target
    return FloatArray(16) { i ->
        val identity = if (i % 5 == 0) 1f else 0f
        identity + (target[i] - identity) * amount / 100f
    }
}