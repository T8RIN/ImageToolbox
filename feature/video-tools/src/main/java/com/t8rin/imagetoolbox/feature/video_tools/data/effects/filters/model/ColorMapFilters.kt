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
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuEffect
import com.t8rin.opencv_tools.color_map.model.ColorMapType

private const val COLOR_MAP = """
    precision highp float;
    varying highp vec2 textureCoordinate;
    uniform sampler2D inputImageTexture;
    uniform sampler2D inputImageTexture2;
    uniform float gradient;

    void main() {
        vec3 source = texture2D(inputImageTexture, textureCoordinate).rgb;
        float gray = gradient > 0.5
            ? floor(dot(floor(source * 255.0 + 0.5), vec3(77.0, 150.0, 29.0)) / 256.0)
            : floor(dot(source, vec3(0.299, 0.587, 0.114)) * 255.0 + 0.5);
        gl_FragColor = texture2D(inputImageTexture2, vec2((gray + 0.5) / 256.0, 0.5));
    }
"""

private fun colorMap(
    map: ColorMapType,
    info: FilterInfo
) = VideoGpuEffect(
    info = info,
    fragment = { COLOR_MAP },
    configure = {
        bindColorMap(map)
        set(
            name = "opacity",
            value = it.amount / 100f
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.COLOR,
    filter = Filter.GradientMap::class
)
internal val GradientMapFilter = VideoGpuEffect(
    fragment = { COLOR_MAP },
    configure = {
        set(
            name = "gradient",
            value = 1f
        )
        bindGradientMap((it.parameters as Filter.GradientMap.Value).palette)
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val AutumnFilter = colorMap(
    map = ColorMapType.AUTUMN,
    info = FilterInfo(
        title = R.string.autumn,
        help = R.string.filter_help_autumn
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val BoneFilter = colorMap(
    map = ColorMapType.BONE,
    info = FilterInfo(
        title = R.string.bone,
        help = R.string.filter_help_bone
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val CividisFilter = colorMap(
    map = ColorMapType.CIVIDIS,
    info = FilterInfo(
        title = R.string.cividis,
        help = R.string.filter_help_cividis
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val CoolVariantFilter = colorMap(
    map = ColorMapType.COOL,
    info = FilterInfo(
        title = R.string.cool_variant,
        help = R.string.filter_help_cool_variant
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val DeepGreenFilter = colorMap(
    map = ColorMapType.DEEPGREEN,
    info = FilterInfo(
        title = R.string.deep_green,
        help = R.string.filter_help_deep_green
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val HotFilter = colorMap(
    map = ColorMapType.HOT,
    info = FilterInfo(
        title = R.string.hot,
        help = R.string.filter_help_hot
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val HsvFilter = colorMap(
    map = ColorMapType.HSV,
    info = FilterInfo(
        title = R.string.hsv,
        help = R.string.filter_help_hsv
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val InfernoFilter = colorMap(
    map = ColorMapType.INFERNO,
    info = FilterInfo(
        title = R.string.inferno,
        help = R.string.filter_help_inferno
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val JetFilter = colorMap(
    map = ColorMapType.JET,
    info = FilterInfo(
        title = R.string.jet,
        help = R.string.filter_help_jet
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val MagmaFilter = colorMap(
    map = ColorMapType.MAGMA,
    info = FilterInfo(
        title = R.string.magma,
        help = R.string.filter_help_magma
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val OceanFilter = colorMap(
    map = ColorMapType.OCEAN,
    info = FilterInfo(
        title = R.string.ocean,
        help = R.string.filter_help_ocean
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ParulaFilter = colorMap(
    map = ColorMapType.PARULA,
    info = FilterInfo(
        title = R.string.parula,
        help = R.string.filter_help_parula
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val PinkFilter = colorMap(
    map = ColorMapType.PINK,
    info = FilterInfo(
        title = R.string.pink,
        help = R.string.filter_help_pink
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val PlasmaFilter = colorMap(
    map = ColorMapType.PLASMA,
    info = FilterInfo(
        title = R.string.plasma,
        help = R.string.filter_help_plasma
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val RainbowFilter = colorMap(
    map = ColorMapType.RAINBOW,
    info = FilterInfo(
        title = R.string.rainbow,
        help = R.string.filter_help_rainbow
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SpringFilter = colorMap(
    map = ColorMapType.SPRING,
    info = FilterInfo(
        title = R.string.spring,
        help = R.string.filter_help_spring
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SummerFilter = colorMap(
    map = ColorMapType.SUMMER,
    info = FilterInfo(
        title = R.string.summer,
        help = R.string.filter_help_summer
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val TurboFilter = colorMap(
    map = ColorMapType.TURBO,
    info = FilterInfo(
        title = R.string.turbo,
        help = R.string.filter_help_turbo
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val TwilightFilter = colorMap(
    map = ColorMapType.TWILIGHT,
    info = FilterInfo(
        title = R.string.twilight,
        help = R.string.filter_help_twilight
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val TwilightShiftedFilter = colorMap(
    map = ColorMapType.TWILIGHT_SHIFTED,
    info = FilterInfo(
        title = R.string.twilight_shifted,
        help = R.string.filter_help_twilight_shifted
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ViridisFilter = colorMap(
    map = ColorMapType.VIRIDIS,
    info = FilterInfo(
        title = R.string.viridis,
        help = R.string.filter_help_viridis
    )
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val WinterFilter = colorMap(
    map = ColorMapType.WINTER,
    info = FilterInfo(
        title = R.string.winter,
        help = R.string.filter_help_winter
    )
)