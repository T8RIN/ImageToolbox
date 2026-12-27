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

import android.opengl.GLES20
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageBulgeDistortionFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageGlassSphereFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageHalftoneFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSphereRefractionFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSwirlFilter

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.SwirlDistortion::class
)
internal val SwirlFilter = VideoGpuEffect(
    fragment = { GPUImageSwirlFilter.SWIRL_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.SwirlDistortion.Value) {
            GLES20.glUniform2f(
                uniform("center"),
                centerX,
                if (isThumbnail) centerY else 1f - centerY
            )
            set(
                name = "radius",
                value = radius
            )
            set(
                name = "angle",
                value = if (isThumbnail) angle else -angle
            )
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.BulgeDistortion::class
)
internal val BulgeFilter = VideoGpuEffect(
    fragment = { GPUImageBulgeDistortionFilter.BULGE_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.BulgeDistortion.Value) {
            GLES20.glUniform2f(uniform("center"), 0.5f, 0.5f)
            set(
                name = "radius",
                value = radius
            )
            set(
                name = "scale",
                value = scale
            )
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.GlassSphereRefraction::class
)
internal val GlassSphereFilter = VideoGpuEffect(
    fragment = { GPUImageGlassSphereFilter.SPHERE_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.GlassSphereRefraction.Value) {
            bindSphere(
                radius = radius,
                refractiveIndex = refractiveIndex
            )
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.SphereRefraction::class
)
internal val RefractionFilter = VideoGpuEffect(
    fragment = { GPUImageSphereRefractionFilter.SPHERE_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.SphereRefraction.Value) {
            bindSphere(
                radius = radius,
                refractiveIndex = refractiveIndex
            )
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.Halftone::class,
    scale = 10000
)
internal val HalftoneFilter = VideoGpuEffect(
    fragment = { GPUImageHalftoneFilter.HALFTONE_FRAGMENT_SHADER },
    configure = {
        set(
            name = "fractionalWidthOfPixel",
            value = it.amount / 10000f
        )
    }
)

private fun VideoGpuImageFilter.bindSphere(radius: Float, refractiveIndex: Float) {
    GLES20.glUniform2f(uniform("center"), 0.5f, 0.5f)
    set(
        name = "radius",
        value = radius.coerceAtLeast(0.00001f)
    )
    set(
        name = "refractiveIndex",
        value = refractiveIndex
    )
}