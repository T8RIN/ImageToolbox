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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.RgbFilter
import com.awxkee.aire.ColorMatrices
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter

internal class VideoMatrix(
    val matrix: VideoFilter.() -> FloatArray,
    info: FilterInfo? = null
) : VideoEffect(info)

private fun rgbMatrix(
    matrix: () -> FloatArray,
    info: FilterInfo
) = VideoMatrix(
    matrix = {
        val rgb = matrix()
        floatArrayOf(
            rgb[0], rgb[3], rgb[6], 0f,
            rgb[1], rgb[4], rgb[7], 0f,
            rgb[2], rgb[5], rgb[8], 0f,
            0f, 0f, 0f, 1f
        )
    },
    info = info
)

@VideoFilterDefinition(group = FilterGroups.COLOR, filter = Filter.Grayscale::class)
internal val GrayscaleFilter = VideoMatrix(
    matrix = {
        with(parameters as Filter.Grayscale.Value) {
            floatArrayOf(
                colorRed, colorRed, colorRed, 0f,
                colorGreen, colorGreen, colorGreen, 0f,
                colorBlue, colorBlue, colorBlue, 0f,
                0f, 0f, 0f, 1f
            )
        }
    }
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val NegativeFilter = VideoMatrix(
    matrix = { RgbFilter.createInvertedFilter().getMatrix(0, false) },
    info = FilterInfo(R.string.negative, R.string.filter_help_negative)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SepiaFilter = rgbMatrix(
    matrix = { ColorMatrices.SEPIA },
    info = FilterInfo(R.string.sepia, R.string.filter_help_sepia)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val WarmFilter = rgbMatrix(
    matrix = { ColorMatrices.WARM },
    info = FilterInfo(R.string.warm, R.string.filter_help_warm)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val CoolFilter = rgbMatrix(
    matrix = { ColorMatrices.COOL },
    info = FilterInfo(R.string.cool, R.string.filter_help_cool)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val VintageFilter = rgbMatrix(
    matrix = { ColorMatrices.VINTAGE },
    info = FilterInfo(R.string.vintage, R.string.filter_help_vintage)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val PastelFilter = rgbMatrix(
    matrix = { ColorMatrices.PASTEL },
    info = FilterInfo(R.string.pastel, R.string.filter_help_pastel)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val AchromatomalyFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.ACHROMATOMALY },
    info = FilterInfo(R.string.achromatomaly, R.string.filter_help_achromatomaly)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val AchromatopsiaFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.ACHROMATOPSIA },
    info = FilterInfo(R.string.achromatopsia, R.string.filter_help_achromatopsia)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val AutumnTonesFilter = rgbMatrix(
    matrix = { ColorMatrices.AUTUMN_TONES },
    info = FilterInfo(R.string.autumn_tones, R.string.filter_help_autumn_tones)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val BrowniFilter = rgbMatrix(
    matrix = { ColorMatrices.BROWNI },
    info = FilterInfo(R.string.browni, R.string.filter_help_browni)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val CaramelDarknessFilter = rgbMatrix(
    matrix = { ColorMatrices.CARAMEL_DARKNESS },
    info = FilterInfo(R.string.caramel_darkness, R.string.filter_help_caramel_darkness)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val CodaChromeFilter = rgbMatrix(
    matrix = { ColorMatrices.CODA_CHROME },
    info = FilterInfo(R.string.coda_chrome, R.string.filter_help_coda_chrome)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ColorExplosionFilter = rgbMatrix(
    matrix = { ColorMatrices.COLOR_EXPLOSION },
    info = FilterInfo(R.string.color_explosion, R.string.filter_help_color_explosion)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ColorfulSwirlFilter = rgbMatrix(
    matrix = { ColorMatrices.COLORFUL_SWIRL },
    info = FilterInfo(R.string.colorful_swirl, R.string.filter_help_colorful_swirl)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val CyberpunkFilter = rgbMatrix(
    matrix = { ColorMatrices.CYBERPUNK },
    info = FilterInfo(R.string.cyberpunk, R.string.filter_help_cyberpunk)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val DeepPurpleFilter = rgbMatrix(
    matrix = { ColorMatrices.DEEP_PURPLE },
    info = FilterInfo(R.string.deep_purple, R.string.filter_help_deep_purple)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val DeutaromalyFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.DEUTAROMALY },
    info = FilterInfo(R.string.deutaromaly, R.string.filter_help_deutaromaly)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val DeuteranopiaFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.DEUTARONOPIA },
    info = FilterInfo(R.string.deuteranopia, R.string.filter_help_deuteranopia)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val DigitalCodeFilter = rgbMatrix(
    matrix = { ColorMatrices.DIGITAL_CODE },
    info = FilterInfo(R.string.digital_code, R.string.filter_help_digital_code)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ElectricGradientFilter = rgbMatrix(
    matrix = { ColorMatrices.ELECTRIC_GRADIENT },
    info = FilterInfo(R.string.electric_gradient, R.string.filter_help_electric_gradient)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val FantasyLandscapeFilter = rgbMatrix(
    matrix = { ColorMatrices.FANTASY_LANDSCAPE },
    info = FilterInfo(R.string.fantasy_landscape, R.string.filter_help_fantasy_landscape)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val FuturisticGradientFilter = rgbMatrix(
    matrix = { ColorMatrices.FUTURISTIC_GRADIENT },
    info = FilterInfo(R.string.futuristic_gradient, R.string.filter_help_futuristic_gradient)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val GoldenHourFilter = rgbMatrix(
    matrix = { ColorMatrices.GOLDEN_HOUR },
    info = FilterInfo(R.string.golden_hour, R.string.filter_help_golden_hour)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val GreenSunFilter = rgbMatrix(
    matrix = { ColorMatrices.GREEN_SUN },
    info = FilterInfo(R.string.green_sun, R.string.filter_help_green_sun)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val HotSummerFilter = rgbMatrix(
    matrix = { ColorMatrices.HOT_SUMMER },
    info = FilterInfo(R.string.hot_summer, R.string.filter_help_hot_summer)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val LavenderDreamFilter = rgbMatrix(
    matrix = { ColorMatrices.LAVENDER_DREAM },
    info = FilterInfo(R.string.lavender_dream, R.string.filter_help_lavender_dream)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val LemonadeLightFilter = rgbMatrix(
    matrix = { ColorMatrices.LEMONADE_LIGHT },
    info = FilterInfo(R.string.lemonade_light, R.string.filter_help_lemonade_light)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val NightMagicFilter = rgbMatrix(
    matrix = { ColorMatrices.NIGHT_MAGIC },
    info = FilterInfo(R.string.night_magic, R.string.filter_help_night_magic)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val NightVisionFilter = rgbMatrix(
    matrix = { ColorMatrices.NIGHT_VISION },
    info = FilterInfo(R.string.night_vision, R.string.filter_help_night_vision)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val OrangeHazeFilter = rgbMatrix(
    matrix = { ColorMatrices.ORANGE_HAZE },
    info = FilterInfo(R.string.orange_haze, R.string.filter_help_orange_haze)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val PinkDreamFilter = rgbMatrix(
    matrix = { ColorMatrices.PINK_DREAM },
    info = FilterInfo(R.string.pink_dream, R.string.filter_help_pink_dream)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val PolaroidFilter = rgbMatrix(
    matrix = { ColorMatrices.POLAROID },
    info = FilterInfo(R.string.polaroid, R.string.filter_help_polaroid)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ProtanopiaFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.PROTANOPIA },
    info = FilterInfo(R.string.protanopia, R.string.filter_help_protanopia)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ProtonomalyFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.PROTANOMALY },
    info = FilterInfo(R.string.protonomaly, R.string.filter_help_protonomaly)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val PurpleMistFilter = rgbMatrix(
    matrix = { ColorMatrices.PURPLE_MIST },
    info = FilterInfo(R.string.purple_mist, R.string.filter_help_purple_mist)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val RainbowWorldFilter = rgbMatrix(
    matrix = { ColorMatrices.RAINBOW_WORLD },
    info = FilterInfo(R.string.rainbow_world, R.string.filter_help_rainbow_world)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val RedSwirlFilter = rgbMatrix(
    matrix = { ColorMatrices.RED_SWIRL },
    info = FilterInfo(R.string.red_swirl, R.string.filter_help_red_swirl)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SoftSpringLightFilter = rgbMatrix(
    matrix = { ColorMatrices.SOFT_SPRING_LIGHT },
    info = FilterInfo(R.string.soft_spring_light, R.string.filter_help_soft_spring_light)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SpacePortalFilter = rgbMatrix(
    matrix = { ColorMatrices.SPACE_PORTAL },
    info = FilterInfo(R.string.space_portal, R.string.filter_help_space_portal)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SpectralFireFilter = rgbMatrix(
    matrix = { ColorMatrices.SPECTRAL_FIRE },
    info = FilterInfo(R.string.spectral_fire, R.string.filter_help_spectral_fire)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SunriseFilter = rgbMatrix(
    matrix = { ColorMatrices.SUNRISE },
    info = FilterInfo(R.string.sunrise, R.string.filter_help_sunrise)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val TritanopiaFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.TRITANOPIA },
    info = FilterInfo(R.string.tritanopia, R.string.filter_help_tritanopia)
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val TritonomalyFilter = rgbMatrix(
    matrix = { ColorMatrices.Assistance.TRITONOMALY },
    info = FilterInfo(R.string.tritonomaly, R.string.filter_help_tritonomaly)
)