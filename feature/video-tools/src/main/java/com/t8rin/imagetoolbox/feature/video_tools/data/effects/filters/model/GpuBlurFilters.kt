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

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.bindBlur
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders.blurShader
import jp.co.cyberagent.android.gpuimage.filter.GPUImageZoomBlurFilter

@VideoFilterDefinition(group = FilterGroups.BLUR, filter = Filter.GaussianBlur::class)
internal val GaussianBlurFilter = blurEffect(twoPass = true)

@VideoFilterDefinition(group = FilterGroups.BLUR, filter = Filter.BoxBlur::class, scale = 1)
internal val BoxBlurFilter = blurEffect(twoPass = true)

@VideoFilterDefinition(group = FilterGroups.BLUR, filter = Filter.MotionBlur::class)
internal val MotionBlurFilter = blurEffect(twoPass = false)

@VideoFilterDefinition(group = FilterGroups.BLUR, filter = Filter.ZoomBlur::class)
internal val ZoomBlurFilter = VideoGpuEffect(
    fragment = { GPUImageZoomBlurFilter.ZOOM_BLUR_FRAGMENT_SHADER },
    configure = { bindBlur(it, vertical = false) }
)

@VideoFilterDefinition(group = FilterGroups.BLUR, filter = Filter.BilaterialBlur::class)
internal val BilateralBlurFilter = blurEffect(twoPass = true)

@VideoFilterDefinition(group = FilterGroups.BLUR, filter = Filter.RadialTiltShift::class)
internal val TiltShiftFilter = blurEffect(twoPass = true)

@VideoFilterDefinition(group = FilterGroups.LIGHT, filter = Filter.Glow::class, scale = 100)
internal val GlowFilter = blurEffect(twoPass = true)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.Unsharp::class,
    scale = 100
)
internal val UnsharpFilter = blurEffect(twoPass = true)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.HighPass::class,
    scale = 100
)
internal val HighPassFilter = blurEffect(twoPass = true)

private fun blurEffect(twoPass: Boolean) = VideoGpuEffect(
    twoPass = twoPass,
    fragment = { firstPass ->
        blurShader(vertical = firstPass != null, flipY = firstPass?.isThumbnail == true)
    },
    configure = { bindBlur(it, vertical = vertical) }
)