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
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders.CHROMA_KEY_SHADER
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.rgb
import jp.co.cyberagent.android.gpuimage.filter.GPUImageBrightnessFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageColorBalanceFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageContrastFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageExposureFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFalseColorFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageGammaFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageHazeFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageHueFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageLevelsFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageLuminanceFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageMonochromeFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImagePosterizeFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSolarizeFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageVignetteFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageWhiteBalanceFilter
import kotlin.math.PI

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val BlackAndWhiteFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.black_and_white,
        help = R.string.filter_help_black_and_white
    ),
    fragment = { GPUImageLuminanceFilter.LUMINANCE_FRAGMENT_SHADER },
    configure = {
        set(
            name = "opacity",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Brightness::class,
    scale = 100
)
internal val BrightnessFilter = VideoGpuEffect(
    fragment = { GPUImageBrightnessFilter.BRIGHTNESS_FRAGMENT_SHADER },
    configure = {
        set(
            name = "brightness",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Contrast::class,
    scale = 100,
    offset = 100
)
internal val ContrastFilter = VideoGpuEffect(
    fragment = { GPUImageContrastFilter.CONTRAST_FRAGMENT_SHADER },
    configure = {
        set(
            name = "contrast",
            value = (it.amount + 100f) / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Exposure::class,
    scale = 100
)
internal val ExposureFilter = VideoGpuEffect(
    fragment = { GPUImageExposureFilter.EXPOSURE_FRAGMENT_SHADER },
    configure = {
        set(
            name = "exposure",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Gamma::class,
    scale = 100
)
internal val GammaFilter = VideoGpuEffect(
    fragment = { GPUImageGammaFilter.GAMMA_FRAGMENT_SHADER },
    configure = {
        set(
            name = "gamma",
            value = (it.amount / 100f).coerceAtLeast(0.001f)
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.Hue::class,
    scale = 100
)
internal val HueFilter = VideoGpuEffect(
    fragment = { GPUImageHueFilter.HUE_FRAGMENT_SHADER },
    configure = {
        set(
            name = "hueAdjust",
            value = it.amount / 100f * PI.toFloat() / 180f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.WhiteBalance::class
)
internal val WhiteBalanceFilter = VideoGpuEffect(
    fragment = { GPUImageWhiteBalanceFilter.WHITE_BALANCE_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.WhiteBalance.Value) {
            set(
                name = "temperature",
                value = (temperature - 5000f) * if (temperature < 5000) 0.0004f else 0.00006f
            )
            set(
                name = "tint",
                value = tint / 100f
            )
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.ColorBalance::class
)
internal val ColorBalanceFilter = VideoGpuEffect(
    fragment = { GPUImageColorBalanceFilter.GPU_IMAGE_COLOR_BALANCE_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.ColorBalance.Value) {
            GLES20.glUniform3fv(uniform("highlightsShift"), 1, adjustments, 0)
            GLES20.glUniform3fv(uniform("midtonesShift"), 1, adjustments, 3)
            GLES20.glUniform3fv(uniform("shadowsShift"), 1, adjustments, 6)
            GLES20.glUniform1i(uniform("preserveLuminosity"), 1)
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Levels::class
)
internal val LevelsFilter = VideoGpuEffect(
    fragment = { GPUImageLevelsFilter.LEVELS_FRAGMET_SHADER },
    configure = {
        with(it.parameters as Filter.Levels.Value) {
            GLES20.glUniform3f(uniform("levelMinimum"), lowInput, lowInput, lowInput)
            val high = if (highInput == lowInput) lowInput + 0.00001f else highInput
            GLES20.glUniform3f(uniform("levelMaximum"), high, high, high)
            GLES20.glUniform3f(uniform("levelMiddle"), 1f, 1f, 1f)
            GLES20.glUniform3f(uniform("minOutput"), lowOutput, lowOutput, lowOutput)
            GLES20.glUniform3f(uniform("maxOutput"), highOutput, highOutput, highOutput)
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Haze::class
)
internal val HazeFilter = VideoGpuEffect(
    fragment = { GPUImageHazeFilter.HAZE_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.Haze.Value) {
            set(
                name = "distance",
                value = distance
            )
            set(
                name = "slope",
                value = slope
            )
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.Monochrome::class
)
internal val MonochromeFilter = VideoGpuEffect(
    fragment = { GPUImageMonochromeFilter.MONOCHROME_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.Monochrome.Value) {
            set(
                name = "intensity",
                value = intensity
            )
            GLES20.glUniform3fv(uniform("filterColor"), 1, color.colorInt.rgb(), 0)
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Vignette::class
)
internal val VignetteFilter = VideoGpuEffect(
    fragment = { GPUImageVignetteFilter.VIGNETTING_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.Vignette.Value) {
            GLES20.glUniform2f(uniform("vignetteCenter"), 0.5f, 0.5f)
            GLES20.glUniform3fv(uniform("vignetteColor"), 1, color.colorInt.rgb(), 0)
            set(
                name = "vignetteStart",
                value = start
            )
            set(
                name = "vignetteEnd",
                value = if (start == end) start + 0.00001f else end
            )
        }
    }
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.Posterize::class,
    scale = 1
)
internal val PosterizeFilter = VideoGpuEffect(
    fragment = { GPUImagePosterizeFilter.POSTERIZE_FRAGMENT_SHADER },
    configure = {
        set(
            name = "colorLevels",
            value = it.amount.toFloat()
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.Solarize::class,
    scale = 100
)
internal val SolarizeFilter = VideoGpuEffect(
    fragment = { GPUImageSolarizeFilter.SOLATIZE_FRAGMENT_SHADER },
    configure = {
        set(
            name = "threshold",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.FalseColor::class
)
internal val FalseColorFilter = VideoGpuEffect(
    fragment = { GPUImageFalseColorFilter.FALSECOLOR_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.FalseColor.Value) {
            GLES20.glUniform3fv(uniform("firstColor"), 1, darkColor.colorInt.rgb(), 0)
            GLES20.glUniform3fv(uniform("secondColor"), 1, lightColor.colorInt.rgb(), 0)
        }
    }
)

@VideoFilterDefinition(group = FilterGroups.COLOR)
internal val ChromaKeyFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.video_chroma_key,
        help = R.string.video_chroma_key_sub
    ),
    fragment = { CHROMA_KEY_SHADER },
    configure = {
        val key = requireNotNull(it.chromaKey)
        GLES20.glUniform3fv(uniform("uKey"), 1, key.key.rgb(), 0)
        GLES20.glUniform3fv(uniform("uBackground"), 1, key.color.rgb(), 0)
        set(
            name = "uTolerance",
            value = key.tolerance / 100f
        )
        set(
            name = "uSoftness",
            value = key.softness / 100f
        )
        set(
            name = "uSpill",
            value = key.spill / 100f
        )
        set(
            name = "uUseAlpha",
            value = if (key.background == null && key.backgroundUri == null) 0f else 1f
        )
        GLES20.glUniform1i(uniform("uPremultiply"), if (isThumbnail) 1 else 0)
    }
)
