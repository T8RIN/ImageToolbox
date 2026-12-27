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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.model

import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams

internal data class VideoFrameStyles(
    val styles: Map<String, VideoFrameStyle> = emptyMap()
)

internal data class VideoFrameStyle(
    val colors: List<Int>,
    val gradient: Boolean,
    val width: Float,
    val height: Float,
    val custom: Boolean,
    val saved: Boolean,
    val padding: Int,
    val cornerRadius: Int,
    val showShadow: Boolean,
    val shadowBlur: Int,
    val shadowOpacity: Int
) {
    fun toParams() = VideoParams.Framing(
        colors = colors,
        gradient = gradient,
        aspectRatio = when {
            width == DomainAspectRatio.Free.widthProportion -> DomainAspectRatio.Free
            custom -> DomainAspectRatio.Custom(width, height, saved)
            else -> DomainAspectRatio.Numeric(
                widthProportion = width,
                heightProportion = height
            )
        },
        padding = padding,
        cornerRadius = cornerRadius,
        showShadow = showShadow,
        shadowBlur = shadowBlur,
        shadowOpacity = shadowOpacity
    )
}

internal fun VideoParams.Framing.toStyle() = VideoFrameStyle(
    colors = colors,
    gradient = gradient,
    width = aspectRatio.widthProportion,
    height = aspectRatio.heightProportion,
    custom = aspectRatio is DomainAspectRatio.Custom,
    saved = (aspectRatio as? DomainAspectRatio.Custom)?.isSaved == true,
    padding = padding,
    cornerRadius = cornerRadius,
    showShadow = showShadow,
    shadowBlur = shadowBlur,
    shadowOpacity = shadowOpacity
)