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

import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter.Group
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MotionPlay
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.registration
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type

internal data object Cinema : Group.Custom(
    icon = Icons.TwoTone.Movie,
    title = R.string.video_filter_cinema
)

internal data object Temporal : Group.Custom(
    icon = Icons.Outlined.MotionPlay,
    title = R.string.video_filter_temporal
)

internal val Type.ui: VideoFilterUi
    get() = videoFilterEditors.getValue(this)

internal val Type.isAnimatedFilter: Boolean
    get() = registration.effect.animated || ui.group == Temporal

internal val Type.usesVideoFrame: Boolean
    get() = needsHistory || isAnimatedFilter