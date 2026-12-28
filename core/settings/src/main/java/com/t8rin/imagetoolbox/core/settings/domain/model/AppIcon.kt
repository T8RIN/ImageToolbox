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
import com.t8rin.imagetoolbox.core.resources.app_icons.R as AppIconResources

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
        previewDrawable = AppIconResources.drawable.it_icon_signature,
        monochromeDrawable = AppIconResources.drawable.it_mono_signature
    ),
    Amoled(
        title = R.string.app_icon_amoled,
        previewDrawable = AppIconResources.drawable.it_icon_amoled
    ),
    BlackMarble(
        title = R.string.app_icon_black_marble,
        previewDrawable = AppIconResources.drawable.it_icon_black_marble,
        monochromeDrawable = AppIconResources.drawable.it_mono_black_marble
    ),
    Obsidian(
        title = R.string.app_icon_obsidian,
        previewDrawable = AppIconResources.drawable.it_icon_obsidian
    ),
    Starlight(
        title = R.string.app_icon_starlight,
        previewDrawable = AppIconResources.drawable.it_icon_starlight,
        monochromeDrawable = AppIconResources.drawable.it_mono_starlight
    ),
    WineVelvet(
        title = R.string.app_icon_wine_velvet,
        previewDrawable = AppIconResources.drawable.it_icon_wine_velvet,
        monochromeDrawable = AppIconResources.drawable.it_mono_wine_velvet
    ),
    Neon(
        title = R.string.neon,
        previewDrawable = AppIconResources.drawable.it_icon_neon
    ),
    Ember(
        title = R.string.code_background_ember,
        previewDrawable = AppIconResources.drawable.it_icon_ember,
        monochromeDrawable = AppIconResources.drawable.it_mono_ember
    ),
    RoyalVelvet(
        title = R.string.app_icon_royal_velvet,
        previewDrawable = AppIconResources.drawable.it_icon_royal_velvet,
        monochromeDrawable = AppIconResources.drawable.it_mono_royal_velvet
    ),
    Prism(
        title = R.string.app_icon_prism,
        previewDrawable = AppIconResources.drawable.it_icon_prism
    ),
    Lapis(
        title = R.string.app_icon_lapis,
        previewDrawable = AppIconResources.drawable.it_icon_lapis,
        monochromeDrawable = AppIconResources.drawable.it_mono_lapis
    ),
    PlumEnamel(
        title = R.string.app_icon_plum_enamel,
        previewDrawable = AppIconResources.drawable.it_icon_plum_enamel,
        monochromeDrawable = AppIconResources.drawable.it_mono_plum_enamel
    ),
    Carbon(
        title = R.string.app_icon_carbon,
        previewDrawable = AppIconResources.drawable.it_icon_carbon,
        monochromeDrawable = AppIconResources.drawable.it_mono_carbon
    ),
    Refraction(
        title = R.string.texture_refraction,
        previewDrawable = AppIconResources.drawable.it_icon_refraction,
        monochromeDrawable = AppIconResources.drawable.it_mono_refraction
    ),
    Gilded(
        title = R.string.app_icon_gilded,
        previewDrawable = AppIconResources.drawable.it_icon_gilded,
        monochromeDrawable = AppIconResources.drawable.it_mono_gilded
    ),
    Smoke(
        title = R.string.texture_smoke,
        previewDrawable = AppIconResources.drawable.it_icon_smoke,
        monochromeDrawable = AppIconResources.drawable.it_mono_smoke
    ),
    Chrome(
        title = R.string.chrome,
        previewDrawable = AppIconResources.drawable.it_icon_chrome,
        monochromeDrawable = AppIconResources.drawable.it_mono_chrome
    ),
    Kintsugi(
        title = R.string.texture_kintsugi,
        previewDrawable = AppIconResources.drawable.it_icon_kintsugi,
        monochromeDrawable = AppIconResources.drawable.it_mono_kintsugi
    ),
    Malachite(
        title = R.string.texture_malachite,
        previewDrawable = AppIconResources.drawable.it_icon_malachite,
        monochromeDrawable = AppIconResources.drawable.it_mono_malachite
    ),
    Vinyl(
        title = R.string.app_icon_vinyl,
        previewDrawable = AppIconResources.drawable.it_icon_vinyl,
        monochromeDrawable = AppIconResources.drawable.it_mono_vinyl
    ),
    VioletHaze(
        title = R.string.app_icon_violet_haze,
        previewDrawable = AppIconResources.drawable.it_icon_violet_haze,
        monochromeDrawable = AppIconResources.drawable.it_mono_violet_haze
    ),
    Fuchsia(
        title = R.string.app_icon_fuchsia,
        previewDrawable = AppIconResources.drawable.it_icon_fuchsia,
        monochromeDrawable = AppIconResources.drawable.it_mono_fuchsia
    ),
    Cobalt(
        title = R.string.app_icon_cobalt,
        previewDrawable = AppIconResources.drawable.it_icon_cobalt,
        monochromeDrawable = AppIconResources.drawable.it_mono_cobalt
    ),
    Titanium(
        title = R.string.app_icon_titanium,
        previewDrawable = AppIconResources.drawable.it_icon_titanium,
        monochromeDrawable = AppIconResources.drawable.it_mono_titanium
    ),
    Crimson(
        title = R.string.app_icon_crimson,
        previewDrawable = AppIconResources.drawable.it_icon_crimson,
        monochromeDrawable = AppIconResources.drawable.it_mono_crimson
    ),
    Fossil(
        title = R.string.app_icon_fossil,
        previewDrawable = AppIconResources.drawable.it_icon_fossil,
        monochromeDrawable = AppIconResources.drawable.it_mono_fossil
    ),
    Circuit(
        title = R.string.app_icon_circuit,
        previewDrawable = AppIconResources.drawable.it_icon_circuit,
        monochromeDrawable = AppIconResources.drawable.it_mono_circuit
    ),
    Blueprint(
        title = R.string.app_icon_blueprint,
        previewDrawable = AppIconResources.drawable.it_icon_blueprint,
        monochromeDrawable = AppIconResources.drawable.it_mono_blueprint
    ),
    Metro(
        title = R.string.app_icon_metro,
        previewDrawable = AppIconResources.drawable.it_icon_metro,
        monochromeDrawable = AppIconResources.drawable.it_mono_metro
    ),
    Clockwork(
        title = R.string.app_icon_clockwork,
        previewDrawable = AppIconResources.drawable.it_icon_clockwork,
        monochromeDrawable = AppIconResources.drawable.it_mono_clockwork
    ),
    Arcade(
        title = R.string.app_icon_arcade,
        previewDrawable = AppIconResources.drawable.it_icon_arcade,
        monochromeDrawable = AppIconResources.drawable.it_mono_arcade
    ),
    Copper(
        title = R.string.fractal_palette_copper,
        previewDrawable = AppIconResources.drawable.it_icon_copper,
        monochromeDrawable = AppIconResources.drawable.it_mono_copper
    ),
    Saddle(
        title = R.string.app_icon_saddle,
        previewDrawable = AppIconResources.drawable.it_icon_saddle,
        monochromeDrawable = AppIconResources.drawable.it_mono_saddle
    ),
    Tidal(
        title = R.string.app_icon_tidal,
        previewDrawable = AppIconResources.drawable.it_icon_tidal,
        monochromeDrawable = AppIconResources.drawable.it_mono_tidal
    ),
    Sprocket(
        title = R.string.app_icon_sprocket,
        previewDrawable = AppIconResources.drawable.it_icon_sprocket,
        monochromeDrawable = AppIconResources.drawable.it_mono_sprocket
    ),
    Facet(
        title = R.string.app_icon_facet,
        previewDrawable = AppIconResources.drawable.it_icon_facet,
        monochromeDrawable = AppIconResources.drawable.it_mono_facet
    ),
    Glass(
        title = R.string.app_icon_glass,
        previewDrawable = AppIconResources.drawable.it_icon_glass,
        monochromeDrawable = AppIconResources.drawable.it_mono_glass
    ),
    Amber(
        title = R.string.app_icon_amber,
        previewDrawable = AppIconResources.drawable.it_icon_amber,
        monochromeDrawable = AppIconResources.drawable.it_mono_amber
    ),
    Droplets(
        title = R.string.app_icon_droplets,
        previewDrawable = AppIconResources.drawable.it_icon_droplets,
        monochromeDrawable = AppIconResources.drawable.it_mono_droplets
    ),
    Beacon(
        title = R.string.app_icon_beacon,
        previewDrawable = AppIconResources.drawable.it_icon_beacon,
        monochromeDrawable = AppIconResources.drawable.it_mono_beacon
    ),
    Atlas(
        title = R.string.app_icon_atlas,
        previewDrawable = AppIconResources.drawable.it_icon_atlas,
        monochromeDrawable = AppIconResources.drawable.it_mono_atlas
    ),
    Nocturne(
        title = R.string.app_icon_nocturne,
        previewDrawable = AppIconResources.drawable.it_icon_nocturne,
        monochromeDrawable = AppIconResources.drawable.it_mono_nocturne
    ),
    Iris(
        title = R.string.app_icon_iris,
        previewDrawable = AppIconResources.drawable.it_icon_iris,
        monochromeDrawable = AppIconResources.drawable.it_mono_iris
    ),
    Rally(
        title = R.string.app_icon_rally,
        previewDrawable = AppIconResources.drawable.it_icon_rally,
        monochromeDrawable = AppIconResources.drawable.it_mono_rally
    ),
    Oasis(
        title = R.string.app_icon_oasis,
        previewDrawable = AppIconResources.drawable.it_icon_oasis,
        monochromeDrawable = AppIconResources.drawable.it_mono_oasis
    ),
    Terracotta(
        title = R.string.app_icon_terracotta,
        previewDrawable = AppIconResources.drawable.it_icon_terracotta,
        monochromeDrawable = AppIconResources.drawable.it_mono_terracotta
    ),
    Zellige(
        title = R.string.app_icon_zellige,
        previewDrawable = AppIconResources.drawable.it_icon_zellige,
        monochromeDrawable = AppIconResources.drawable.it_mono_zellige
    ),
    Aurora(
        title = R.string.texture_aurora,
        previewDrawable = AppIconResources.drawable.it_icon_aurora,
        monochromeDrawable = AppIconResources.drawable.it_mono_aurora
    ),
    CoralSilk(
        title = R.string.app_icon_coral_silk,
        previewDrawable = AppIconResources.drawable.it_icon_coral_silk,
        monochromeDrawable = AppIconResources.drawable.it_mono_coral_silk
    ),
    Nordic(
        title = R.string.app_icon_nordic,
        previewDrawable = AppIconResources.drawable.it_icon_nordic,
        monochromeDrawable = AppIconResources.drawable.it_mono_nordic
    ),
    Eclipse(
        title = R.string.app_icon_eclipse,
        previewDrawable = AppIconResources.drawable.it_icon_eclipse,
        monochromeDrawable = AppIconResources.drawable.it_mono_eclipse
    ),
    Orion(
        title = R.string.app_icon_orion,
        previewDrawable = AppIconResources.drawable.it_icon_orion,
        monochromeDrawable = AppIconResources.drawable.it_mono_orion
    ),
    Thunder(
        title = R.string.app_icon_thunder,
        previewDrawable = AppIconResources.drawable.it_icon_thunder,
        monochromeDrawable = AppIconResources.drawable.it_mono_thunder
    ),
    Borealis(
        title = R.string.app_icon_borealis,
        previewDrawable = AppIconResources.drawable.it_icon_borealis,
        monochromeDrawable = AppIconResources.drawable.it_mono_borealis
    ),
    Tiger(
        title = R.string.app_icon_tiger,
        previewDrawable = AppIconResources.drawable.it_icon_tiger,
        monochromeDrawable = AppIconResources.drawable.it_mono_tiger
    ),
    Fern(
        title = R.string.app_icon_fern,
        previewDrawable = AppIconResources.drawable.it_icon_fern,
        monochromeDrawable = AppIconResources.drawable.it_mono_fern
    ),
    Sunset(
        title = R.string.code_background_sunset,
        previewDrawable = AppIconResources.drawable.it_icon_sunset,
        monochromeDrawable = AppIconResources.drawable.it_mono_sunset
    ),
    Olympus(
        title = R.string.app_icon_olympus,
        previewDrawable = AppIconResources.drawable.it_icon_olympus,
        monochromeDrawable = AppIconResources.drawable.it_mono_olympus
    ),
    Eruption(
        title = R.string.app_icon_eruption,
        previewDrawable = AppIconResources.drawable.it_icon_eruption,
        monochromeDrawable = AppIconResources.drawable.it_mono_eruption
    ),
    Comet(
        title = R.string.app_icon_comet,
        previewDrawable = AppIconResources.drawable.it_icon_comet,
        monochromeDrawable = AppIconResources.drawable.it_mono_comet
    ),
    Bauhaus(
        title = R.string.app_icon_bauhaus,
        previewDrawable = AppIconResources.drawable.it_icon_bauhaus,
        monochromeDrawable = AppIconResources.drawable.it_mono_bauhaus
    ),
    Torii(
        title = R.string.app_icon_torii,
        previewDrawable = AppIconResources.drawable.it_icon_torii,
        monochromeDrawable = AppIconResources.drawable.it_mono_torii
    ),
    FrostedSteel(
        title = R.string.app_icon_frosted_steel,
        previewDrawable = AppIconResources.drawable.it_icon_frosted_steel,
        monochromeDrawable = AppIconResources.drawable.it_mono_frosted_steel
    ),
    Citrus(
        title = R.string.app_icon_citrus,
        previewDrawable = AppIconResources.drawable.it_icon_citrus,
        monochromeDrawable = AppIconResources.drawable.it_mono_citrus
    ),
    Kiwi(
        title = R.string.app_icon_kiwi,
        previewDrawable = AppIconResources.drawable.it_icon_kiwi,
        monochromeDrawable = AppIconResources.drawable.it_mono_kiwi
    ),
    Gouache(
        title = R.string.app_icon_gouache,
        previewDrawable = AppIconResources.drawable.it_icon_gouache,
        monochromeDrawable = AppIconResources.drawable.it_mono_gouache
    ),
    Cactus(
        title = R.string.fractal_formula_cactus,
        previewDrawable = AppIconResources.drawable.it_icon_cactus,
        monochromeDrawable = AppIconResources.drawable.it_mono_cactus
    ),
    Dusk(
        title = R.string.app_icon_dusk,
        previewDrawable = AppIconResources.drawable.it_icon_dusk,
        monochromeDrawable = AppIconResources.drawable.it_mono_dusk
    ),
    Champagne(
        title = R.string.app_icon_champagne,
        previewDrawable = AppIconResources.drawable.it_icon_champagne,
        monochromeDrawable = AppIconResources.drawable.it_mono_champagne
    ),
    Fold(
        title = R.string.app_icon_fold,
        previewDrawable = AppIconResources.drawable.it_icon_fold,
        monochromeDrawable = AppIconResources.drawable.it_mono_fold
    ),
    Lagoon(
        title = R.string.app_icon_lagoon,
        previewDrawable = AppIconResources.drawable.it_icon_lagoon,
        monochromeDrawable = AppIconResources.drawable.it_mono_lagoon
    ),
    Pop(
        title = R.string.app_icon_pop,
        previewDrawable = AppIconResources.drawable.it_icon_pop,
        monochromeDrawable = AppIconResources.drawable.it_mono_pop
    ),
    Sunflower(
        title = R.string.app_icon_sunflower,
        previewDrawable = AppIconResources.drawable.it_icon_sunflower,
        monochromeDrawable = AppIconResources.drawable.it_mono_sunflower
    ),
    Groove(
        title = R.string.app_icon_groove,
        previewDrawable = AppIconResources.drawable.it_icon_groove,
        monochromeDrawable = AppIconResources.drawable.it_mono_groove
    ),
    Santorini(
        title = R.string.app_icon_santorini,
        previewDrawable = AppIconResources.drawable.it_icon_santorini,
        monochromeDrawable = AppIconResources.drawable.it_mono_santorini
    ),
    SageMarble(
        title = R.string.app_icon_sage_marble,
        previewDrawable = AppIconResources.drawable.it_icon_sage_marble,
        monochromeDrawable = AppIconResources.drawable.it_mono_sage_marble
    ),
    Argyle(
        title = R.string.app_icon_argyle,
        previewDrawable = AppIconResources.drawable.it_icon_argyle,
        monochromeDrawable = AppIconResources.drawable.it_mono_argyle
    ),
    FrostViolet(
        title = R.string.app_icon_frost_violet,
        previewDrawable = AppIconResources.drawable.it_icon_frost_violet,
        monochromeDrawable = AppIconResources.drawable.it_mono_frost_violet
    ),
    Sakura(
        title = R.string.app_icon_sakura,
        previewDrawable = AppIconResources.drawable.it_icon_sakura,
        monochromeDrawable = AppIconResources.drawable.it_mono_sakura
    ),
    Lunation(
        title = R.string.app_icon_lunation,
        previewDrawable = AppIconResources.drawable.it_icon_lunation,
        monochromeDrawable = AppIconResources.drawable.it_mono_lunation
    ),
    Balloons(
        title = R.string.app_icon_balloons,
        previewDrawable = AppIconResources.drawable.it_icon_balloons,
        monochromeDrawable = AppIconResources.drawable.it_mono_balloons
    ),
    Marigold(
        title = R.string.app_icon_marigold,
        previewDrawable = AppIconResources.drawable.it_icon_marigold,
        monochromeDrawable = AppIconResources.drawable.it_mono_marigold
    ),
    Pearl(
        title = R.string.app_icon_pearl,
        previewDrawable = AppIconResources.drawable.it_icon_pearl,
        monochromeDrawable = AppIconResources.drawable.it_mono_pearl
    ),
    RoseQuartz(
        title = R.string.app_icon_rose_quartz,
        previewDrawable = AppIconResources.drawable.it_icon_rose_quartz,
        monochromeDrawable = AppIconResources.drawable.it_mono_rose_quartz
    ),
    Slate(
        title = R.string.app_icon_slate,
        previewDrawable = AppIconResources.drawable.it_icon_slate,
        monochromeDrawable = AppIconResources.drawable.it_mono_slate
    ),
    Zephyr(
        title = R.string.app_icon_zephyr,
        previewDrawable = AppIconResources.drawable.it_icon_zephyr,
        monochromeDrawable = AppIconResources.drawable.it_mono_zephyr
    ),
    Breaker(
        title = R.string.app_icon_breaker,
        previewDrawable = AppIconResources.drawable.it_icon_breaker,
        monochromeDrawable = AppIconResources.drawable.it_mono_breaker
    ),
    Honey(
        title = R.string.app_icon_honey,
        previewDrawable = AppIconResources.drawable.it_icon_honey,
        monochromeDrawable = AppIconResources.drawable.it_mono_honey
    ),
    Fastball(
        title = R.string.app_icon_fastball,
        previewDrawable = AppIconResources.drawable.it_icon_fastball,
        monochromeDrawable = AppIconResources.drawable.it_mono_fastball
    ),
    Vintage(
        title = R.string.vintage,
        previewDrawable = AppIconResources.drawable.it_icon_vintage,
        monochromeDrawable = AppIconResources.drawable.it_mono_vintage
    ),
    SoftRelief(
        title = R.string.app_icon_soft_relief,
        previewDrawable = AppIconResources.drawable.it_icon_soft_relief,
        monochromeDrawable = AppIconResources.drawable.it_mono_soft_relief
    ),
    Nami(
        title = R.string.app_icon_nami,
        previewDrawable = AppIconResources.drawable.it_icon_nami,
        monochromeDrawable = AppIconResources.drawable.it_mono_nami
    ),
    Chartreuse(
        title = R.string.app_icon_chartreuse,
        previewDrawable = AppIconResources.drawable.it_icon_chartreuse,
        monochromeDrawable = AppIconResources.drawable.it_mono_chartreuse
    ),
    Airmail(
        title = R.string.app_icon_airmail,
        previewDrawable = AppIconResources.drawable.it_icon_airmail,
        monochromeDrawable = AppIconResources.drawable.it_mono_airmail
    ),
    Saturn(
        title = R.string.app_icon_saturn,
        previewDrawable = AppIconResources.drawable.it_icon_saturn,
        monochromeDrawable = AppIconResources.drawable.it_mono_saturn
    ),
    Parchment(
        title = R.string.app_icon_parchment,
        previewDrawable = AppIconResources.drawable.it_icon_parchment,
        monochromeDrawable = AppIconResources.drawable.it_mono_parchment
    ),
    Porcelain(
        title = R.string.app_icon_porcelain,
        previewDrawable = AppIconResources.drawable.it_icon_porcelain
    ),
    Monochrome(
        title = R.string.monochrome,
        previewDrawable = AppIconResources.drawable.it_icon_monochrome
    ),
    Chromatic(
        title = R.string.app_icon_chromatic,
        previewDrawable = AppIconResources.drawable.it_icon_chromatic
    );

    companion object {
        fun fromName(name: String?): AppIcon? = entries.find {
            it.name == name
        }
    }
}