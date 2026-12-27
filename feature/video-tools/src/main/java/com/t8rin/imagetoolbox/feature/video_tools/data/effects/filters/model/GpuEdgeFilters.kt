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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders.morphologyShader
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders.sketchShader
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import jp.co.cyberagent.android.gpuimage.filter.GPUImage3x3ConvolutionFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImage3x3TextureSamplingFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageCGAColorspaceFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageDirectionalSobelEdgeDetectionFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageLaplacianFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageLuminanceThresholdFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageNonMaximumSuppressionFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSharpenFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSobelEdgeDetectionFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSobelThresholdFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageToonFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageWeakPixelInclusionFilter

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.Sharpen::class,
    scale = 100
)
internal val SharpenFilter = VideoGpuEffect(
    vertex = GPUImageSharpenFilter.SHARPEN_VERTEX_SHADER,
    fragment = { GPUImageSharpenFilter.SHARPEN_FRAGMENT_SHADER },
    configure = {
        set(
            name = "sharpness",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val LuminanceGradientFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.video_filter_directional_sobel,
        help = R.string.video_filter_help_directional_sobel
    ),
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = {
        GPUImageDirectionalSobelEdgeDetectionFilter.DIRECTIONAL_SOBEL_EDGE_DETECTION_FRAGMENT_SHADER
            .withLuminance()
    },
    configure = {
        set(
            name = "texelHeight",
            value = (if (isThumbnail) 1f else -1f) / outputHeight
        )
        set(
            name = "opacity",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val NonMaximumSuppressionFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.non_maximum_suppression,
        help = R.string.filter_help_non_maximum_suppression
    ),
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = { GPUImageNonMaximumSuppressionFilter.NMS_FRAGMENT_SHADER },
    configure = {
        set(
            name = "opacity",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val WeakPixelInclusionFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.weak_pixel_inclusion,
        help = R.string.filter_help_weak_pixel_inclusion
    ),
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = { GPUImageWeakPixelInclusionFilter.WEAKPIXEL_FRAGMENT_SHADER },
    configure = {
        set(
            name = "opacity",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SobelThresholdFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.video_filter_sobel_threshold,
        help = R.string.video_filter_help_sobel_threshold
    ),
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = { GPUImageSobelThresholdFilter.SOBEL_THRESHOLD_EDGE_DETECTION.withLuminance() },
    configure = {
        set(
            name = "threshold",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.SobelEdgeDetection::class,
    scale = 1
)
internal val SobelFilter = VideoGpuEffect(
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = { GPUImageSobelEdgeDetectionFilter.SOBEL_EDGE_DETECTION.withLuminance() },
    configure = {
        set(
            name = "texelWidth",
            value = it.amount.toFloat() / outputWidth
        )
        set(
            name = "texelHeight",
            value = it.amount.toFloat() / outputHeight
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Threshold::class,
    scale = 1
)
internal val ThresholdFilter = VideoGpuEffect(
    fragment = { GPUImageLuminanceThresholdFilter.LUMINANCE_THRESHOLD_FRAGMENT_SHADER },
    configure = {
        set(
            name = "threshold",
            value = (it.amount + 0.5f) / 255f
        )
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val LaplacianFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.laplacian,
        help = R.string.filter_help_laplacian
    ),
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = { GPUImageLaplacianFilter.LAPLACIAN_FRAGMENT_SHADER },
    configure = {
        val kernel = floatArrayOf(
            0.5f, 1f, 0.5f,
            1f, -6f, 1f,
            0.5f, 1f, 0.5f
        )
        GLES20.glUniformMatrix3fv(uniform("convolutionMatrix"), 1, false, kernel, 0)
        set(
            name = "opacity",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Emboss::class,
    scale = 100
)
internal val EmbossFilter = VideoGpuEffect(
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = { GPUImage3x3ConvolutionFilter.THREE_X_THREE_TEXTURE_SAMPLING_FRAGMENT_SHADER },
    configure = {
        set(
            name = "texelHeight",
            value = (if (isThumbnail) 1f else -1f) / outputHeight
        )
        val fraction = it.amount / 100f
        val kernel = floatArrayOf(
            -2 * fraction, -fraction, 0f,
            -fraction, 1f, fraction,
            0f, fraction, 2 * fraction
        )
        GLES20.glUniformMatrix3fv(uniform("convolutionMatrix"), 1, false, kernel, 0)
    }
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Dilation::class
)
internal val DilationFilter = morphology()

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Erode::class
)
internal val ErodeFilter = morphology()

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.MorphologicalGradient::class
)
internal val MorphologicalGradientFilter = morphology()

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Opening::class
)
internal val OpeningFilter = morphology()

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Closing::class
)
internal val ClosingFilter = morphology()

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.TopHat::class
)
internal val TopHatFilter = morphologicalDifference(direction = 1f)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.BlackHat::class
)
internal val BlackHatFilter = morphologicalDifference(direction = -1f)

private fun morphology() = VideoGpuEffect(
    multiPass = true,
    fragment = { firstPass ->
        morphologyShader(
            vertical = firstPass != null,
            flipY = firstPass?.isThumbnail == true
        )
    },
    configure = { layer ->
        when (val value = layer.parameters) {
            is Filter.Dilation.Value -> bindKernel(
                size = value.justSize,
                circle = value.useCircleKernel
            )

            is Filter.Erode.Value -> bindKernel(
                size = value.justSize,
                circle = value.useCircleKernel
            )

            is Filter.MorphologicalGradient.Value -> bindKernel(
                size = value.justSize,
                circle = value.useCircleKernel
            )

            is Filter.Opening.Value -> bindKernel(
                size = value.justSize,
                circle = value.useCircleKernel
            )

            is Filter.Closing.Value -> bindKernel(
                size = value.justSize,
                circle = value.useCircleKernel
            )

            is Filter.TopHat.Value -> bindKernel(
                size = value.justSize,
                circle = value.useCircleKernel
            )

            is Filter.BlackHat.Value -> bindKernel(
                size = value.justSize,
                circle = value.useCircleKernel
            )

            else -> error("Missing kernel for ${layer.type}")
        }
    }
)

private fun morphologicalDifference(direction: Float) = VideoGpuEffect(
    multiPass = true,
    fragment = {
        """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform sampler2D original;
        uniform float direction;

        void main() {
            vec3 source = texture2D(original, textureCoordinate).rgb;
            vec3 filtered = texture2D(inputImageTexture, textureCoordinate).rgb;
            gl_FragColor = vec4(max((source - filtered) * direction, 0.0), 1.0);
        }
        """
    },
    configure = {
        set(
            name = "direction",
            value = direction
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.ARTISTIC,
    filter = Filter.Sketch::class,
    scale = 1
)
internal val SketchFilter = VideoGpuEffect(
    multiPass = true,
    fragment = { firstPass ->
        if (firstPass == null) {
            Type.Dilation.morphologyShader(
                vertical = false,
                flipY = false
            )
        } else sketchShader(flipY = firstPass.isThumbnail)
    },
    configure = {
        set(
            name = "kernelSize",
            value = it.amount.toFloat()
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.ARTISTIC,
    filter = Filter.Toon::class
)
internal val ToonFilter = VideoGpuEffect(
    vertex = GPUImage3x3TextureSamplingFilter.THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER,
    fragment = { GPUImageToonFilter.TOON_FRAGMENT_SHADER },
    configure = {
        with(it.parameters as Filter.Toon.Value) {
            set(
                name = "threshold",
                value = threshold
            )
            set(
                name = "quantizationLevels",
                value = quantizationLevels.coerceAtLeast(1f)
            )
        }
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val CgaFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.cga_colorspace,
        help = R.string.filter_help_cga_colorspace
    ),
    fragment = { GPUImageCGAColorspaceFilter.CGACOLORSPACE_FRAGMENT_SHADER },
    configure = {
        set(
            name = "opacity",
            value = it.amount / 100f
        )
    }
)

private fun VideoGpuImageFilter.bindKernel(size: Float, circle: Boolean) {
    set(
        name = "kernelSize",
        value = size.toInt().toFloat()
    )
    GLES20.glUniform1i(uniform("circle"), if (circle) 1 else 0)
}

private fun String.withLuminance() = """
    highp vec4 sampleLuminance(lowp sampler2D sourceTexture, highp vec2 uv) {
        highp vec4 color = texture2D(sourceTexture, uv);
        return vec4(vec3(dot(color.rgb, vec3(0.2125, 0.7154, 0.0721))), color.a);
    }
    #define texture2D sampleLuminance
    $this
    #undef texture2D
"""
