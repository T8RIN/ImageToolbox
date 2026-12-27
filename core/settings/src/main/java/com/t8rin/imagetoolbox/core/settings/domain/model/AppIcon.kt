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

package com.t8rin.imagetoolbox.core.settings.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.t8rin.imagetoolbox.core.resources.R

enum class AppIcon(
    @StringRes val title: Int,
    @DrawableRes val previewDrawable: Int? = null,
    @DrawableRes val monochromeDrawable: Int? = null
) {
    Default(
        title = R.string.defaultt
    ),
    Signature(
        title = R.string.app_icon_signature,
        previewDrawable = R.drawable.it_icon_signature,
        monochromeDrawable = R.drawable.it_mono_signature
    ),
    Amoled(
        title = R.string.app_icon_amoled,
        previewDrawable = R.drawable.it_icon_amoled
    ),
    BlackMarble(
        title = R.string.app_icon_black_marble,
        previewDrawable = R.drawable.it_icon_black_marble,
        monochromeDrawable = R.drawable.it_mono_black_marble
    ),
    Obsidian(
        title = R.string.app_icon_obsidian,
        previewDrawable = R.drawable.it_icon_obsidian
    ),
    Starlight(
        title = R.string.app_icon_starlight,
        previewDrawable = R.drawable.it_icon_starlight,
        monochromeDrawable = R.drawable.it_mono_starlight
    ),
    WineVelvet(
        title = R.string.app_icon_wine_velvet,
        previewDrawable = R.drawable.it_icon_wine_velvet,
        monochromeDrawable = R.drawable.it_mono_wine_velvet
    ),
    Neon(
        title = R.string.neon,
        previewDrawable = R.drawable.it_icon_neon
    ),
    Ember(
        title = R.string.code_background_ember,
        previewDrawable = R.drawable.it_icon_ember,
        monochromeDrawable = R.drawable.it_mono_ember
    ),
    RoyalVelvet(
        title = R.string.app_icon_royal_velvet,
        previewDrawable = R.drawable.it_icon_royal_velvet,
        monochromeDrawable = R.drawable.it_mono_royal_velvet
    ),
    Prism(
        title = R.string.app_icon_prism,
        previewDrawable = R.drawable.it_icon_prism
    ),
    Lapis(
        title = R.string.app_icon_lapis,
        previewDrawable = R.drawable.it_icon_lapis,
        monochromeDrawable = R.drawable.it_mono_lapis
    ),
    PlumEnamel(
        title = R.string.app_icon_plum_enamel,
        previewDrawable = R.drawable.it_icon_plum_enamel,
        monochromeDrawable = R.drawable.it_mono_plum_enamel
    ),
    Carbon(
        title = R.string.app_icon_carbon,
        previewDrawable = R.drawable.it_icon_carbon,
        monochromeDrawable = R.drawable.it_mono_carbon
    ),
    Refraction(
        title = R.string.texture_refraction,
        previewDrawable = R.drawable.it_icon_refraction,
        monochromeDrawable = R.drawable.it_mono_refraction
    ),
    Gilded(
        title = R.string.app_icon_gilded,
        previewDrawable = R.drawable.it_icon_gilded,
        monochromeDrawable = R.drawable.it_mono_gilded
    ),
    Smoke(
        title = R.string.texture_smoke,
        previewDrawable = R.drawable.it_icon_smoke,
        monochromeDrawable = R.drawable.it_mono_smoke
    ),
    Chrome(
        title = R.string.chrome,
        previewDrawable = R.drawable.it_icon_chrome,
        monochromeDrawable = R.drawable.it_mono_chrome
    ),
    Malachite(
        title = R.string.texture_malachite,
        previewDrawable = R.drawable.it_icon_malachite,
        monochromeDrawable = R.drawable.it_mono_malachite
    ),
    VioletHaze(
        title = R.string.app_icon_violet_haze,
        previewDrawable = R.drawable.it_icon_violet_haze,
        monochromeDrawable = R.drawable.it_mono_violet_haze
    ),
    Fuchsia(
        title = R.string.app_icon_fuchsia,
        previewDrawable = R.drawable.it_icon_fuchsia,
        monochromeDrawable = R.drawable.it_mono_fuchsia
    ),
    Cobalt(
        title = R.string.app_icon_cobalt,
        previewDrawable = R.drawable.it_icon_cobalt,
        monochromeDrawable = R.drawable.it_mono_cobalt
    ),
    Titanium(
        title = R.string.app_icon_titanium,
        previewDrawable = R.drawable.it_icon_titanium,
        monochromeDrawable = R.drawable.it_mono_titanium
    ),
    Crimson(
        title = R.string.app_icon_crimson,
        previewDrawable = R.drawable.it_icon_crimson,
        monochromeDrawable = R.drawable.it_mono_crimson
    ),
    Blueprint(
        title = R.string.app_icon_blueprint,
        previewDrawable = R.drawable.it_icon_blueprint,
        monochromeDrawable = R.drawable.it_mono_blueprint
    ),
    Copper(
        title = R.string.fractal_palette_copper,
        previewDrawable = R.drawable.it_icon_copper,
        monochromeDrawable = R.drawable.it_mono_copper
    ),
    Saddle(
        title = R.string.app_icon_saddle,
        previewDrawable = R.drawable.it_icon_saddle,
        monochromeDrawable = R.drawable.it_mono_saddle
    ),
    Tidal(
        title = R.string.app_icon_tidal,
        previewDrawable = R.drawable.it_icon_tidal,
        monochromeDrawable = R.drawable.it_mono_tidal
    ),
    Glass(
        title = R.string.app_icon_glass,
        previewDrawable = R.drawable.it_icon_glass,
        monochromeDrawable = R.drawable.it_mono_glass
    ),
    Amber(
        title = R.string.app_icon_amber,
        previewDrawable = R.drawable.it_icon_amber,
        monochromeDrawable = R.drawable.it_mono_amber
    ),
    Terracotta(
        title = R.string.app_icon_terracotta,
        previewDrawable = R.drawable.it_icon_terracotta,
        monochromeDrawable = R.drawable.it_mono_terracotta
    ),
    Aurora(
        title = R.string.texture_aurora,
        previewDrawable = R.drawable.it_icon_aurora,
        monochromeDrawable = R.drawable.it_mono_aurora
    ),
    CoralSilk(
        title = R.string.app_icon_coral_silk,
        previewDrawable = R.drawable.it_icon_coral_silk,
        monochromeDrawable = R.drawable.it_mono_coral_silk
    ),
    Sunset(
        title = R.string.code_background_sunset,
        previewDrawable = R.drawable.it_icon_sunset,
        monochromeDrawable = R.drawable.it_mono_sunset
    ),
    FrostedSteel(
        title = R.string.app_icon_frosted_steel,
        previewDrawable = R.drawable.it_icon_frosted_steel,
        monochromeDrawable = R.drawable.it_mono_frosted_steel
    ),
    Champagne(
        title = R.string.app_icon_champagne,
        previewDrawable = R.drawable.it_icon_champagne,
        monochromeDrawable = R.drawable.it_mono_champagne
    ),
    Lagoon(
        title = R.string.app_icon_lagoon,
        previewDrawable = R.drawable.it_icon_lagoon,
        monochromeDrawable = R.drawable.it_mono_lagoon
    ),
    SageMarble(
        title = R.string.app_icon_sage_marble,
        previewDrawable = R.drawable.it_icon_sage_marble,
        monochromeDrawable = R.drawable.it_mono_sage_marble
    ),
    FrostViolet(
        title = R.string.app_icon_frost_violet,
        previewDrawable = R.drawable.it_icon_frost_violet,
        monochromeDrawable = R.drawable.it_mono_frost_violet
    ),
    Marigold(
        title = R.string.app_icon_marigold,
        previewDrawable = R.drawable.it_icon_marigold,
        monochromeDrawable = R.drawable.it_mono_marigold
    ),
    Pearl(
        title = R.string.app_icon_pearl,
        previewDrawable = R.drawable.it_icon_pearl,
        monochromeDrawable = R.drawable.it_mono_pearl
    ),
    RoseQuartz(
        title = R.string.app_icon_rose_quartz,
        previewDrawable = R.drawable.it_icon_rose_quartz,
        monochromeDrawable = R.drawable.it_mono_rose_quartz
    ),
    Slate(
        title = R.string.app_icon_slate,
        previewDrawable = R.drawable.it_icon_slate,
        monochromeDrawable = R.drawable.it_mono_slate
    ),
    Vintage(
        title = R.string.vintage,
        previewDrawable = R.drawable.it_icon_vintage,
        monochromeDrawable = R.drawable.it_mono_vintage
    ),
    SoftRelief(
        title = R.string.app_icon_soft_relief,
        previewDrawable = R.drawable.it_icon_soft_relief,
        monochromeDrawable = R.drawable.it_mono_soft_relief
    ),
    Chartreuse(
        title = R.string.app_icon_chartreuse,
        previewDrawable = R.drawable.it_icon_chartreuse,
        monochromeDrawable = R.drawable.it_mono_chartreuse
    ),
    Parchment(
        title = R.string.app_icon_parchment,
        previewDrawable = R.drawable.it_icon_parchment,
        monochromeDrawable = R.drawable.it_mono_parchment
    ),
    Porcelain(
        title = R.string.app_icon_porcelain,
        previewDrawable = R.drawable.it_icon_porcelain
    ),
    Monochrome(
        title = R.string.monochrome,
        previewDrawable = R.drawable.it_icon_monochrome
    ),
    Chromatic(
        title = R.string.app_icon_chromatic,
        previewDrawable = R.drawable.it_icon_chromatic
    );

    companion object {
        fun fromName(name: String?): AppIcon? = entries.find {
            it.name == name
        }
    }
}