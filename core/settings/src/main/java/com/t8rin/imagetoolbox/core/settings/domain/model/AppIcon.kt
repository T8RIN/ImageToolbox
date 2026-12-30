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
        previewDrawable = AppIconResources.drawable.it_icon_amoled,
        monochromeDrawable = AppIconResources.drawable.it_mono_amoled
    ),
    BlackMarble(
        title = R.string.app_icon_black_marble,
        previewDrawable = AppIconResources.drawable.it_icon_black_marble,
        monochromeDrawable = AppIconResources.drawable.it_mono_black_marble
    ),
    Obsidian(
        title = R.string.app_icon_obsidian,
        previewDrawable = AppIconResources.drawable.it_icon_obsidian,
        monochromeDrawable = AppIconResources.drawable.it_mono_obsidian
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
        previewDrawable = AppIconResources.drawable.it_icon_neon,
        monochromeDrawable = AppIconResources.drawable.it_mono_neon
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
    Spiderweb(
        title = R.string.app_icon_spiderweb,
        previewDrawable = AppIconResources.drawable.it_icon_spiderweb,
        monochromeDrawable = AppIconResources.drawable.it_mono_spiderweb
    ),
    Prism(
        title = R.string.app_icon_prism,
        previewDrawable = AppIconResources.drawable.it_icon_prism,
        monochromeDrawable = AppIconResources.drawable.it_mono_prism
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
    Wolf(
        title = R.string.app_icon_wolf,
        previewDrawable = AppIconResources.drawable.it_icon_wolf,
        monochromeDrawable = AppIconResources.drawable.it_mono_wolf
    ),
    Panther(
        title = R.string.app_icon_panther,
        previewDrawable = AppIconResources.drawable.it_icon_panther,
        monochromeDrawable = AppIconResources.drawable.it_mono_panther
    ),
    Skyline(
        title = R.string.app_icon_skyline,
        previewDrawable = AppIconResources.drawable.it_icon_skyline,
        monochromeDrawable = AppIconResources.drawable.it_mono_skyline
    ),
    Gilded(
        title = R.string.app_icon_gilded,
        previewDrawable = AppIconResources.drawable.it_icon_gilded,
        monochromeDrawable = AppIconResources.drawable.it_mono_gilded
    ),
    Bat(
        title = R.string.app_icon_bat,
        previewDrawable = AppIconResources.drawable.it_icon_bat,
        monochromeDrawable = AppIconResources.drawable.it_mono_bat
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
    Cathedral(
        title = R.string.app_icon_cathedral,
        previewDrawable = AppIconResources.drawable.it_icon_cathedral,
        monochromeDrawable = AppIconResources.drawable.it_mono_cathedral
    ),
    Gondola(
        title = R.string.app_icon_gondola,
        previewDrawable = AppIconResources.drawable.it_icon_gondola,
        monochromeDrawable = AppIconResources.drawable.it_mono_gondola
    ),
    Subway(
        title = R.string.app_icon_subway,
        previewDrawable = AppIconResources.drawable.it_icon_subway,
        monochromeDrawable = AppIconResources.drawable.it_mono_subway
    ),
    Spellbook(
        title = R.string.app_icon_spellbook,
        previewDrawable = AppIconResources.drawable.it_icon_spellbook,
        monochromeDrawable = AppIconResources.drawable.it_mono_spellbook
    ),
    Observatory(
        title = R.string.app_icon_observatory,
        previewDrawable = AppIconResources.drawable.it_icon_observatory,
        monochromeDrawable = AppIconResources.drawable.it_mono_observatory
    ),
    Malachite(
        title = R.string.texture_malachite,
        previewDrawable = AppIconResources.drawable.it_icon_malachite,
        monochromeDrawable = AppIconResources.drawable.it_mono_malachite
    ),
    Thorns(
        title = R.string.app_icon_thorns,
        previewDrawable = AppIconResources.drawable.it_icon_thorns,
        monochromeDrawable = AppIconResources.drawable.it_mono_thorns
    ),
    Manta(
        title = R.string.app_icon_manta,
        previewDrawable = AppIconResources.drawable.it_icon_manta,
        monochromeDrawable = AppIconResources.drawable.it_mono_manta
    ),
    Mushrooms(
        title = R.string.app_icon_mushrooms,
        previewDrawable = AppIconResources.drawable.it_icon_mushrooms,
        monochromeDrawable = AppIconResources.drawable.it_mono_mushrooms
    ),
    Rocket(
        title = R.string.fractal_palette_rocket,
        previewDrawable = AppIconResources.drawable.it_icon_rocket,
        monochromeDrawable = AppIconResources.drawable.it_mono_rocket
    ),
    Portal(
        title = R.string.app_icon_portal,
        previewDrawable = AppIconResources.drawable.it_icon_portal,
        monochromeDrawable = AppIconResources.drawable.it_mono_portal
    ),
    MimicChest(
        title = R.string.app_icon_mimic_chest,
        previewDrawable = AppIconResources.drawable.it_icon_mimic_chest,
        monochromeDrawable = AppIconResources.drawable.it_mono_mimic_chest
    ),
    Carnival(
        title = R.string.app_icon_carnival,
        previewDrawable = AppIconResources.drawable.it_icon_carnival,
        monochromeDrawable = AppIconResources.drawable.it_mono_carnival
    ),
    ExtraLife(
        title = R.string.app_icon_extra_life,
        previewDrawable = AppIconResources.drawable.it_icon_extra_life,
        monochromeDrawable = AppIconResources.drawable.it_mono_extra_life
    ),
    Pulsar(
        title = R.string.app_icon_pulsar,
        previewDrawable = AppIconResources.drawable.it_icon_pulsar,
        monochromeDrawable = AppIconResources.drawable.it_mono_pulsar
    ),
    Ghost(
        title = R.string.fractal_palette_ghost,
        previewDrawable = AppIconResources.drawable.it_icon_ghost,
        monochromeDrawable = AppIconResources.drawable.it_mono_ghost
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
    Zipper(
        title = R.string.collage_transition_zipper,
        previewDrawable = AppIconResources.drawable.it_icon_zipper,
        monochromeDrawable = AppIconResources.drawable.it_mono_zipper
    ),
    Piano(
        title = R.string.app_icon_piano,
        previewDrawable = AppIconResources.drawable.it_icon_piano,
        monochromeDrawable = AppIconResources.drawable.it_mono_piano
    ),
    Fuchsia(
        title = R.string.app_icon_fuchsia,
        previewDrawable = AppIconResources.drawable.it_icon_fuchsia,
        monochromeDrawable = AppIconResources.drawable.it_mono_fuchsia
    ),
    SolarFlare(
        title = R.string.code_background_solar_flare,
        previewDrawable = AppIconResources.drawable.it_icon_solar_flare,
        monochromeDrawable = AppIconResources.drawable.it_mono_solar_flare
    ),
    Harbor(
        title = R.string.app_icon_harbor,
        previewDrawable = AppIconResources.drawable.it_icon_harbor,
        monochromeDrawable = AppIconResources.drawable.it_mono_harbor
    ),
    BattleAxe(
        title = R.string.app_icon_battle_axe,
        previewDrawable = AppIconResources.drawable.it_icon_battle_axe,
        monochromeDrawable = AppIconResources.drawable.it_mono_battle_axe
    ),
    Shield(
        title = R.string.app_icon_shield,
        previewDrawable = AppIconResources.drawable.it_icon_shield,
        monochromeDrawable = AppIconResources.drawable.it_mono_shield
    ),
    Meteorites(
        title = R.string.app_icon_meteorites,
        previewDrawable = AppIconResources.drawable.it_icon_meteorites,
        monochromeDrawable = AppIconResources.drawable.it_mono_meteorites
    ),
    Fireflies(
        title = R.string.app_icon_fireflies,
        previewDrawable = AppIconResources.drawable.it_icon_fireflies,
        monochromeDrawable = AppIconResources.drawable.it_mono_fireflies
    ),
    Spectrum(
        title = R.string.texture_spectrum,
        previewDrawable = AppIconResources.drawable.it_icon_spectrum,
        monochromeDrawable = AppIconResources.drawable.it_mono_spectrum
    ),
    Scorpion(
        title = R.string.app_icon_scorpion,
        previewDrawable = AppIconResources.drawable.it_icon_scorpion,
        monochromeDrawable = AppIconResources.drawable.it_mono_scorpion
    ),
    Owl(
        title = R.string.app_icon_owl,
        previewDrawable = AppIconResources.drawable.it_icon_owl,
        monochromeDrawable = AppIconResources.drawable.it_mono_owl
    ),
    SpaceBattle(
        title = R.string.app_icon_space_battle,
        previewDrawable = AppIconResources.drawable.it_icon_space_battle,
        monochromeDrawable = AppIconResources.drawable.it_mono_space_battle
    ),
    Lanterns(
        title = R.string.app_icon_lanterns,
        previewDrawable = AppIconResources.drawable.it_icon_lanterns,
        monochromeDrawable = AppIconResources.drawable.it_mono_lanterns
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
    Interstellar(
        title = R.string.app_icon_interstellar,
        previewDrawable = AppIconResources.drawable.it_icon_interstellar,
        monochromeDrawable = AppIconResources.drawable.it_mono_interstellar
    ),
    Coins(
        title = R.string.app_icon_coins,
        previewDrawable = AppIconResources.drawable.it_icon_coins,
        monochromeDrawable = AppIconResources.drawable.it_mono_coins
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
    Quasar(
        title = R.string.app_icon_quasar,
        previewDrawable = AppIconResources.drawable.it_icon_quasar,
        monochromeDrawable = AppIconResources.drawable.it_mono_quasar
    ),
    Vortex(
        title = R.string.app_icon_vortex,
        previewDrawable = AppIconResources.drawable.it_icon_vortex,
        monochromeDrawable = AppIconResources.drawable.it_mono_vortex
    ),
    Raven(
        title = R.string.app_icon_raven,
        previewDrawable = AppIconResources.drawable.it_icon_raven,
        monochromeDrawable = AppIconResources.drawable.it_mono_raven
    ),
    Blueprint(
        title = R.string.app_icon_blueprint,
        previewDrawable = AppIconResources.drawable.it_icon_blueprint,
        monochromeDrawable = AppIconResources.drawable.it_mono_blueprint
    ),
    Elixir(
        title = R.string.app_icon_elixir,
        previewDrawable = AppIconResources.drawable.it_icon_elixir,
        monochromeDrawable = AppIconResources.drawable.it_mono_elixir
    ),
    Metro(
        title = R.string.app_icon_metro,
        previewDrawable = AppIconResources.drawable.it_icon_metro,
        monochromeDrawable = AppIconResources.drawable.it_mono_metro
    ),
    FilmProjector(
        title = R.string.app_icon_film_projector,
        previewDrawable = AppIconResources.drawable.it_icon_film_projector,
        monochromeDrawable = AppIconResources.drawable.it_mono_film_projector
    ),
    Clockwork(
        title = R.string.app_icon_clockwork,
        previewDrawable = AppIconResources.drawable.it_icon_clockwork,
        monochromeDrawable = AppIconResources.drawable.it_mono_clockwork
    ),
    Fireworks(
        title = R.string.fireworks,
        previewDrawable = AppIconResources.drawable.it_icon_fireworks,
        monochromeDrawable = AppIconResources.drawable.it_mono_fireworks
    ),
    Satellite(
        title = R.string.app_icon_satellite,
        previewDrawable = AppIconResources.drawable.it_icon_satellite,
        monochromeDrawable = AppIconResources.drawable.it_mono_satellite
    ),
    Whale(
        title = R.string.app_icon_whale,
        previewDrawable = AppIconResources.drawable.it_icon_whale,
        monochromeDrawable = AppIconResources.drawable.it_mono_whale
    ),
    Mana(
        title = R.string.app_icon_mana,
        previewDrawable = AppIconResources.drawable.it_icon_mana,
        monochromeDrawable = AppIconResources.drawable.it_mono_mana
    ),
    Arcade(
        title = R.string.app_icon_arcade,
        previewDrawable = AppIconResources.drawable.it_icon_arcade,
        monochromeDrawable = AppIconResources.drawable.it_mono_arcade
    ),
    Spaceship(
        title = R.string.app_icon_spaceship,
        previewDrawable = AppIconResources.drawable.it_icon_spaceship,
        monochromeDrawable = AppIconResources.drawable.it_mono_spaceship
    ),
    CrystalMine(
        title = R.string.app_icon_crystal_mine,
        previewDrawable = AppIconResources.drawable.it_icon_crystal_mine,
        monochromeDrawable = AppIconResources.drawable.it_mono_crystal_mine
    ),
    Rain(
        title = R.string.rain,
        previewDrawable = AppIconResources.drawable.it_icon_rain,
        monochromeDrawable = AppIconResources.drawable.it_mono_rain
    ),
    Fox(
        title = R.string.app_icon_fox,
        previewDrawable = AppIconResources.drawable.it_icon_fox,
        monochromeDrawable = AppIconResources.drawable.it_mono_fox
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
    WaterfallGrotto(
        title = R.string.app_icon_waterfall_grotto,
        previewDrawable = AppIconResources.drawable.it_icon_waterfall_grotto,
        monochromeDrawable = AppIconResources.drawable.it_mono_waterfall_grotto
    ),
    Tidal(
        title = R.string.app_icon_tidal,
        previewDrawable = AppIconResources.drawable.it_icon_tidal,
        monochromeDrawable = AppIconResources.drawable.it_mono_tidal
    ),
    Phoenix(
        title = R.string.fractal_formula_phoenix,
        previewDrawable = AppIconResources.drawable.it_icon_phoenix,
        monochromeDrawable = AppIconResources.drawable.it_mono_phoenix
    ),
    StarGate(
        title = R.string.app_icon_star_gate,
        previewDrawable = AppIconResources.drawable.it_icon_star_gate,
        monochromeDrawable = AppIconResources.drawable.it_mono_star_gate
    ),
    Lynx(
        title = R.string.app_icon_lynx,
        previewDrawable = AppIconResources.drawable.it_icon_lynx,
        monochromeDrawable = AppIconResources.drawable.it_mono_lynx
    ),
    Cobra(
        title = R.string.app_icon_cobra,
        previewDrawable = AppIconResources.drawable.it_icon_cobra,
        monochromeDrawable = AppIconResources.drawable.it_mono_cobra
    ),
    Orca(
        title = R.string.app_icon_orca,
        previewDrawable = AppIconResources.drawable.it_icon_orca,
        monochromeDrawable = AppIconResources.drawable.it_mono_orca
    ),
    ThornRose(
        title = R.string.app_icon_thorn_rose,
        previewDrawable = AppIconResources.drawable.it_icon_thorn_rose,
        monochromeDrawable = AppIconResources.drawable.it_mono_thorn_rose
    ),
    Kraken(
        title = R.string.app_icon_kraken,
        previewDrawable = AppIconResources.drawable.it_icon_kraken,
        monochromeDrawable = AppIconResources.drawable.it_mono_kraken
    ),
    Stag(
        title = R.string.app_icon_stag,
        previewDrawable = AppIconResources.drawable.it_icon_stag,
        monochromeDrawable = AppIconResources.drawable.it_mono_stag
    ),
    SpaceStation(
        title = R.string.app_icon_space_station,
        previewDrawable = AppIconResources.drawable.it_icon_space_station,
        monochromeDrawable = AppIconResources.drawable.it_mono_space_station
    ),
    Bison(
        title = R.string.app_icon_bison,
        previewDrawable = AppIconResources.drawable.it_icon_bison,
        monochromeDrawable = AppIconResources.drawable.it_mono_bison
    ),
    Blackthorn(
        title = R.string.app_icon_blackthorn,
        previewDrawable = AppIconResources.drawable.it_icon_blackthorn,
        monochromeDrawable = AppIconResources.drawable.it_mono_blackthorn
    ),
    Badger(
        title = R.string.app_icon_badger,
        previewDrawable = AppIconResources.drawable.it_icon_badger,
        monochromeDrawable = AppIconResources.drawable.it_mono_badger
    ),
    Heron(
        title = R.string.app_icon_heron,
        previewDrawable = AppIconResources.drawable.it_icon_heron,
        monochromeDrawable = AppIconResources.drawable.it_mono_heron
    ),
    Salamander(
        title = R.string.app_icon_salamander,
        previewDrawable = AppIconResources.drawable.it_icon_salamander,
        monochromeDrawable = AppIconResources.drawable.it_mono_salamander
    ),
    Rotunda(
        title = R.string.app_icon_rotunda,
        previewDrawable = AppIconResources.drawable.it_icon_rotunda,
        monochromeDrawable = AppIconResources.drawable.it_mono_rotunda
    ),
    Nautilus(
        title = R.string.app_icon_nautilus,
        previewDrawable = AppIconResources.drawable.it_icon_nautilus,
        monochromeDrawable = AppIconResources.drawable.it_mono_nautilus
    ),
    Unicorn(
        title = R.string.app_icon_unicorn,
        previewDrawable = AppIconResources.drawable.it_icon_unicorn,
        monochromeDrawable = AppIconResources.drawable.it_mono_unicorn
    ),
    Spire(
        title = R.string.app_icon_spire,
        previewDrawable = AppIconResources.drawable.it_icon_spire,
        monochromeDrawable = AppIconResources.drawable.it_mono_spire
    ),
    Chandelier(
        title = R.string.app_icon_chandelier,
        previewDrawable = AppIconResources.drawable.it_icon_chandelier,
        monochromeDrawable = AppIconResources.drawable.it_mono_chandelier
    ),
    Saxophone(
        title = R.string.app_icon_saxophone,
        previewDrawable = AppIconResources.drawable.it_icon_saxophone,
        monochromeDrawable = AppIconResources.drawable.it_mono_saxophone
    ),
    Crown(
        title = R.string.app_icon_crown,
        previewDrawable = AppIconResources.drawable.it_icon_crown,
        monochromeDrawable = AppIconResources.drawable.it_mono_crown
    ),
    Keyhole(
        title = R.string.app_icon_keyhole,
        previewDrawable = AppIconResources.drawable.it_icon_keyhole,
        monochromeDrawable = AppIconResources.drawable.it_mono_keyhole
    ),
    BlackForest(
        title = R.string.app_icon_black_forest,
        previewDrawable = AppIconResources.drawable.it_icon_black_forest,
        monochromeDrawable = AppIconResources.drawable.it_mono_black_forest
    ),
    Airship(
        title = R.string.app_icon_airship,
        previewDrawable = AppIconResources.drawable.it_icon_airship,
        monochromeDrawable = AppIconResources.drawable.it_mono_airship
    ),
    Cow(
        title = R.string.app_icon_cow,
        previewDrawable = AppIconResources.drawable.it_icon_cow,
        monochromeDrawable = AppIconResources.drawable.it_mono_cow
    ),
    CyberCity(
        title = R.string.app_icon_cyber_city,
        previewDrawable = AppIconResources.drawable.it_icon_cyber_city,
        monochromeDrawable = AppIconResources.drawable.it_mono_cyber_city
    ),
    LavaLake(
        title = R.string.app_icon_lava_lake,
        previewDrawable = AppIconResources.drawable.it_icon_lava_lake,
        monochromeDrawable = AppIconResources.drawable.it_mono_lava_lake
    ),
    Pharaoh(
        title = R.string.app_icon_pharaoh,
        previewDrawable = AppIconResources.drawable.it_icon_pharaoh,
        monochromeDrawable = AppIconResources.drawable.it_mono_pharaoh
    ),
    Gramophone(
        title = R.string.app_icon_gramophone,
        previewDrawable = AppIconResources.drawable.it_icon_gramophone,
        monochromeDrawable = AppIconResources.drawable.it_mono_gramophone
    ),
    PocketWatch(
        title = R.string.app_icon_pocket_watch,
        previewDrawable = AppIconResources.drawable.it_icon_pocket_watch,
        monochromeDrawable = AppIconResources.drawable.it_mono_pocket_watch
    ),
    Masquerade(
        title = R.string.app_icon_masquerade,
        previewDrawable = AppIconResources.drawable.it_icon_masquerade,
        monochromeDrawable = AppIconResources.drawable.it_mono_masquerade
    ),
    PipeOrgan(
        title = R.string.app_icon_pipe_organ,
        previewDrawable = AppIconResources.drawable.it_icon_pipe_organ,
        monochromeDrawable = AppIconResources.drawable.it_mono_pipe_organ
    ),
    SuspensionBridge(
        title = R.string.app_icon_suspension_bridge,
        previewDrawable = AppIconResources.drawable.it_icon_suspension_bridge,
        monochromeDrawable = AppIconResources.drawable.it_mono_suspension_bridge
    ),
    Bowling(
        title = R.string.app_icon_bowling,
        previewDrawable = AppIconResources.drawable.it_icon_bowling,
        monochromeDrawable = AppIconResources.drawable.it_mono_bowling
    ),
    Skateboard(
        title = R.string.app_icon_skateboard,
        previewDrawable = AppIconResources.drawable.it_icon_skateboard,
        monochromeDrawable = AppIconResources.drawable.it_mono_skateboard
    ),
    Robot(
        title = R.string.app_icon_robot,
        previewDrawable = AppIconResources.drawable.it_icon_robot,
        monochromeDrawable = AppIconResources.drawable.it_mono_robot
    ),
    Spanner(
        title = R.string.app_icon_spanner,
        previewDrawable = AppIconResources.drawable.it_icon_spanner,
        monochromeDrawable = AppIconResources.drawable.it_mono_spanner
    ),
    Dungeon(
        title = R.string.app_icon_dungeon,
        previewDrawable = AppIconResources.drawable.it_icon_dungeon,
        monochromeDrawable = AppIconResources.drawable.it_mono_dungeon
    ),
    Racing(
        title = R.string.app_icon_racing,
        previewDrawable = AppIconResources.drawable.it_icon_racing,
        monochromeDrawable = AppIconResources.drawable.it_mono_racing
    ),
    GiantSquid(
        title = R.string.app_icon_giant_squid,
        previewDrawable = AppIconResources.drawable.it_icon_giant_squid,
        monochromeDrawable = AppIconResources.drawable.it_mono_giant_squid
    ),
    Joystick(
        title = R.string.app_icon_joystick,
        previewDrawable = AppIconResources.drawable.it_icon_joystick,
        monochromeDrawable = AppIconResources.drawable.it_mono_joystick
    ),
    Diving(
        title = R.string.app_icon_diving,
        previewDrawable = AppIconResources.drawable.it_icon_diving,
        monochromeDrawable = AppIconResources.drawable.it_mono_diving
    ),
    Storybook(
        title = R.string.app_icon_storybook,
        previewDrawable = AppIconResources.drawable.it_icon_storybook,
        monochromeDrawable = AppIconResources.drawable.it_mono_storybook
    ),
    Barbell(
        title = R.string.app_icon_barbell,
        previewDrawable = AppIconResources.drawable.it_icon_barbell,
        monochromeDrawable = AppIconResources.drawable.it_mono_barbell
    ),
    Pretzel(
        title = R.string.app_icon_pretzel,
        previewDrawable = AppIconResources.drawable.it_icon_pretzel,
        monochromeDrawable = AppIconResources.drawable.it_mono_pretzel
    ),
    WalkieTalkie(
        title = R.string.app_icon_walkie_talkie,
        previewDrawable = AppIconResources.drawable.it_icon_walkie_talkie,
        monochromeDrawable = AppIconResources.drawable.it_mono_walkie_talkie
    ),
    Boomerang(
        title = R.string.boomerang,
        previewDrawable = AppIconResources.drawable.it_icon_boomerang,
        monochromeDrawable = AppIconResources.drawable.it_mono_boomerang
    ),
    Darts(
        title = R.string.app_icon_darts,
        previewDrawable = AppIconResources.drawable.it_icon_darts,
        monochromeDrawable = AppIconResources.drawable.it_mono_darts
    ),
    Dumplings(
        title = R.string.app_icon_dumplings,
        previewDrawable = AppIconResources.drawable.it_icon_dumplings,
        monochromeDrawable = AppIconResources.drawable.it_mono_dumplings
    ),
    Locomotive(
        title = R.string.app_icon_locomotive,
        previewDrawable = AppIconResources.drawable.it_icon_locomotive,
        monochromeDrawable = AppIconResources.drawable.it_mono_locomotive
    ),
    Matchbox(
        title = R.string.app_icon_matchbox,
        previewDrawable = AppIconResources.drawable.it_icon_matchbox,
        monochromeDrawable = AppIconResources.drawable.it_mono_matchbox
    ),
    Geode(
        title = R.string.app_icon_geode,
        previewDrawable = AppIconResources.drawable.it_icon_geode,
        monochromeDrawable = AppIconResources.drawable.it_mono_geode
    ),
    WildWest(
        title = R.string.app_icon_wild_west,
        previewDrawable = AppIconResources.drawable.it_icon_wild_west,
        monochromeDrawable = AppIconResources.drawable.it_mono_wild_west
    ),
    DragonEye(
        title = R.string.app_icon_dragon_eye,
        previewDrawable = AppIconResources.drawable.it_icon_dragon_eye,
        monochromeDrawable = AppIconResources.drawable.it_mono_dragon_eye
    ),
    Excalibur(
        title = R.string.app_icon_excalibur,
        previewDrawable = AppIconResources.drawable.it_icon_excalibur,
        monochromeDrawable = AppIconResources.drawable.it_mono_excalibur
    ),
    StainedGlass(
        title = R.string.texture_stained_glass,
        previewDrawable = AppIconResources.drawable.it_icon_stained_glass,
        monochromeDrawable = AppIconResources.drawable.it_mono_stained_glass
    ),
    Magician(
        title = R.string.app_icon_magician,
        previewDrawable = AppIconResources.drawable.it_icon_magician,
        monochromeDrawable = AppIconResources.drawable.it_mono_magician
    ),
    Caldera(
        title = R.string.app_icon_caldera,
        previewDrawable = AppIconResources.drawable.it_icon_caldera,
        monochromeDrawable = AppIconResources.drawable.it_mono_caldera
    ),
    PeacockFeather(
        title = R.string.texture_peacock_feather,
        previewDrawable = AppIconResources.drawable.it_icon_peacock_feather,
        monochromeDrawable = AppIconResources.drawable.it_mono_peacock_feather
    ),
    Knight(
        title = R.string.app_icon_knight,
        previewDrawable = AppIconResources.drawable.it_icon_knight,
        monochromeDrawable = AppIconResources.drawable.it_mono_knight
    ),
    Synthwave(
        title = R.string.code_background_synthwave,
        previewDrawable = AppIconResources.drawable.it_icon_synthwave,
        monochromeDrawable = AppIconResources.drawable.it_mono_synthwave
    ),
    Jade(
        title = R.string.app_icon_jade,
        previewDrawable = AppIconResources.drawable.it_icon_jade,
        monochromeDrawable = AppIconResources.drawable.it_mono_jade
    ),
    CrystalBall(
        title = R.string.app_icon_crystal_ball,
        previewDrawable = AppIconResources.drawable.it_icon_crystal_ball,
        monochromeDrawable = AppIconResources.drawable.it_mono_crystal_ball
    ),
    LochNess(
        title = R.string.app_icon_loch_ness,
        previewDrawable = AppIconResources.drawable.it_icon_loch_ness,
        monochromeDrawable = AppIconResources.drawable.it_mono_loch_ness
    ),
    BlackHole(
        title = R.string.app_icon_black_hole,
        previewDrawable = AppIconResources.drawable.it_icon_black_hole,
        monochromeDrawable = AppIconResources.drawable.it_mono_black_hole
    ),
    FlyingCarpet(
        title = R.string.app_icon_flying_carpet,
        previewDrawable = AppIconResources.drawable.it_icon_flying_carpet,
        monochromeDrawable = AppIconResources.drawable.it_mono_flying_carpet
    ),
    Campsite(
        title = R.string.app_icon_campsite,
        previewDrawable = AppIconResources.drawable.it_icon_campsite,
        monochromeDrawable = AppIconResources.drawable.it_mono_campsite
    ),
    Dragonfly(
        title = R.string.app_icon_dragonfly,
        previewDrawable = AppIconResources.drawable.it_icon_dragonfly,
        monochromeDrawable = AppIconResources.drawable.it_mono_dragonfly
    ),
    DeepSea(
        title = R.string.app_icon_deep_sea,
        previewDrawable = AppIconResources.drawable.it_icon_deep_sea,
        monochromeDrawable = AppIconResources.drawable.it_mono_deep_sea
    ),
    Sprocket(
        title = R.string.app_icon_sprocket,
        previewDrawable = AppIconResources.drawable.it_icon_sprocket,
        monochromeDrawable = AppIconResources.drawable.it_mono_sprocket
    ),
    Scarab(
        title = R.string.app_icon_scarab,
        previewDrawable = AppIconResources.drawable.it_icon_scarab,
        monochromeDrawable = AppIconResources.drawable.it_mono_scarab
    ),
    Radar(
        title = R.string.app_icon_radar,
        previewDrawable = AppIconResources.drawable.it_icon_radar,
        monochromeDrawable = AppIconResources.drawable.it_mono_radar
    ),
    Octopus(
        title = R.string.app_icon_octopus,
        previewDrawable = AppIconResources.drawable.it_icon_octopus,
        monochromeDrawable = AppIconResources.drawable.it_mono_octopus
    ),
    Facet(
        title = R.string.app_icon_facet,
        previewDrawable = AppIconResources.drawable.it_icon_facet,
        monochromeDrawable = AppIconResources.drawable.it_mono_facet
    ),
    Fries(
        title = R.string.app_icon_fries,
        previewDrawable = AppIconResources.drawable.it_icon_fries,
        monochromeDrawable = AppIconResources.drawable.it_mono_fries
    ),
    Pyramid(
        title = R.string.app_icon_pyramid,
        previewDrawable = AppIconResources.drawable.it_icon_pyramid,
        monochromeDrawable = AppIconResources.drawable.it_mono_pyramid
    ),
    Crossroads(
        title = R.string.app_icon_crossroads,
        previewDrawable = AppIconResources.drawable.it_icon_crossroads,
        monochromeDrawable = AppIconResources.drawable.it_mono_crossroads
    ),
    SpermWhale(
        title = R.string.app_icon_sperm_whale,
        previewDrawable = AppIconResources.drawable.it_icon_sperm_whale,
        monochromeDrawable = AppIconResources.drawable.it_mono_sperm_whale
    ),
    Elephant(
        title = R.string.app_icon_elephant,
        previewDrawable = AppIconResources.drawable.it_icon_elephant,
        monochromeDrawable = AppIconResources.drawable.it_mono_elephant
    ),
    Glass(
        title = R.string.app_icon_glass,
        previewDrawable = AppIconResources.drawable.it_icon_glass,
        monochromeDrawable = AppIconResources.drawable.it_mono_glass
    ),
    Droplets(
        title = R.string.app_icon_droplets,
        previewDrawable = AppIconResources.drawable.it_icon_droplets,
        monochromeDrawable = AppIconResources.drawable.it_mono_droplets
    ),
    FlyingButtress(
        title = R.string.app_icon_flying_buttress,
        previewDrawable = AppIconResources.drawable.it_icon_flying_buttress,
        monochromeDrawable = AppIconResources.drawable.it_mono_flying_buttress
    ),
    GoldenKey(
        title = R.string.app_icon_golden_key,
        previewDrawable = AppIconResources.drawable.it_icon_golden_key,
        monochromeDrawable = AppIconResources.drawable.it_mono_golden_key
    ),
    Butterfly(
        title = R.string.app_icon_butterfly,
        previewDrawable = AppIconResources.drawable.it_icon_butterfly,
        monochromeDrawable = AppIconResources.drawable.it_mono_butterfly
    ),
    Pagoda(
        title = R.string.app_icon_pagoda,
        previewDrawable = AppIconResources.drawable.it_icon_pagoda,
        monochromeDrawable = AppIconResources.drawable.it_mono_pagoda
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
    Jellyfish(
        title = R.string.texture_jellyfish,
        previewDrawable = AppIconResources.drawable.it_icon_jellyfish,
        monochromeDrawable = AppIconResources.drawable.it_mono_jellyfish
    ),
    Peaks(
        title = R.string.app_icon_peaks,
        previewDrawable = AppIconResources.drawable.it_icon_peaks,
        monochromeDrawable = AppIconResources.drawable.it_mono_peaks
    ),
    StagBeetle(
        title = R.string.app_icon_stag_beetle,
        previewDrawable = AppIconResources.drawable.it_icon_stag_beetle,
        monochromeDrawable = AppIconResources.drawable.it_mono_stag_beetle
    ),
    WizardHat(
        title = R.string.app_icon_wizard_hat,
        previewDrawable = AppIconResources.drawable.it_icon_wizard_hat,
        monochromeDrawable = AppIconResources.drawable.it_mono_wizard_hat
    ),
    Waffles(
        title = R.string.app_icon_waffles,
        previewDrawable = AppIconResources.drawable.it_icon_waffles,
        monochromeDrawable = AppIconResources.drawable.it_mono_waffles
    ),
    Pinball(
        title = R.string.app_icon_pinball,
        previewDrawable = AppIconResources.drawable.it_icon_pinball,
        monochromeDrawable = AppIconResources.drawable.it_mono_pinball
    ),
    MushroomGrove(
        title = R.string.app_icon_mushroom_grove,
        previewDrawable = AppIconResources.drawable.it_icon_mushroom_grove,
        monochromeDrawable = AppIconResources.drawable.it_mono_mushroom_grove
    ),
    Walrus(
        title = R.string.app_icon_walrus,
        previewDrawable = AppIconResources.drawable.it_icon_walrus,
        monochromeDrawable = AppIconResources.drawable.it_mono_walrus
    ),
    Volcano(
        title = R.string.fractal_palette_xf_volcano,
        previewDrawable = AppIconResources.drawable.it_icon_volcano,
        monochromeDrawable = AppIconResources.drawable.it_mono_volcano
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
    TidalWave(
        title = R.string.app_icon_tidal_wave,
        previewDrawable = AppIconResources.drawable.it_icon_tidal_wave,
        monochromeDrawable = AppIconResources.drawable.it_mono_tidal_wave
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
    Zellige(
        title = R.string.app_icon_zellige,
        previewDrawable = AppIconResources.drawable.it_icon_zellige,
        monochromeDrawable = AppIconResources.drawable.it_mono_zellige
    ),
    Lotus(
        title = R.string.app_icon_lotus,
        previewDrawable = AppIconResources.drawable.it_icon_lotus,
        monochromeDrawable = AppIconResources.drawable.it_mono_lotus
    ),
    Campfire(
        title = R.string.app_icon_campfire,
        previewDrawable = AppIconResources.drawable.it_icon_campfire,
        monochromeDrawable = AppIconResources.drawable.it_mono_campfire
    ),
    Kaleidoscope(
        title = R.string.kaleidoscope,
        previewDrawable = AppIconResources.drawable.it_icon_kaleidoscope,
        monochromeDrawable = AppIconResources.drawable.it_mono_kaleidoscope
    ),
    Eclipse(
        title = R.string.app_icon_eclipse,
        previewDrawable = AppIconResources.drawable.it_icon_eclipse,
        monochromeDrawable = AppIconResources.drawable.it_mono_eclipse
    ),
    Jazz(
        title = R.string.app_icon_jazz,
        previewDrawable = AppIconResources.drawable.it_icon_jazz,
        monochromeDrawable = AppIconResources.drawable.it_mono_jazz
    ),
    Stairwell(
        title = R.string.app_icon_stairwell,
        previewDrawable = AppIconResources.drawable.it_icon_stairwell,
        monochromeDrawable = AppIconResources.drawable.it_mono_stairwell
    ),
    DeepSpace(
        title = R.string.code_background_deep_space,
        previewDrawable = AppIconResources.drawable.it_icon_deep_space,
        monochromeDrawable = AppIconResources.drawable.it_mono_deep_space
    ),
    Zebra(
        title = R.string.app_icon_zebra,
        previewDrawable = AppIconResources.drawable.it_icon_zebra,
        monochromeDrawable = AppIconResources.drawable.it_mono_zebra
    ),
    Sushi(
        title = R.string.app_icon_sushi,
        previewDrawable = AppIconResources.drawable.it_icon_sushi,
        monochromeDrawable = AppIconResources.drawable.it_mono_sushi
    ),
    Treasure(
        title = R.string.app_icon_treasure,
        previewDrawable = AppIconResources.drawable.it_icon_treasure,
        monochromeDrawable = AppIconResources.drawable.it_mono_treasure
    ),
    Forest(
        title = R.string.fractal_palette_forest,
        previewDrawable = AppIconResources.drawable.it_icon_forest,
        monochromeDrawable = AppIconResources.drawable.it_mono_forest
    ),
    PolarCircle(
        title = R.string.app_icon_polar_circle,
        previewDrawable = AppIconResources.drawable.it_icon_polar_circle,
        monochromeDrawable = AppIconResources.drawable.it_mono_polar_circle
    ),
    JungleTemple(
        title = R.string.app_icon_jungle_temple,
        previewDrawable = AppIconResources.drawable.it_icon_jungle_temple,
        monochromeDrawable = AppIconResources.drawable.it_mono_jungle_temple
    ),
    Fire(
        title = R.string.fractal_palette_fire,
        previewDrawable = AppIconResources.drawable.it_icon_fire,
        monochromeDrawable = AppIconResources.drawable.it_mono_fire
    ),
    Cat(
        title = R.string.app_icon_cat,
        previewDrawable = AppIconResources.drawable.it_icon_cat,
        monochromeDrawable = AppIconResources.drawable.it_mono_cat
    ),
    MeteorShower(
        title = R.string.texture_meteor_shower,
        previewDrawable = AppIconResources.drawable.it_icon_meteor_shower,
        monochromeDrawable = AppIconResources.drawable.it_mono_meteor_shower
    ),
    Dragon(
        title = R.string.app_icon_dragon,
        previewDrawable = AppIconResources.drawable.it_icon_dragon,
        monochromeDrawable = AppIconResources.drawable.it_mono_dragon
    ),
    Poker(
        title = R.string.app_icon_poker,
        previewDrawable = AppIconResources.drawable.it_icon_poker,
        monochromeDrawable = AppIconResources.drawable.it_mono_poker
    ),
    Potion(
        title = R.string.app_icon_potion,
        previewDrawable = AppIconResources.drawable.it_icon_potion,
        monochromeDrawable = AppIconResources.drawable.it_mono_potion
    ),
    Patina(
        title = R.string.texture_patina,
        previewDrawable = AppIconResources.drawable.it_icon_patina,
        monochromeDrawable = AppIconResources.drawable.it_mono_patina
    ),
    Satin(
        title = R.string.app_icon_satin,
        previewDrawable = AppIconResources.drawable.it_icon_satin,
        monochromeDrawable = AppIconResources.drawable.it_mono_satin
    ),
    Sheep(
        title = R.string.app_icon_sheep,
        previewDrawable = AppIconResources.drawable.it_icon_sheep,
        monochromeDrawable = AppIconResources.drawable.it_mono_sheep
    ),
    Walnut(
        title = R.string.app_icon_walnut,
        previewDrawable = AppIconResources.drawable.it_icon_walnut,
        monochromeDrawable = AppIconResources.drawable.it_mono_walnut
    ),
    Mist(
        title = R.string.texture_mist,
        previewDrawable = AppIconResources.drawable.it_icon_mist,
        monochromeDrawable = AppIconResources.drawable.it_mono_mist
    ),
    Raccoon(
        title = R.string.app_icon_raccoon,
        previewDrawable = AppIconResources.drawable.it_icon_raccoon,
        monochromeDrawable = AppIconResources.drawable.it_mono_raccoon
    ),
    Cypress(
        title = R.string.app_icon_cypress,
        previewDrawable = AppIconResources.drawable.it_icon_cypress,
        monochromeDrawable = AppIconResources.drawable.it_mono_cypress
    ),
    Reeds(
        title = R.string.app_icon_reeds,
        previewDrawable = AppIconResources.drawable.it_icon_reeds,
        monochromeDrawable = AppIconResources.drawable.it_mono_reeds
    ),
    StarTrails(
        title = R.string.app_icon_star_trails,
        previewDrawable = AppIconResources.drawable.it_icon_star_trails,
        monochromeDrawable = AppIconResources.drawable.it_mono_star_trails
    ),
    Viaduct(
        title = R.string.app_icon_viaduct,
        previewDrawable = AppIconResources.drawable.it_icon_viaduct,
        monochromeDrawable = AppIconResources.drawable.it_mono_viaduct
    ),
    Goldfish(
        title = R.string.app_icon_goldfish,
        previewDrawable = AppIconResources.drawable.it_icon_goldfish,
        monochromeDrawable = AppIconResources.drawable.it_mono_goldfish
    ),
    MoonRabbit(
        title = R.string.app_icon_moon_rabbit,
        previewDrawable = AppIconResources.drawable.it_icon_moon_rabbit,
        monochromeDrawable = AppIconResources.drawable.it_mono_moon_rabbit
    ),
    Ginkgo(
        title = R.string.app_icon_ginkgo,
        previewDrawable = AppIconResources.drawable.it_icon_ginkgo,
        monochromeDrawable = AppIconResources.drawable.it_mono_ginkgo
    ),
    HoneyJar(
        title = R.string.app_icon_honey_jar,
        previewDrawable = AppIconResources.drawable.it_icon_honey_jar,
        monochromeDrawable = AppIconResources.drawable.it_mono_honey_jar
    ),
    Wren(
        title = R.string.app_icon_wren,
        previewDrawable = AppIconResources.drawable.it_icon_wren,
        monochromeDrawable = AppIconResources.drawable.it_mono_wren
    ),
    Acorns(
        title = R.string.app_icon_acorns,
        previewDrawable = AppIconResources.drawable.it_icon_acorns,
        monochromeDrawable = AppIconResources.drawable.it_mono_acorns
    ),
    Hare(
        title = R.string.app_icon_hare,
        previewDrawable = AppIconResources.drawable.it_icon_hare,
        monochromeDrawable = AppIconResources.drawable.it_mono_hare
    ),
    PaperTheatre(
        title = R.string.app_icon_paper_theatre,
        previewDrawable = AppIconResources.drawable.it_icon_paper_theatre,
        monochromeDrawable = AppIconResources.drawable.it_mono_paper_theatre
    ),
    Magnolia(
        title = R.string.app_icon_magnolia,
        previewDrawable = AppIconResources.drawable.it_icon_magnolia,
        monochromeDrawable = AppIconResources.drawable.it_mono_magnolia
    ),
    Aperture(
        title = R.string.app_icon_aperture,
        previewDrawable = AppIconResources.drawable.it_icon_aperture,
        monochromeDrawable = AppIconResources.drawable.it_mono_aperture
    ),
    Library(
        title = R.string.app_icon_library,
        previewDrawable = AppIconResources.drawable.it_icon_library,
        monochromeDrawable = AppIconResources.drawable.it_mono_library
    ),
    Darkroom(
        title = R.string.app_icon_darkroom,
        previewDrawable = AppIconResources.drawable.it_icon_darkroom,
        monochromeDrawable = AppIconResources.drawable.it_mono_darkroom
    ),
    Calligraphy(
        title = R.string.app_icon_calligraphy,
        previewDrawable = AppIconResources.drawable.it_icon_calligraphy,
        monochromeDrawable = AppIconResources.drawable.it_mono_calligraphy
    ),
    Shortwave(
        title = R.string.app_icon_shortwave,
        previewDrawable = AppIconResources.drawable.it_icon_shortwave,
        monochromeDrawable = AppIconResources.drawable.it_mono_shortwave
    ),
    Pavilion(
        title = R.string.app_icon_pavilion,
        previewDrawable = AppIconResources.drawable.it_icon_pavilion,
        monochromeDrawable = AppIconResources.drawable.it_mono_pavilion
    ),
    IceCave(
        title = R.string.app_icon_ice_cave,
        previewDrawable = AppIconResources.drawable.it_icon_ice_cave,
        monochromeDrawable = AppIconResources.drawable.it_mono_ice_cave
    ),
    SunPillar(
        title = R.string.app_icon_sun_pillar,
        previewDrawable = AppIconResources.drawable.it_icon_sun_pillar,
        monochromeDrawable = AppIconResources.drawable.it_mono_sun_pillar
    ),
    Basalt(
        title = R.string.app_icon_basalt,
        previewDrawable = AppIconResources.drawable.it_icon_basalt,
        monochromeDrawable = AppIconResources.drawable.it_mono_basalt
    ),
    Platypus(
        title = R.string.app_icon_platypus,
        previewDrawable = AppIconResources.drawable.it_icon_platypus,
        monochromeDrawable = AppIconResources.drawable.it_mono_platypus
    ),
    Trench(
        title = R.string.app_icon_trench,
        previewDrawable = AppIconResources.drawable.it_icon_trench,
        monochromeDrawable = AppIconResources.drawable.it_mono_trench
    ),
    RockArch(
        title = R.string.app_icon_rock_arch,
        previewDrawable = AppIconResources.drawable.it_icon_rock_arch,
        monochromeDrawable = AppIconResources.drawable.it_mono_rock_arch
    ),
    ClockTower(
        title = R.string.app_icon_clock_tower,
        previewDrawable = AppIconResources.drawable.it_icon_clock_tower,
        monochromeDrawable = AppIconResources.drawable.it_mono_clock_tower
    ),
    MilkyWay(
        title = R.string.app_icon_milky_way,
        previewDrawable = AppIconResources.drawable.it_icon_milky_way,
        monochromeDrawable = AppIconResources.drawable.it_mono_milky_way
    ),
    AsteroidBelt(
        title = R.string.app_icon_asteroid_belt,
        previewDrawable = AppIconResources.drawable.it_icon_asteroid_belt,
        monochromeDrawable = AppIconResources.drawable.it_mono_asteroid_belt
    ),
    RedPanda(
        title = R.string.app_icon_red_panda,
        previewDrawable = AppIconResources.drawable.it_icon_red_panda,
        monochromeDrawable = AppIconResources.drawable.it_mono_red_panda
    ),
    Vault(
        title = R.string.app_icon_vault,
        previewDrawable = AppIconResources.drawable.it_icon_vault,
        monochromeDrawable = AppIconResources.drawable.it_mono_vault
    ),
    Workshop(
        title = R.string.app_icon_workshop,
        previewDrawable = AppIconResources.drawable.it_icon_workshop,
        monochromeDrawable = AppIconResources.drawable.it_mono_workshop
    ),
    Hops(
        title = R.string.app_icon_hops,
        previewDrawable = AppIconResources.drawable.it_icon_hops,
        monochromeDrawable = AppIconResources.drawable.it_mono_hops
    ),
    Otter(
        title = R.string.app_icon_otter,
        previewDrawable = AppIconResources.drawable.it_icon_otter,
        monochromeDrawable = AppIconResources.drawable.it_mono_otter
    ),
    Blackberries(
        title = R.string.app_icon_blackberries,
        previewDrawable = AppIconResources.drawable.it_icon_blackberries,
        monochromeDrawable = AppIconResources.drawable.it_mono_blackberries
    ),
    PolarNight(
        title = R.string.app_icon_polar_night,
        previewDrawable = AppIconResources.drawable.it_icon_polar_night,
        monochromeDrawable = AppIconResources.drawable.it_mono_polar_night
    ),
    LunaMoth(
        title = R.string.app_icon_luna_moth,
        previewDrawable = AppIconResources.drawable.it_icon_luna_moth,
        monochromeDrawable = AppIconResources.drawable.it_mono_luna_moth
    ),
    Pinecones(
        title = R.string.app_icon_pinecones,
        previewDrawable = AppIconResources.drawable.it_icon_pinecones,
        monochromeDrawable = AppIconResources.drawable.it_mono_pinecones
    ),
    LightningStorm(
        title = R.string.app_icon_lightning_storm,
        previewDrawable = AppIconResources.drawable.it_icon_lightning_storm,
        monochromeDrawable = AppIconResources.drawable.it_mono_lightning_storm
    ),
    Compass(
        title = R.string.app_icon_compass,
        previewDrawable = AppIconResources.drawable.it_icon_compass,
        monochromeDrawable = AppIconResources.drawable.it_mono_compass
    ),
    Onyx(
        title = R.string.app_icon_onyx,
        previewDrawable = AppIconResources.drawable.it_icon_onyx,
        monochromeDrawable = AppIconResources.drawable.it_mono_onyx
    ),
    Luggage(
        title = R.string.app_icon_luggage,
        previewDrawable = AppIconResources.drawable.it_icon_luggage,
        monochromeDrawable = AppIconResources.drawable.it_mono_luggage
    ),
    Theatre(
        title = R.string.app_icon_theatre,
        previewDrawable = AppIconResources.drawable.it_icon_theatre,
        monochromeDrawable = AppIconResources.drawable.it_mono_theatre
    ),
    Chess(
        title = R.string.app_icon_chess,
        previewDrawable = AppIconResources.drawable.it_icon_chess,
        monochromeDrawable = AppIconResources.drawable.it_mono_chess
    ),
    Parrot(
        title = R.string.app_icon_parrot,
        previewDrawable = AppIconResources.drawable.it_icon_parrot,
        monochromeDrawable = AppIconResources.drawable.it_mono_parrot
    ),
    Headphones(
        title = R.string.app_icon_headphones,
        previewDrawable = AppIconResources.drawable.it_icon_headphones,
        monochromeDrawable = AppIconResources.drawable.it_mono_headphones
    ),
    Candlelight(
        title = R.string.candlelight,
        previewDrawable = AppIconResources.drawable.it_icon_candlelight,
        monochromeDrawable = AppIconResources.drawable.it_mono_candlelight
    ),
    Axolotl(
        title = R.string.app_icon_axolotl,
        previewDrawable = AppIconResources.drawable.it_icon_axolotl,
        monochromeDrawable = AppIconResources.drawable.it_mono_axolotl
    ),
    Gaslight(
        title = R.string.app_icon_gaslight,
        previewDrawable = AppIconResources.drawable.it_icon_gaslight,
        monochromeDrawable = AppIconResources.drawable.it_mono_gaslight
    ),
    Swamp(
        title = R.string.app_icon_swamp,
        previewDrawable = AppIconResources.drawable.it_icon_swamp,
        monochromeDrawable = AppIconResources.drawable.it_mono_swamp
    ),
    Rooftops(
        title = R.string.app_icon_rooftops,
        previewDrawable = AppIconResources.drawable.it_icon_rooftops,
        monochromeDrawable = AppIconResources.drawable.it_mono_rooftops
    ),
    Europa(
        title = R.string.app_icon_europa,
        previewDrawable = AppIconResources.drawable.it_icon_europa,
        monochromeDrawable = AppIconResources.drawable.it_mono_europa
    ),
    Graphite(
        title = R.string.graphite,
        previewDrawable = AppIconResources.drawable.it_icon_graphite,
        monochromeDrawable = AppIconResources.drawable.it_mono_graphite
    ),
    Glasshouse(
        title = R.string.app_icon_glasshouse,
        previewDrawable = AppIconResources.drawable.it_icon_glasshouse,
        monochromeDrawable = AppIconResources.drawable.it_mono_glasshouse
    ),
    AfterHours(
        title = R.string.app_icon_after_hours,
        previewDrawable = AppIconResources.drawable.it_icon_after_hours,
        monochromeDrawable = AppIconResources.drawable.it_mono_after_hours
    ),
    Chocolate(
        title = R.string.app_icon_chocolate,
        previewDrawable = AppIconResources.drawable.it_icon_chocolate,
        monochromeDrawable = AppIconResources.drawable.it_mono_chocolate
    ),
    Pomegranate(
        title = R.string.app_icon_pomegranate,
        previewDrawable = AppIconResources.drawable.it_icon_pomegranate,
        monochromeDrawable = AppIconResources.drawable.it_mono_pomegranate
    ),
    Obelisk(
        title = R.string.app_icon_obelisk,
        previewDrawable = AppIconResources.drawable.it_icon_obelisk,
        monochromeDrawable = AppIconResources.drawable.it_mono_obelisk
    ),
    Monsoon(
        title = R.string.app_icon_monsoon,
        previewDrawable = AppIconResources.drawable.it_icon_monsoon,
        monochromeDrawable = AppIconResources.drawable.it_mono_monsoon
    ),
    HorseheadNebula(
        title = R.string.app_icon_horsehead_nebula,
        previewDrawable = AppIconResources.drawable.it_icon_horsehead_nebula,
        monochromeDrawable = AppIconResources.drawable.it_mono_horsehead_nebula
    ),
    Capybara(
        title = R.string.app_icon_capybara,
        previewDrawable = AppIconResources.drawable.it_icon_capybara,
        monochromeDrawable = AppIconResources.drawable.it_mono_capybara
    ),
    StarAnise(
        title = R.string.app_icon_star_anise,
        previewDrawable = AppIconResources.drawable.it_icon_star_anise,
        monochromeDrawable = AppIconResources.drawable.it_mono_star_anise
    ),
    Olives(
        title = R.string.app_icon_olives,
        previewDrawable = AppIconResources.drawable.it_icon_olives,
        monochromeDrawable = AppIconResources.drawable.it_mono_olives
    ),
    Amber(
        title = R.string.app_icon_amber,
        previewDrawable = AppIconResources.drawable.it_icon_amber,
        monochromeDrawable = AppIconResources.drawable.it_mono_amber
    ),
    Crocodile(
        title = R.string.app_icon_crocodile,
        previewDrawable = AppIconResources.drawable.it_icon_crocodile,
        monochromeDrawable = AppIconResources.drawable.it_mono_crocodile
    ),
    Ladybug(
        title = R.string.app_icon_ladybug,
        previewDrawable = AppIconResources.drawable.it_icon_ladybug,
        monochromeDrawable = AppIconResources.drawable.it_mono_ladybug
    ),
    Terracotta(
        title = R.string.app_icon_terracotta,
        previewDrawable = AppIconResources.drawable.it_icon_terracotta,
        monochromeDrawable = AppIconResources.drawable.it_mono_terracotta
    ),
    Labyrinth(
        title = R.string.app_icon_labyrinth,
        previewDrawable = AppIconResources.drawable.it_icon_labyrinth,
        monochromeDrawable = AppIconResources.drawable.it_mono_labyrinth
    ),
    Aurora(
        title = R.string.texture_aurora,
        previewDrawable = AppIconResources.drawable.it_icon_aurora,
        monochromeDrawable = AppIconResources.drawable.it_mono_aurora
    ),
    Sapphire(
        title = R.string.app_icon_sapphire,
        previewDrawable = AppIconResources.drawable.it_icon_sapphire,
        monochromeDrawable = AppIconResources.drawable.it_mono_sapphire
    ),
    CoralSilk(
        title = R.string.app_icon_coral_silk,
        previewDrawable = AppIconResources.drawable.it_icon_coral_silk,
        monochromeDrawable = AppIconResources.drawable.it_mono_coral_silk
    ),
    SolarPanels(
        title = R.string.app_icon_solar_panels,
        previewDrawable = AppIconResources.drawable.it_icon_solar_panels,
        monochromeDrawable = AppIconResources.drawable.it_mono_solar_panels
    ),
    WitchHut(
        title = R.string.app_icon_witch_hut,
        previewDrawable = AppIconResources.drawable.it_icon_witch_hut,
        monochromeDrawable = AppIconResources.drawable.it_mono_witch_hut
    ),
    Nordic(
        title = R.string.app_icon_nordic,
        previewDrawable = AppIconResources.drawable.it_icon_nordic,
        monochromeDrawable = AppIconResources.drawable.it_mono_nordic
    ),
    Hippo(
        title = R.string.app_icon_hippo,
        previewDrawable = AppIconResources.drawable.it_icon_hippo,
        monochromeDrawable = AppIconResources.drawable.it_mono_hippo
    ),
    Tram(
        title = R.string.app_icon_tram,
        previewDrawable = AppIconResources.drawable.it_icon_tram,
        monochromeDrawable = AppIconResources.drawable.it_mono_tram
    ),
    CelestialSphere(
        title = R.string.app_icon_celestial_sphere,
        previewDrawable = AppIconResources.drawable.it_icon_celestial_sphere,
        monochromeDrawable = AppIconResources.drawable.it_mono_celestial_sphere
    ),
    MoonlitKeep(
        title = R.string.app_icon_moonlit_keep,
        previewDrawable = AppIconResources.drawable.it_icon_moonlit_keep,
        monochromeDrawable = AppIconResources.drawable.it_mono_moonlit_keep
    ),
    HauntedHouse(
        title = R.string.app_icon_haunted_house,
        previewDrawable = AppIconResources.drawable.it_icon_haunted_house,
        monochromeDrawable = AppIconResources.drawable.it_mono_haunted_house
    ),
    Billiards(
        title = R.string.app_icon_billiards,
        previewDrawable = AppIconResources.drawable.it_icon_billiards,
        monochromeDrawable = AppIconResources.drawable.it_mono_billiards
    ),
    PirateShip(
        title = R.string.app_icon_pirate_ship,
        previewDrawable = AppIconResources.drawable.it_icon_pirate_ship,
        monochromeDrawable = AppIconResources.drawable.it_mono_pirate_ship
    ),
    Orion(
        title = R.string.app_icon_orion,
        previewDrawable = AppIconResources.drawable.it_icon_orion,
        monochromeDrawable = AppIconResources.drawable.it_mono_orion
    ),
    Equinox(
        title = R.string.app_icon_equinox,
        previewDrawable = AppIconResources.drawable.it_icon_equinox,
        monochromeDrawable = AppIconResources.drawable.it_mono_equinox
    ),
    Confetti(
        title = R.string.confetti,
        previewDrawable = AppIconResources.drawable.it_icon_confetti,
        monochromeDrawable = AppIconResources.drawable.it_mono_confetti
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
    LunarValley(
        title = R.string.app_icon_lunar_valley,
        previewDrawable = AppIconResources.drawable.it_icon_lunar_valley,
        monochromeDrawable = AppIconResources.drawable.it_mono_lunar_valley
    ),
    Cinnabar(
        title = R.string.app_icon_cinnabar,
        previewDrawable = AppIconResources.drawable.it_icon_cinnabar,
        monochromeDrawable = AppIconResources.drawable.it_mono_cinnabar
    ),
    Highlands(
        title = R.string.app_icon_highlands,
        previewDrawable = AppIconResources.drawable.it_icon_highlands,
        monochromeDrawable = AppIconResources.drawable.it_mono_highlands
    ),
    Strawberry(
        title = R.string.app_icon_strawberry,
        previewDrawable = AppIconResources.drawable.it_icon_strawberry,
        monochromeDrawable = AppIconResources.drawable.it_mono_strawberry
    ),
    Amethyst(
        title = R.string.fractal_palette_amethyst,
        previewDrawable = AppIconResources.drawable.it_icon_amethyst,
        monochromeDrawable = AppIconResources.drawable.it_mono_amethyst
    ),
    Disco(
        title = R.string.app_icon_disco,
        previewDrawable = AppIconResources.drawable.it_icon_disco,
        monochromeDrawable = AppIconResources.drawable.it_mono_disco
    ),
    Shutters(
        title = R.string.app_icon_shutters,
        previewDrawable = AppIconResources.drawable.it_icon_shutters,
        monochromeDrawable = AppIconResources.drawable.it_mono_shutters
    ),
    Neptune(
        title = R.string.app_icon_neptune,
        previewDrawable = AppIconResources.drawable.it_icon_neptune,
        monochromeDrawable = AppIconResources.drawable.it_mono_neptune
    ),
    CapeHorn(
        title = R.string.app_icon_cape_horn,
        previewDrawable = AppIconResources.drawable.it_icon_cape_horn,
        monochromeDrawable = AppIconResources.drawable.it_mono_cape_horn
    ),
    Corgi(
        title = R.string.app_icon_corgi,
        previewDrawable = AppIconResources.drawable.it_icon_corgi,
        monochromeDrawable = AppIconResources.drawable.it_mono_corgi
    ),
    Fern(
        title = R.string.app_icon_fern,
        previewDrawable = AppIconResources.drawable.it_icon_fern,
        monochromeDrawable = AppIconResources.drawable.it_mono_fern
    ),
    Koi(
        title = R.string.app_icon_koi,
        previewDrawable = AppIconResources.drawable.it_icon_koi,
        monochromeDrawable = AppIconResources.drawable.it_mono_koi
    ),
    SavannaSun(
        title = R.string.app_icon_savanna_sun,
        previewDrawable = AppIconResources.drawable.it_icon_savanna_sun,
        monochromeDrawable = AppIconResources.drawable.it_mono_savanna_sun
    ),
    Savannah(
        title = R.string.app_icon_savannah,
        previewDrawable = AppIconResources.drawable.it_icon_savannah,
        monochromeDrawable = AppIconResources.drawable.it_mono_savannah
    ),
    Rainforest(
        title = R.string.app_icon_rainforest,
        previewDrawable = AppIconResources.drawable.it_icon_rainforest,
        monochromeDrawable = AppIconResources.drawable.it_mono_rainforest
    ),
    Coral(
        title = R.string.app_icon_coral,
        previewDrawable = AppIconResources.drawable.it_icon_coral,
        monochromeDrawable = AppIconResources.drawable.it_mono_coral
    ),
    NightTrain(
        title = R.string.app_icon_night_train,
        previewDrawable = AppIconResources.drawable.it_icon_night_train,
        monochromeDrawable = AppIconResources.drawable.it_mono_night_train
    ),
    PillarsOfCreation(
        title = R.string.app_icon_pillars_of_creation,
        previewDrawable = AppIconResources.drawable.it_icon_pillars_of_creation,
        monochromeDrawable = AppIconResources.drawable.it_mono_pillars_of_creation
    ),
    Silk(
        title = R.string.app_icon_silk,
        previewDrawable = AppIconResources.drawable.it_icon_silk,
        monochromeDrawable = AppIconResources.drawable.it_mono_silk
    ),
    BrushedBrass(
        title = R.string.app_icon_brushed_brass,
        previewDrawable = AppIconResources.drawable.it_icon_brushed_brass,
        monochromeDrawable = AppIconResources.drawable.it_mono_brushed_brass
    ),
    Dominoes(
        title = R.string.app_icon_dominoes,
        previewDrawable = AppIconResources.drawable.it_icon_dominoes,
        monochromeDrawable = AppIconResources.drawable.it_mono_dominoes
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
    Fjord(
        title = R.string.app_icon_fjord,
        previewDrawable = AppIconResources.drawable.it_icon_fjord,
        monochromeDrawable = AppIconResources.drawable.it_mono_fjord
    ),
    Peacock(
        title = R.string.app_icon_peacock,
        previewDrawable = AppIconResources.drawable.it_icon_peacock,
        monochromeDrawable = AppIconResources.drawable.it_mono_peacock
    ),
    EnchantedMirror(
        title = R.string.app_icon_enchanted_mirror,
        previewDrawable = AppIconResources.drawable.it_icon_enchanted_mirror,
        monochromeDrawable = AppIconResources.drawable.it_mono_enchanted_mirror
    ),
    Cassette(
        title = R.string.app_icon_cassette,
        previewDrawable = AppIconResources.drawable.it_icon_cassette,
        monochromeDrawable = AppIconResources.drawable.it_mono_cassette
    ),
    BlueHour(
        title = R.string.app_background_mountains,
        previewDrawable = AppIconResources.drawable.it_icon_blue_hour,
        monochromeDrawable = AppIconResources.drawable.it_mono_blue_hour
    ),
    MiniGolf(
        title = R.string.app_icon_mini_golf,
        previewDrawable = AppIconResources.drawable.it_icon_mini_golf,
        monochromeDrawable = AppIconResources.drawable.it_mono_mini_golf
    ),
    Castle(
        title = R.string.app_icon_castle,
        previewDrawable = AppIconResources.drawable.it_icon_castle,
        monochromeDrawable = AppIconResources.drawable.it_mono_castle
    ),
    Taiga(
        title = R.string.app_icon_taiga,
        previewDrawable = AppIconResources.drawable.it_icon_taiga,
        monochromeDrawable = AppIconResources.drawable.it_mono_taiga
    ),
    Watermelon(
        title = R.string.app_icon_watermelon,
        previewDrawable = AppIconResources.drawable.it_icon_watermelon,
        monochromeDrawable = AppIconResources.drawable.it_mono_watermelon
    ),
    Eruption(
        title = R.string.app_icon_eruption,
        previewDrawable = AppIconResources.drawable.it_icon_eruption,
        monochromeDrawable = AppIconResources.drawable.it_mono_eruption
    ),
    MountainPass(
        title = R.string.app_icon_mountain_pass,
        previewDrawable = AppIconResources.drawable.it_icon_mountain_pass,
        monochromeDrawable = AppIconResources.drawable.it_mono_mountain_pass
    ),
    Daisy(
        title = R.string.app_icon_daisy,
        previewDrawable = AppIconResources.drawable.it_icon_daisy,
        monochromeDrawable = AppIconResources.drawable.it_mono_daisy
    ),
    SwimmingPool(
        title = R.string.app_icon_swimming_pool,
        previewDrawable = AppIconResources.drawable.it_icon_swimming_pool,
        monochromeDrawable = AppIconResources.drawable.it_mono_swimming_pool
    ),
    Mercury(
        title = R.string.app_icon_mercury,
        previewDrawable = AppIconResources.drawable.it_icon_mercury,
        monochromeDrawable = AppIconResources.drawable.it_mono_mercury
    ),
    Comet(
        title = R.string.app_icon_comet,
        previewDrawable = AppIconResources.drawable.it_icon_comet,
        monochromeDrawable = AppIconResources.drawable.it_mono_comet
    ),
    PinCushion(
        title = R.string.app_icon_pin_cushion,
        previewDrawable = AppIconResources.drawable.it_icon_pin_cushion,
        monochromeDrawable = AppIconResources.drawable.it_mono_pin_cushion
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
    Alabaster(
        title = R.string.app_icon_alabaster,
        previewDrawable = AppIconResources.drawable.it_icon_alabaster,
        monochromeDrawable = AppIconResources.drawable.it_mono_alabaster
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
    Tuscany(
        title = R.string.app_icon_tuscany,
        previewDrawable = AppIconResources.drawable.it_icon_tuscany,
        monochromeDrawable = AppIconResources.drawable.it_mono_tuscany
    ),
    CanyonRiver(
        title = R.string.app_icon_canyon_river,
        previewDrawable = AppIconResources.drawable.it_icon_canyon_river,
        monochromeDrawable = AppIconResources.drawable.it_mono_canyon_river
    ),
    Gouache(
        title = R.string.app_icon_gouache,
        previewDrawable = AppIconResources.drawable.it_icon_gouache,
        monochromeDrawable = AppIconResources.drawable.it_mono_gouache
    ),
    Headwaters(
        title = R.string.app_icon_headwaters,
        previewDrawable = AppIconResources.drawable.it_icon_headwaters,
        monochromeDrawable = AppIconResources.drawable.it_mono_headwaters
    ),
    Sneakers(
        title = R.string.app_icon_sneakers,
        previewDrawable = AppIconResources.drawable.it_icon_sneakers,
        monochromeDrawable = AppIconResources.drawable.it_mono_sneakers
    ),
    MarsDunes(
        title = R.string.app_icon_mars_dunes,
        previewDrawable = AppIconResources.drawable.it_icon_mars_dunes,
        monochromeDrawable = AppIconResources.drawable.it_mono_mars_dunes
    ),
    Sandcastle(
        title = R.string.app_icon_sandcastle,
        previewDrawable = AppIconResources.drawable.it_icon_sandcastle,
        monochromeDrawable = AppIconResources.drawable.it_mono_sandcastle
    ),
    Mosaic(
        title = R.string.app_icon_mosaic,
        previewDrawable = AppIconResources.drawable.it_icon_mosaic,
        monochromeDrawable = AppIconResources.drawable.it_mono_mosaic
    ),
    Venice(
        title = R.string.app_icon_venice,
        previewDrawable = AppIconResources.drawable.it_icon_venice,
        monochromeDrawable = AppIconResources.drawable.it_mono_venice
    ),
    Canyon(
        title = R.string.app_icon_canyon,
        previewDrawable = AppIconResources.drawable.it_icon_canyon,
        monochromeDrawable = AppIconResources.drawable.it_mono_canyon
    ),
    Cactus(
        title = R.string.fractal_formula_cactus,
        previewDrawable = AppIconResources.drawable.it_icon_cactus,
        monochromeDrawable = AppIconResources.drawable.it_mono_cactus
    ),
    Bamboo(
        title = R.string.collage_transition_bamboo,
        previewDrawable = AppIconResources.drawable.it_icon_bamboo,
        monochromeDrawable = AppIconResources.drawable.it_mono_bamboo
    ),
    Linen(
        title = R.string.app_icon_linen,
        previewDrawable = AppIconResources.drawable.it_icon_linen,
        monochromeDrawable = AppIconResources.drawable.it_mono_linen
    ),
    Dunes(
        title = R.string.app_icon_dunes,
        previewDrawable = AppIconResources.drawable.it_icon_dunes,
        monochromeDrawable = AppIconResources.drawable.it_mono_dunes
    ),
    Titan(
        title = R.string.app_icon_titan,
        previewDrawable = AppIconResources.drawable.it_icon_titan,
        monochromeDrawable = AppIconResources.drawable.it_mono_titan
    ),
    Windmill(
        title = R.string.app_icon_windmill,
        previewDrawable = AppIconResources.drawable.it_icon_windmill,
        monochromeDrawable = AppIconResources.drawable.it_mono_windmill
    ),
    Lavender(
        title = R.string.app_icon_lavender,
        previewDrawable = AppIconResources.drawable.it_icon_lavender,
        monochromeDrawable = AppIconResources.drawable.it_mono_lavender
    ),
    Pluto(
        title = R.string.app_icon_pluto,
        previewDrawable = AppIconResources.drawable.it_icon_pluto,
        monochromeDrawable = AppIconResources.drawable.it_mono_pluto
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
    Sailboat(
        title = R.string.app_icon_sailboat,
        previewDrawable = AppIconResources.drawable.it_icon_sailboat,
        monochromeDrawable = AppIconResources.drawable.it_mono_sailboat
    ),
    Tundra(
        title = R.string.app_icon_tundra,
        previewDrawable = AppIconResources.drawable.it_icon_tundra,
        monochromeDrawable = AppIconResources.drawable.it_mono_tundra
    ),
    Mesas(
        title = R.string.app_icon_mesas,
        previewDrawable = AppIconResources.drawable.it_icon_mesas,
        monochromeDrawable = AppIconResources.drawable.it_mono_mesas
    ),
    Origami(
        title = R.string.app_icon_origami,
        previewDrawable = AppIconResources.drawable.it_icon_origami,
        monochromeDrawable = AppIconResources.drawable.it_mono_origami
    ),
    Terrarium(
        title = R.string.app_icon_terrarium,
        previewDrawable = AppIconResources.drawable.it_icon_terrarium,
        monochromeDrawable = AppIconResources.drawable.it_mono_terrarium
    ),
    Lagoon(
        title = R.string.app_icon_lagoon,
        previewDrawable = AppIconResources.drawable.it_icon_lagoon,
        monochromeDrawable = AppIconResources.drawable.it_mono_lagoon
    ),
    Maple(
        title = R.string.app_icon_maple,
        previewDrawable = AppIconResources.drawable.it_icon_maple,
        monochromeDrawable = AppIconResources.drawable.it_mono_maple
    ),
    Enceladus(
        title = R.string.app_icon_enceladus,
        previewDrawable = AppIconResources.drawable.it_icon_enceladus,
        monochromeDrawable = AppIconResources.drawable.it_mono_enceladus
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
    SeaGlass(
        title = R.string.app_icon_sea_glass,
        previewDrawable = AppIconResources.drawable.it_icon_sea_glass,
        monochromeDrawable = AppIconResources.drawable.it_mono_sea_glass
    ),
    Santorini(
        title = R.string.app_icon_santorini,
        previewDrawable = AppIconResources.drawable.it_icon_santorini,
        monochromeDrawable = AppIconResources.drawable.it_mono_santorini
    ),
    DeadSea(
        title = R.string.app_icon_dead_sea,
        previewDrawable = AppIconResources.drawable.it_icon_dead_sea,
        monochromeDrawable = AppIconResources.drawable.it_mono_dead_sea
    ),
    Cherry(
        title = R.string.app_icon_cherry,
        previewDrawable = AppIconResources.drawable.it_icon_cherry,
        monochromeDrawable = AppIconResources.drawable.it_mono_cherry
    ),
    Reef(
        title = R.string.app_icon_reef,
        previewDrawable = AppIconResources.drawable.it_icon_reef,
        monochromeDrawable = AppIconResources.drawable.it_mono_reef
    ),
    Bee(
        title = R.string.app_icon_bee,
        previewDrawable = AppIconResources.drawable.it_icon_bee,
        monochromeDrawable = AppIconResources.drawable.it_mono_bee
    ),
    SageMarble(
        title = R.string.app_icon_sage_marble,
        previewDrawable = AppIconResources.drawable.it_icon_sage_marble,
        monochromeDrawable = AppIconResources.drawable.it_mono_sage_marble
    ),
    Portico(
        title = R.string.app_icon_portico,
        previewDrawable = AppIconResources.drawable.it_icon_portico,
        monochromeDrawable = AppIconResources.drawable.it_mono_portico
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
    Pleiades(
        title = R.string.app_icon_pleiades,
        previewDrawable = AppIconResources.drawable.it_icon_pleiades,
        monochromeDrawable = AppIconResources.drawable.it_mono_pleiades
    ),
    TwinSuns(
        title = R.string.app_icon_twin_suns,
        previewDrawable = AppIconResources.drawable.it_icon_twin_suns,
        monochromeDrawable = AppIconResources.drawable.it_mono_twin_suns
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
    Alpenglow(
        title = R.string.app_icon_alpenglow,
        previewDrawable = AppIconResources.drawable.it_icon_alpenglow,
        monochromeDrawable = AppIconResources.drawable.it_mono_alpenglow
    ),
    Moonrise(
        title = R.string.app_icon_moonrise,
        previewDrawable = AppIconResources.drawable.it_icon_moonrise,
        monochromeDrawable = AppIconResources.drawable.it_mono_moonrise
    ),
    Glacier(
        title = R.string.app_icon_glacier,
        previewDrawable = AppIconResources.drawable.it_icon_glacier,
        monochromeDrawable = AppIconResources.drawable.it_mono_glacier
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
    Yarn(
        title = R.string.app_icon_yarn,
        previewDrawable = AppIconResources.drawable.it_icon_yarn,
        monochromeDrawable = AppIconResources.drawable.it_mono_yarn
    ),
    Dino(
        title = R.string.app_icon_dino,
        previewDrawable = AppIconResources.drawable.it_icon_dino,
        monochromeDrawable = AppIconResources.drawable.it_mono_dino
    ),
    Supernova(
        title = R.string.texture_supernova,
        previewDrawable = AppIconResources.drawable.it_icon_supernova,
        monochromeDrawable = AppIconResources.drawable.it_mono_supernova
    ),
    Ramen(
        title = R.string.app_icon_ramen,
        previewDrawable = AppIconResources.drawable.it_icon_ramen,
        monochromeDrawable = AppIconResources.drawable.it_mono_ramen
    ),
    Pearl(
        title = R.string.app_icon_pearl,
        previewDrawable = AppIconResources.drawable.it_icon_pearl,
        monochromeDrawable = AppIconResources.drawable.it_mono_pearl
    ),
    Cantilever(
        title = R.string.app_icon_cantilever,
        previewDrawable = AppIconResources.drawable.it_icon_cantilever,
        monochromeDrawable = AppIconResources.drawable.it_mono_cantilever
    ),
    Breeze(
        title = R.string.app_icon_breeze,
        previewDrawable = AppIconResources.drawable.it_icon_breeze,
        monochromeDrawable = AppIconResources.drawable.it_mono_breeze
    ),
    Atrium(
        title = R.string.app_icon_atrium,
        previewDrawable = AppIconResources.drawable.it_icon_atrium,
        monochromeDrawable = AppIconResources.drawable.it_mono_atrium
    ),
    RoseQuartz(
        title = R.string.app_icon_rose_quartz,
        previewDrawable = AppIconResources.drawable.it_icon_rose_quartz,
        monochromeDrawable = AppIconResources.drawable.it_mono_rose_quartz
    ),
    Iceberg(
        title = R.string.app_icon_iceberg,
        previewDrawable = AppIconResources.drawable.it_icon_iceberg,
        monochromeDrawable = AppIconResources.drawable.it_mono_iceberg
    ),
    WhiteNights(
        title = R.string.app_icon_white_nights,
        previewDrawable = AppIconResources.drawable.it_icon_white_nights,
        monochromeDrawable = AppIconResources.drawable.it_mono_white_nights
    ),
    Slate(
        title = R.string.app_icon_slate,
        previewDrawable = AppIconResources.drawable.it_icon_slate,
        monochromeDrawable = AppIconResources.drawable.it_mono_slate
    ),
    Waterfall(
        title = R.string.app_background_waterfall,
        previewDrawable = AppIconResources.drawable.it_icon_waterfall,
        monochromeDrawable = AppIconResources.drawable.it_mono_waterfall
    ),
    Terrazzo(
        title = R.string.texture_terrazzo,
        previewDrawable = AppIconResources.drawable.it_icon_terrazzo,
        monochromeDrawable = AppIconResources.drawable.it_mono_terrazzo
    ),
    Puzzle(
        title = R.string.gmic_filter_puzzle,
        previewDrawable = AppIconResources.drawable.it_icon_puzzle,
        monochromeDrawable = AppIconResources.drawable.it_mono_puzzle
    ),
    Zephyr(
        title = R.string.app_icon_zephyr,
        previewDrawable = AppIconResources.drawable.it_icon_zephyr,
        monochromeDrawable = AppIconResources.drawable.it_mono_zephyr
    ),
    Avocado(
        title = R.string.app_icon_avocado,
        previewDrawable = AppIconResources.drawable.it_icon_avocado,
        monochromeDrawable = AppIconResources.drawable.it_mono_avocado
    ),
    Candy(
        title = R.string.code_background_candy,
        previewDrawable = AppIconResources.drawable.it_icon_candy,
        monochromeDrawable = AppIconResources.drawable.it_mono_candy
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
    Kite(
        title = R.string.app_icon_kite,
        previewDrawable = AppIconResources.drawable.it_icon_kite,
        monochromeDrawable = AppIconResources.drawable.it_mono_kite
    ),
    Drawbridge(
        title = R.string.app_icon_drawbridge,
        previewDrawable = AppIconResources.drawable.it_icon_drawbridge,
        monochromeDrawable = AppIconResources.drawable.it_mono_drawbridge
    ),
    Coffee(
        title = R.string.coffee,
        previewDrawable = AppIconResources.drawable.it_icon_coffee,
        monochromeDrawable = AppIconResources.drawable.it_mono_coffee
    ),
    SkatePark(
        title = R.string.app_icon_skate_park,
        previewDrawable = AppIconResources.drawable.it_icon_skate_park,
        monochromeDrawable = AppIconResources.drawable.it_mono_skate_park
    ),
    Vintage(
        title = R.string.vintage,
        previewDrawable = AppIconResources.drawable.it_icon_vintage,
        monochromeDrawable = AppIconResources.drawable.it_mono_vintage
    ),
    CloudSea(
        title = R.string.app_icon_cloud_sea,
        previewDrawable = AppIconResources.drawable.it_icon_cloud_sea,
        monochromeDrawable = AppIconResources.drawable.it_mono_cloud_sea
    ),
    Cupcake(
        title = R.string.app_icon_cupcake,
        previewDrawable = AppIconResources.drawable.it_icon_cupcake,
        monochromeDrawable = AppIconResources.drawable.it_mono_cupcake
    ),
    Bubbles(
        title = R.string.collage_transition_bubbles,
        previewDrawable = AppIconResources.drawable.it_icon_bubbles,
        monochromeDrawable = AppIconResources.drawable.it_mono_bubbles
    ),
    Courtyard(
        title = R.string.app_icon_courtyard,
        previewDrawable = AppIconResources.drawable.it_icon_courtyard,
        monochromeDrawable = AppIconResources.drawable.it_mono_courtyard
    ),
    InkWash(
        title = R.string.gmic_filter_ink_wash,
        previewDrawable = AppIconResources.drawable.it_icon_ink_wash,
        monochromeDrawable = AppIconResources.drawable.it_mono_ink_wash
    ),
    SoftRelief(
        title = R.string.app_icon_soft_relief,
        previewDrawable = AppIconResources.drawable.it_icon_soft_relief,
        monochromeDrawable = AppIconResources.drawable.it_mono_soft_relief
    ),
    Skylight(
        title = R.string.app_icon_skylight,
        previewDrawable = AppIconResources.drawable.it_icon_skylight,
        monochromeDrawable = AppIconResources.drawable.it_mono_skylight
    ),
    Hearts(
        title = R.string.collage_transition_hearts,
        previewDrawable = AppIconResources.drawable.it_icon_hearts,
        monochromeDrawable = AppIconResources.drawable.it_mono_hearts
    ),
    Mirage(
        title = R.string.app_icon_mirage,
        previewDrawable = AppIconResources.drawable.it_icon_mirage,
        monochromeDrawable = AppIconResources.drawable.it_mono_mirage
    ),
    Rainbow(
        title = R.string.rainbow,
        previewDrawable = AppIconResources.drawable.it_icon_rainbow,
        monochromeDrawable = AppIconResources.drawable.it_mono_rainbow
    ),
    Beach(
        title = R.string.gallery_category_beach,
        previewDrawable = AppIconResources.drawable.it_icon_beach,
        monochromeDrawable = AppIconResources.drawable.it_mono_beach
    ),
    Tulips(
        title = R.string.app_icon_tulips,
        previewDrawable = AppIconResources.drawable.it_icon_tulips,
        monochromeDrawable = AppIconResources.drawable.it_mono_tulips
    ),
    Sandstone(
        title = R.string.app_icon_sandstone,
        previewDrawable = AppIconResources.drawable.it_icon_sandstone,
        monochromeDrawable = AppIconResources.drawable.it_mono_sandstone
    ),
    Chinchilla(
        title = R.string.app_icon_chinchilla,
        previewDrawable = AppIconResources.drawable.it_icon_chinchilla,
        monochromeDrawable = AppIconResources.drawable.it_mono_chinchilla
    ),
    Cloister(
        title = R.string.app_icon_cloister,
        previewDrawable = AppIconResources.drawable.it_icon_cloister,
        monochromeDrawable = AppIconResources.drawable.it_mono_cloister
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
    Donuts(
        title = R.string.app_icon_donuts,
        previewDrawable = AppIconResources.drawable.it_icon_donuts,
        monochromeDrawable = AppIconResources.drawable.it_mono_donuts
    ),
    Igloo(
        title = R.string.app_icon_igloo,
        previewDrawable = AppIconResources.drawable.it_icon_igloo,
        monochromeDrawable = AppIconResources.drawable.it_mono_igloo
    ),
    SewingMachine(
        title = R.string.app_icon_sewing_machine,
        previewDrawable = AppIconResources.drawable.it_icon_sewing_machine,
        monochromeDrawable = AppIconResources.drawable.it_mono_sewing_machine
    ),
    Snow(
        title = R.string.snow,
        previewDrawable = AppIconResources.drawable.it_icon_snow,
        monochromeDrawable = AppIconResources.drawable.it_mono_snow
    ),
    Panda(
        title = R.string.app_icon_panda,
        previewDrawable = AppIconResources.drawable.it_icon_panda,
        monochromeDrawable = AppIconResources.drawable.it_mono_panda
    ),
    Parchment(
        title = R.string.app_icon_parchment,
        previewDrawable = AppIconResources.drawable.it_icon_parchment,
        monochromeDrawable = AppIconResources.drawable.it_mono_parchment
    ),
    DesertRuins(
        title = R.string.app_icon_desert_ruins,
        previewDrawable = AppIconResources.drawable.it_icon_desert_ruins,
        monochromeDrawable = AppIconResources.drawable.it_mono_desert_ruins
    ),
    Ducklings(
        title = R.string.app_icon_ducklings,
        previewDrawable = AppIconResources.drawable.it_icon_ducklings,
        monochromeDrawable = AppIconResources.drawable.it_mono_ducklings
    ),
    Popcorn(
        title = R.string.app_icon_popcorn,
        previewDrawable = AppIconResources.drawable.it_icon_popcorn,
        monochromeDrawable = AppIconResources.drawable.it_mono_popcorn
    ),
    Peach(
        title = R.string.app_icon_peach,
        previewDrawable = AppIconResources.drawable.it_icon_peach,
        monochromeDrawable = AppIconResources.drawable.it_mono_peach
    ),
    DryGarden(
        title = R.string.app_icon_dry_garden,
        previewDrawable = AppIconResources.drawable.it_icon_dry_garden,
        monochromeDrawable = AppIconResources.drawable.it_mono_dry_garden
    ),
    Deckle(
        title = R.string.texture_paper,
        previewDrawable = AppIconResources.drawable.it_icon_deckle,
        monochromeDrawable = AppIconResources.drawable.it_mono_deckle
    ),
    RoseGold(
        title = R.string.app_icon_rose_gold,
        previewDrawable = AppIconResources.drawable.it_icon_rose_gold,
        monochromeDrawable = AppIconResources.drawable.it_mono_rose_gold
    ),
    Houndstooth(
        title = R.string.texture_houndstooth,
        previewDrawable = AppIconResources.drawable.it_icon_houndstooth,
        monochromeDrawable = AppIconResources.drawable.it_mono_houndstooth
    ),
    Palmette(
        title = R.string.app_icon_palmette,
        previewDrawable = AppIconResources.drawable.it_icon_palmette,
        monochromeDrawable = AppIconResources.drawable.it_mono_palmette
    ),
    FlutedGlass(
        title = R.string.app_icon_fluted_glass,
        previewDrawable = AppIconResources.drawable.it_icon_fluted_glass,
        monochromeDrawable = AppIconResources.drawable.it_mono_fluted_glass
    ),
    SaltFlats(
        title = R.string.app_icon_salt_flats,
        previewDrawable = AppIconResources.drawable.it_icon_salt_flats,
        monochromeDrawable = AppIconResources.drawable.it_mono_salt_flats
    ),
    Terraces(
        title = R.string.app_icon_terraces,
        previewDrawable = AppIconResources.drawable.it_icon_terraces,
        monochromeDrawable = AppIconResources.drawable.it_mono_terraces
    ),
    Cirrus(
        title = R.string.app_icon_cirrus,
        previewDrawable = AppIconResources.drawable.it_icon_cirrus,
        monochromeDrawable = AppIconResources.drawable.it_mono_cirrus
    ),
    Headland(
        title = R.string.app_icon_headland,
        previewDrawable = AppIconResources.drawable.it_icon_headland,
        monochromeDrawable = AppIconResources.drawable.it_mono_headland
    ),
    CandyLand(
        title = R.string.app_icon_candy_land,
        previewDrawable = AppIconResources.drawable.it_icon_candy_land,
        monochromeDrawable = AppIconResources.drawable.it_mono_candy_land
    ),
    Kingfisher(
        title = R.string.app_icon_kingfisher,
        previewDrawable = AppIconResources.drawable.it_icon_kingfisher,
        monochromeDrawable = AppIconResources.drawable.it_mono_kingfisher
    ),
    Crane(
        title = R.string.app_icon_crane,
        previewDrawable = AppIconResources.drawable.it_icon_crane,
        monochromeDrawable = AppIconResources.drawable.it_mono_crane
    ),
    Puffin(
        title = R.string.app_icon_puffin,
        previewDrawable = AppIconResources.drawable.it_icon_puffin,
        monochromeDrawable = AppIconResources.drawable.it_mono_puffin
    ),
    Burger(
        title = R.string.app_icon_burger,
        previewDrawable = AppIconResources.drawable.it_icon_burger,
        monochromeDrawable = AppIconResources.drawable.it_mono_burger
    ),
    Crab(
        title = R.string.app_icon_crab,
        previewDrawable = AppIconResources.drawable.it_icon_crab,
        monochromeDrawable = AppIconResources.drawable.it_mono_crab
    ),
    Turtle(
        title = R.string.app_icon_turtle,
        previewDrawable = AppIconResources.drawable.it_icon_turtle,
        monochromeDrawable = AppIconResources.drawable.it_mono_turtle
    ),
    Squirrel(
        title = R.string.app_icon_squirrel,
        previewDrawable = AppIconResources.drawable.it_icon_squirrel,
        monochromeDrawable = AppIconResources.drawable.it_mono_squirrel
    ),
    Travertine(
        title = R.string.app_icon_travertine,
        previewDrawable = AppIconResources.drawable.it_icon_travertine,
        monochromeDrawable = AppIconResources.drawable.it_mono_travertine
    ),
    Thistle(
        title = R.string.app_icon_thistle,
        previewDrawable = AppIconResources.drawable.it_icon_thistle,
        monochromeDrawable = AppIconResources.drawable.it_mono_thistle
    ),
    Pumpkin(
        title = R.string.app_icon_pumpkin,
        previewDrawable = AppIconResources.drawable.it_icon_pumpkin,
        monochromeDrawable = AppIconResources.drawable.it_mono_pumpkin
    ),
    Seahorse(
        title = R.string.app_icon_seahorse,
        previewDrawable = AppIconResources.drawable.it_icon_seahorse,
        monochromeDrawable = AppIconResources.drawable.it_mono_seahorse
    ),
    SnowyCabin(
        title = R.string.app_icon_snowy_cabin,
        previewDrawable = AppIconResources.drawable.it_icon_snowy_cabin,
        monochromeDrawable = AppIconResources.drawable.it_mono_snowy_cabin
    ),
    Tulle(
        title = R.string.app_icon_tulle,
        previewDrawable = AppIconResources.drawable.it_icon_tulle,
        monochromeDrawable = AppIconResources.drawable.it_mono_tulle
    ),
    Hummingbird(
        title = R.string.app_icon_hummingbird,
        previewDrawable = AppIconResources.drawable.it_icon_hummingbird,
        monochromeDrawable = AppIconResources.drawable.it_mono_hummingbird
    ),
    Chameleon(
        title = R.string.app_icon_chameleon,
        previewDrawable = AppIconResources.drawable.it_icon_chameleon,
        monochromeDrawable = AppIconResources.drawable.it_mono_chameleon
    ),
    Frog(
        title = R.string.app_icon_frog,
        previewDrawable = AppIconResources.drawable.it_icon_frog,
        monochromeDrawable = AppIconResources.drawable.it_mono_frog
    ),
    Artichoke(
        title = R.string.app_icon_artichoke,
        previewDrawable = AppIconResources.drawable.it_icon_artichoke,
        monochromeDrawable = AppIconResources.drawable.it_mono_artichoke
    ),
    HandFan(
        title = R.string.app_icon_hand_fan,
        previewDrawable = AppIconResources.drawable.it_icon_hand_fan,
        monochromeDrawable = AppIconResources.drawable.it_mono_hand_fan
    ),
    Perfume(
        title = R.string.app_icon_perfume,
        previewDrawable = AppIconResources.drawable.it_icon_perfume,
        monochromeDrawable = AppIconResources.drawable.it_mono_perfume
    ),
    Harp(
        title = R.string.app_icon_harp,
        previewDrawable = AppIconResources.drawable.it_icon_harp,
        monochromeDrawable = AppIconResources.drawable.it_mono_harp
    ),
    Colonnade(
        title = R.string.app_icon_colonnade,
        previewDrawable = AppIconResources.drawable.it_icon_colonnade,
        monochromeDrawable = AppIconResources.drawable.it_mono_colonnade
    ),
    Amphora(
        title = R.string.app_icon_amphora,
        previewDrawable = AppIconResources.drawable.it_icon_amphora,
        monochromeDrawable = AppIconResources.drawable.it_mono_amphora
    ),
    Roadster(
        title = R.string.app_icon_roadster,
        previewDrawable = AppIconResources.drawable.it_icon_roadster,
        monochromeDrawable = AppIconResources.drawable.it_mono_roadster
    ),
    TajMahal(
        title = R.string.app_icon_taj_mahal,
        previewDrawable = AppIconResources.drawable.it_icon_taj_mahal,
        monochromeDrawable = AppIconResources.drawable.it_mono_taj_mahal
    ),
    Seashell(
        title = R.string.app_icon_seashell,
        previewDrawable = AppIconResources.drawable.it_icon_seashell,
        monochromeDrawable = AppIconResources.drawable.it_mono_seashell
    ),
    Cameo(
        title = R.string.app_icon_cameo,
        previewDrawable = AppIconResources.drawable.it_icon_cameo,
        monochromeDrawable = AppIconResources.drawable.it_mono_cameo
    ),
    Fountain(
        title = R.string.app_icon_fountain,
        previewDrawable = AppIconResources.drawable.it_icon_fountain,
        monochromeDrawable = AppIconResources.drawable.it_mono_fountain
    ),
    Giraffe(
        title = R.string.app_icon_giraffe,
        previewDrawable = AppIconResources.drawable.it_icon_giraffe,
        monochromeDrawable = AppIconResources.drawable.it_mono_giraffe
    ),
    Venus(
        title = R.string.app_icon_venus,
        previewDrawable = AppIconResources.drawable.it_icon_venus,
        monochromeDrawable = AppIconResources.drawable.it_mono_venus
    ),
    Astrolabe(
        title = R.string.app_icon_astrolabe,
        previewDrawable = AppIconResources.drawable.it_icon_astrolabe,
        monochromeDrawable = AppIconResources.drawable.it_mono_astrolabe
    ),
    OperaHouse(
        title = R.string.app_icon_opera_house,
        previewDrawable = AppIconResources.drawable.it_icon_opera_house,
        monochromeDrawable = AppIconResources.drawable.it_mono_opera_house
    ),
    FloatingIslands(
        title = R.string.app_icon_floating_islands,
        previewDrawable = AppIconResources.drawable.it_icon_floating_islands,
        monochromeDrawable = AppIconResources.drawable.it_mono_floating_islands
    ),
    BowTie(
        title = R.string.app_icon_bow_tie,
        previewDrawable = AppIconResources.drawable.it_icon_bow_tie,
        monochromeDrawable = AppIconResources.drawable.it_mono_bow_tie
    ),
    AncientAqueduct(
        title = R.string.app_icon_ancient_aqueduct,
        previewDrawable = AppIconResources.drawable.it_icon_ancient_aqueduct,
        monochromeDrawable = AppIconResources.drawable.it_mono_ancient_aqueduct
    ),
    Mouse(
        title = R.string.app_icon_mouse,
        previewDrawable = AppIconResources.drawable.it_icon_mouse,
        monochromeDrawable = AppIconResources.drawable.it_mono_mouse
    ),
    Cheese(
        title = R.string.app_icon_cheese,
        previewDrawable = AppIconResources.drawable.it_icon_cheese,
        monochromeDrawable = AppIconResources.drawable.it_mono_cheese
    ),
    RollerSkate(
        title = R.string.app_icon_roller_skate,
        previewDrawable = AppIconResources.drawable.it_icon_roller_skate,
        monochromeDrawable = AppIconResources.drawable.it_mono_roller_skate
    ),
    RicePaper(
        title = R.string.app_icon_rice_paper,
        previewDrawable = AppIconResources.drawable.it_icon_rice_paper,
        monochromeDrawable = AppIconResources.drawable.it_mono_rice_paper
    ),
    PalmIsland(
        title = R.string.app_icon_palm_island,
        previewDrawable = AppIconResources.drawable.it_icon_palm_island,
        monochromeDrawable = AppIconResources.drawable.it_mono_palm_island
    ),
    FriedEgg(
        title = R.string.app_icon_fried_egg,
        previewDrawable = AppIconResources.drawable.it_icon_fried_egg,
        monochromeDrawable = AppIconResources.drawable.it_mono_fried_egg
    ),
    Flamingo(
        title = R.string.app_icon_flamingo,
        previewDrawable = AppIconResources.drawable.it_icon_flamingo,
        monochromeDrawable = AppIconResources.drawable.it_mono_flamingo
    ),
    PaperPlane(
        title = R.string.app_icon_paper_plane,
        previewDrawable = AppIconResources.drawable.it_icon_paper_plane,
        monochromeDrawable = AppIconResources.drawable.it_mono_paper_plane
    ),
    WaterPistol(
        title = R.string.app_icon_water_pistol,
        previewDrawable = AppIconResources.drawable.it_icon_water_pistol,
        monochromeDrawable = AppIconResources.drawable.it_mono_water_pistol
    ),
    Slingshot(
        title = R.string.app_icon_slingshot,
        previewDrawable = AppIconResources.drawable.it_icon_slingshot,
        monochromeDrawable = AppIconResources.drawable.it_mono_slingshot
    ),
    BubbleTea(
        title = R.string.app_icon_bubble_tea,
        previewDrawable = AppIconResources.drawable.it_icon_bubble_tea,
        monochromeDrawable = AppIconResources.drawable.it_mono_bubble_tea
    ),
    Pizza(
        title = R.string.app_icon_pizza,
        previewDrawable = AppIconResources.drawable.it_icon_pizza,
        monochromeDrawable = AppIconResources.drawable.it_mono_pizza
    ),
    PencilShavings(
        title = R.string.app_icon_pencil_shavings,
        previewDrawable = AppIconResources.drawable.it_icon_pencil_shavings,
        monochromeDrawable = AppIconResources.drawable.it_mono_pencil_shavings
    ),
    FerrisWheel(
        title = R.string.app_icon_ferris_wheel,
        previewDrawable = AppIconResources.drawable.it_icon_ferris_wheel,
        monochromeDrawable = AppIconResources.drawable.it_mono_ferris_wheel
    ),
    Telephone(
        title = R.string.app_icon_telephone,
        previewDrawable = AppIconResources.drawable.it_icon_telephone,
        monochromeDrawable = AppIconResources.drawable.it_mono_telephone
    ),
    Piglet(
        title = R.string.app_icon_piglet,
        previewDrawable = AppIconResources.drawable.it_icon_piglet,
        monochromeDrawable = AppIconResources.drawable.it_mono_piglet
    ),
    Ruby(
        title = R.string.app_icon_ruby,
        previewDrawable = AppIconResources.drawable.it_icon_ruby,
        monochromeDrawable = AppIconResources.drawable.it_mono_ruby
    ),
    HotAirBalloon(
        title = R.string.app_icon_hot_air_balloon,
        previewDrawable = AppIconResources.drawable.it_icon_hot_air_balloon,
        monochromeDrawable = AppIconResources.drawable.it_mono_hot_air_balloon
    ),
    CloudPalace(
        title = R.string.app_icon_cloud_palace,
        previewDrawable = AppIconResources.drawable.it_icon_cloud_palace,
        monochromeDrawable = AppIconResources.drawable.it_mono_cloud_palace
    ),
    Lemonade(
        title = R.string.app_icon_lemonade,
        previewDrawable = AppIconResources.drawable.it_icon_lemonade,
        monochromeDrawable = AppIconResources.drawable.it_mono_lemonade
    ),
    ConstructionSet(
        title = R.string.app_icon_construction_set,
        previewDrawable = AppIconResources.drawable.it_icon_construction_set,
        monochromeDrawable = AppIconResources.drawable.it_mono_construction_set
    ),
    Bicycle(
        title = R.string.app_icon_bicycle,
        previewDrawable = AppIconResources.drawable.it_icon_bicycle,
        monochromeDrawable = AppIconResources.drawable.it_mono_bicycle
    ),
    Sewing(
        title = R.string.app_icon_sewing,
        previewDrawable = AppIconResources.drawable.it_icon_sewing,
        monochromeDrawable = AppIconResources.drawable.it_mono_sewing
    ),
    Croissant(
        title = R.string.app_icon_croissant,
        previewDrawable = AppIconResources.drawable.it_icon_croissant,
        monochromeDrawable = AppIconResources.drawable.it_mono_croissant
    ),
    FruitBasket(
        title = R.string.app_icon_fruit_basket,
        previewDrawable = AppIconResources.drawable.it_icon_fruit_basket,
        monochromeDrawable = AppIconResources.drawable.it_mono_fruit_basket
    ),
    Wedding(
        title = R.string.app_icon_wedding,
        previewDrawable = AppIconResources.drawable.it_icon_wedding,
        monochromeDrawable = AppIconResources.drawable.it_mono_wedding
    ),
    Taco(
        title = R.string.app_icon_taco,
        previewDrawable = AppIconResources.drawable.it_icon_taco,
        monochromeDrawable = AppIconResources.drawable.it_mono_taco
    ),
    Detective(
        title = R.string.app_icon_detective,
        previewDrawable = AppIconResources.drawable.it_icon_detective,
        monochromeDrawable = AppIconResources.drawable.it_mono_detective
    ),
    PaperQuilling(
        title = R.string.texture_paper_quilling,
        previewDrawable = AppIconResources.drawable.it_icon_paper_quilling,
        monochromeDrawable = AppIconResources.drawable.it_mono_paper_quilling
    ),
    Colosseum(
        title = R.string.app_icon_colosseum,
        previewDrawable = AppIconResources.drawable.it_icon_colosseum,
        monochromeDrawable = AppIconResources.drawable.it_mono_colosseum
    ),
    Opals(
        title = R.string.app_icon_opals,
        previewDrawable = AppIconResources.drawable.it_icon_opals,
        monochromeDrawable = AppIconResources.drawable.it_mono_opals
    ),
    Meerkat(
        title = R.string.app_icon_meerkat,
        previewDrawable = AppIconResources.drawable.it_icon_meerkat,
        monochromeDrawable = AppIconResources.drawable.it_mono_meerkat
    ),
    Watercolors(
        title = R.string.app_icon_watercolors,
        previewDrawable = AppIconResources.drawable.it_icon_watercolors,
        monochromeDrawable = AppIconResources.drawable.it_mono_watercolors
    ),
    Redwoods(
        title = R.string.app_icon_redwoods,
        previewDrawable = AppIconResources.drawable.it_icon_redwoods,
        monochromeDrawable = AppIconResources.drawable.it_mono_redwoods
    ),
    Pinboard(
        title = R.string.app_icon_pinboard,
        previewDrawable = AppIconResources.drawable.it_icon_pinboard,
        monochromeDrawable = AppIconResources.drawable.it_mono_pinboard
    ),
    Mittens(
        title = R.string.app_icon_mittens,
        previewDrawable = AppIconResources.drawable.it_icon_mittens,
        monochromeDrawable = AppIconResources.drawable.it_mono_mittens
    ),
    Diary(
        title = R.string.app_icon_diary,
        previewDrawable = AppIconResources.drawable.it_icon_diary,
        monochromeDrawable = AppIconResources.drawable.it_mono_diary
    ),
    Sundial(
        title = R.string.app_icon_sundial,
        previewDrawable = AppIconResources.drawable.it_icon_sundial,
        monochromeDrawable = AppIconResources.drawable.it_mono_sundial
    ),
    TeddyBear(
        title = R.string.app_icon_teddy_bear,
        previewDrawable = AppIconResources.drawable.it_icon_teddy_bear,
        monochromeDrawable = AppIconResources.drawable.it_mono_teddy_bear
    ),
    Ballet(
        title = R.string.app_icon_ballet,
        previewDrawable = AppIconResources.drawable.it_icon_ballet,
        monochromeDrawable = AppIconResources.drawable.it_mono_ballet
    ),
    Picnic(
        title = R.string.app_icon_picnic,
        previewDrawable = AppIconResources.drawable.it_icon_picnic,
        monochromeDrawable = AppIconResources.drawable.it_mono_picnic
    ),
    HayBales(
        title = R.string.app_icon_hay_bales,
        previewDrawable = AppIconResources.drawable.it_icon_hay_bales,
        monochromeDrawable = AppIconResources.drawable.it_mono_hay_bales
    ),
    Cottage(
        title = R.string.app_icon_cottage,
        previewDrawable = AppIconResources.drawable.it_icon_cottage,
        monochromeDrawable = AppIconResources.drawable.it_mono_cottage
    ),
    Eucalyptus(
        title = R.string.app_icon_eucalyptus,
        previewDrawable = AppIconResources.drawable.it_icon_eucalyptus,
        monochromeDrawable = AppIconResources.drawable.it_mono_eucalyptus
    ),
    Hamster(
        title = R.string.app_icon_hamster,
        previewDrawable = AppIconResources.drawable.it_icon_hamster,
        monochromeDrawable = AppIconResources.drawable.it_mono_hamster
    ),
    Dandelion(
        title = R.string.app_icon_dandelion,
        previewDrawable = AppIconResources.drawable.it_icon_dandelion,
        monochromeDrawable = AppIconResources.drawable.it_mono_dandelion
    ),
    Poppies(
        title = R.string.app_icon_poppies,
        previewDrawable = AppIconResources.drawable.it_icon_poppies,
        monochromeDrawable = AppIconResources.drawable.it_mono_poppies
    ),
    Snail(
        title = R.string.app_icon_snail,
        previewDrawable = AppIconResources.drawable.it_icon_snail,
        monochromeDrawable = AppIconResources.drawable.it_mono_snail
    ),
    Terns(
        title = R.string.app_icon_terns,
        previewDrawable = AppIconResources.drawable.it_icon_terns,
        monochromeDrawable = AppIconResources.drawable.it_mono_terns
    ),
    Alpaca(
        title = R.string.app_icon_alpaca,
        previewDrawable = AppIconResources.drawable.it_icon_alpaca,
        monochromeDrawable = AppIconResources.drawable.it_mono_alpaca
    ),
    Sketchbook(
        title = R.string.app_icon_sketchbook,
        previewDrawable = AppIconResources.drawable.it_icon_sketchbook,
        monochromeDrawable = AppIconResources.drawable.it_mono_sketchbook
    ),
    Drafting(
        title = R.string.app_icon_drafting,
        previewDrawable = AppIconResources.drawable.it_icon_drafting,
        monochromeDrawable = AppIconResources.drawable.it_mono_drafting
    ),
    Swallows(
        title = R.string.app_icon_swallows,
        previewDrawable = AppIconResources.drawable.it_icon_swallows,
        monochromeDrawable = AppIconResources.drawable.it_mono_swallows
    ),
    Koala(
        title = R.string.app_icon_koala,
        previewDrawable = AppIconResources.drawable.it_icon_koala,
        monochromeDrawable = AppIconResources.drawable.it_mono_koala
    ),
    Rangefinder(
        title = R.string.camera,
        previewDrawable = AppIconResources.drawable.it_icon_rangefinder,
        monochromeDrawable = AppIconResources.drawable.it_mono_rangefinder
    ),
    Monkey(
        title = R.string.app_icon_monkey,
        previewDrawable = AppIconResources.drawable.it_icon_monkey,
        monochromeDrawable = AppIconResources.drawable.it_mono_monkey
    ),
    RiceFields(
        title = R.string.app_icon_rice_fields,
        previewDrawable = AppIconResources.drawable.it_icon_rice_fields,
        monochromeDrawable = AppIconResources.drawable.it_mono_rice_fields
    ),
    Needlework(
        title = R.string.app_icon_needlework,
        previewDrawable = AppIconResources.drawable.it_icon_needlework,
        monochromeDrawable = AppIconResources.drawable.it_mono_needlework
    ),
    AlpineLake(
        title = R.string.app_icon_alpine_lake,
        previewDrawable = AppIconResources.drawable.it_icon_alpine_lake,
        monochromeDrawable = AppIconResources.drawable.it_mono_alpine_lake
    ),
    Palette(
        title = R.string.palette,
        previewDrawable = AppIconResources.drawable.it_icon_palette,
        monochromeDrawable = AppIconResources.drawable.it_mono_palette
    ),
    Atoll(
        title = R.string.app_icon_atoll,
        previewDrawable = AppIconResources.drawable.it_icon_atoll,
        monochromeDrawable = AppIconResources.drawable.it_mono_atoll
    ),
    Penguin(
        title = R.string.app_icon_penguin,
        previewDrawable = AppIconResources.drawable.it_icon_penguin,
        monochromeDrawable = AppIconResources.drawable.it_mono_penguin
    ),
    RoyalGarden(
        title = R.string.app_icon_royal_garden,
        previewDrawable = AppIconResources.drawable.it_icon_royal_garden,
        monochromeDrawable = AppIconResources.drawable.it_mono_royal_garden
    ),
    Snowdrifts(
        title = R.string.app_icon_snowdrifts,
        previewDrawable = AppIconResources.drawable.it_icon_snowdrifts,
        monochromeDrawable = AppIconResources.drawable.it_mono_snowdrifts
    ),
    HotSprings(
        title = R.string.app_icon_hot_springs,
        previewDrawable = AppIconResources.drawable.it_icon_hot_springs,
        monochromeDrawable = AppIconResources.drawable.it_mono_hot_springs
    ),
    FlyingFish(
        title = R.string.app_icon_flying_fish,
        previewDrawable = AppIconResources.drawable.it_icon_flying_fish,
        monochromeDrawable = AppIconResources.drawable.it_mono_flying_fish
    ),
    Delta(
        title = R.string.app_icon_delta,
        previewDrawable = AppIconResources.drawable.it_icon_delta,
        monochromeDrawable = AppIconResources.drawable.it_mono_delta
    ),
    Craters(
        title = R.string.app_icon_craters,
        previewDrawable = AppIconResources.drawable.it_icon_craters,
        monochromeDrawable = AppIconResources.drawable.it_mono_craters
    ),
    Harvest(
        title = R.string.app_icon_harvest,
        previewDrawable = AppIconResources.drawable.it_icon_harvest,
        monochromeDrawable = AppIconResources.drawable.it_mono_harvest
    ),
    Hedgehog(
        title = R.string.app_icon_hedgehog,
        previewDrawable = AppIconResources.drawable.it_icon_hedgehog,
        monochromeDrawable = AppIconResources.drawable.it_mono_hedgehog
    ),
    Wheat(
        title = R.string.app_icon_wheat,
        previewDrawable = AppIconResources.drawable.it_icon_wheat,
        monochromeDrawable = AppIconResources.drawable.it_mono_wheat
    ),
    Swan(
        title = R.string.app_icon_swan,
        previewDrawable = AppIconResources.drawable.it_icon_swan,
        monochromeDrawable = AppIconResources.drawable.it_mono_swan
    ),
    MagicWand(
        title = R.string.app_icon_magic_wand,
        previewDrawable = AppIconResources.drawable.it_icon_magic_wand,
        monochromeDrawable = AppIconResources.drawable.it_mono_magic_wand
    ),
    Bluebells(
        title = R.string.app_icon_bluebells,
        previewDrawable = AppIconResources.drawable.it_icon_bluebells,
        monochromeDrawable = AppIconResources.drawable.it_mono_bluebells
    ),
    SkyRail(
        title = R.string.app_icon_sky_rail,
        previewDrawable = AppIconResources.drawable.it_icon_sky_rail,
        monochromeDrawable = AppIconResources.drawable.it_mono_sky_rail
    ),
    Sloth(
        title = R.string.app_icon_sloth,
        previewDrawable = AppIconResources.drawable.it_icon_sloth,
        monochromeDrawable = AppIconResources.drawable.it_mono_sloth
    ),
    SpringBlossom(
        title = R.string.app_icon_spring_blossom,
        previewDrawable = AppIconResources.drawable.it_icon_spring_blossom,
        monochromeDrawable = AppIconResources.drawable.it_mono_spring_blossom
    ),
    SleepingBear(
        title = R.string.app_icon_sleeping_bear,
        previewDrawable = AppIconResources.drawable.it_icon_sleeping_bear,
        monochromeDrawable = AppIconResources.drawable.it_mono_sleeping_bear
    ),
    Cotton(
        title = R.string.app_icon_cotton,
        previewDrawable = AppIconResources.drawable.it_icon_cotton,
        monochromeDrawable = AppIconResources.drawable.it_mono_cotton
    ),
    Cookies(
        title = R.string.app_icon_cookies,
        previewDrawable = AppIconResources.drawable.it_icon_cookies,
        monochromeDrawable = AppIconResources.drawable.it_mono_cookies
    ),
    Carrot(
        title = R.string.app_icon_carrot,
        previewDrawable = AppIconResources.drawable.it_icon_carrot,
        monochromeDrawable = AppIconResources.drawable.it_mono_carrot
    ),
    Tea(
        title = R.string.app_icon_tea,
        previewDrawable = AppIconResources.drawable.it_icon_tea,
        monochromeDrawable = AppIconResources.drawable.it_mono_tea
    ),
    Flight(
        title = R.string.app_icon_flight,
        previewDrawable = AppIconResources.drawable.it_icon_flight,
        monochromeDrawable = AppIconResources.drawable.it_mono_flight
    ),
    Tennis(
        title = R.string.app_icon_tennis,
        previewDrawable = AppIconResources.drawable.it_icon_tennis,
        monochromeDrawable = AppIconResources.drawable.it_mono_tennis
    ),
    Violin(
        title = R.string.app_icon_violin,
        previewDrawable = AppIconResources.drawable.it_icon_violin,
        monochromeDrawable = AppIconResources.drawable.it_mono_violin
    ),
    Bakery(
        title = R.string.app_icon_bakery,
        previewDrawable = AppIconResources.drawable.it_icon_bakery,
        monochromeDrawable = AppIconResources.drawable.it_mono_bakery
    ),
    Hourglass(
        title = R.string.app_icon_hourglass,
        previewDrawable = AppIconResources.drawable.it_icon_hourglass,
        monochromeDrawable = AppIconResources.drawable.it_mono_hourglass
    ),
    HilltopVillage(
        title = R.string.app_icon_hilltop_village,
        previewDrawable = AppIconResources.drawable.it_icon_hilltop_village,
        monochromeDrawable = AppIconResources.drawable.it_mono_hilltop_village
    ),
    Paris(
        title = R.string.app_icon_paris,
        previewDrawable = AppIconResources.drawable.it_icon_paris,
        monochromeDrawable = AppIconResources.drawable.it_mono_paris
    ),
    Patio(
        title = R.string.app_icon_patio,
        previewDrawable = AppIconResources.drawable.it_icon_patio,
        monochromeDrawable = AppIconResources.drawable.it_mono_patio
    ),
    SealPup(
        title = R.string.app_icon_seal_pup,
        previewDrawable = AppIconResources.drawable.it_icon_seal_pup,
        monochromeDrawable = AppIconResources.drawable.it_mono_seal_pup
    ),
    Shoji(
        title = R.string.app_icon_shoji,
        previewDrawable = AppIconResources.drawable.it_icon_shoji,
        monochromeDrawable = AppIconResources.drawable.it_mono_shoji
    ),
    Pancakes(
        title = R.string.app_icon_pancakes,
        previewDrawable = AppIconResources.drawable.it_icon_pancakes,
        monochromeDrawable = AppIconResources.drawable.it_mono_pancakes
    ),
    Chick(
        title = R.string.app_icon_chick,
        previewDrawable = AppIconResources.drawable.it_icon_chick,
        monochromeDrawable = AppIconResources.drawable.it_mono_chick
    ),
    Pufferfish(
        title = R.string.app_icon_pufferfish,
        previewDrawable = AppIconResources.drawable.it_icon_pufferfish,
        monochromeDrawable = AppIconResources.drawable.it_mono_pufferfish
    ),
    Sunroom(
        title = R.string.app_icon_sunroom,
        previewDrawable = AppIconResources.drawable.it_icon_sunroom,
        monochromeDrawable = AppIconResources.drawable.it_mono_sunroom
    ),
    IcePop(
        title = R.string.app_icon_ice_pop,
        previewDrawable = AppIconResources.drawable.it_icon_ice_pop,
        monochromeDrawable = AppIconResources.drawable.it_mono_ice_pop
    ),
    Orchard(
        title = R.string.app_icon_orchard,
        previewDrawable = AppIconResources.drawable.it_icon_orchard,
        monochromeDrawable = AppIconResources.drawable.it_mono_orchard
    ),
    Fig(
        title = R.string.app_icon_fig,
        previewDrawable = AppIconResources.drawable.it_icon_fig,
        monochromeDrawable = AppIconResources.drawable.it_mono_fig
    ),
    Sundae(
        title = R.string.app_icon_sundae,
        previewDrawable = AppIconResources.drawable.it_icon_sundae,
        monochromeDrawable = AppIconResources.drawable.it_mono_sundae
    ),
    Quiver(
        title = R.string.app_icon_quiver,
        previewDrawable = AppIconResources.drawable.it_icon_quiver,
        monochromeDrawable = AppIconResources.drawable.it_mono_quiver
    ),
    Pistachio(
        title = R.string.app_icon_pistachio,
        previewDrawable = AppIconResources.drawable.it_icon_pistachio,
        monochromeDrawable = AppIconResources.drawable.it_mono_pistachio
    ),
    Porcelain(
        title = R.string.app_icon_porcelain,
        previewDrawable = AppIconResources.drawable.it_icon_porcelain,
        monochromeDrawable = AppIconResources.drawable.it_mono_porcelain
    ),
    Wildflowers(
        title = R.string.collage_transition_wildflowers,
        previewDrawable = AppIconResources.drawable.it_icon_wildflowers,
        monochromeDrawable = AppIconResources.drawable.it_mono_wildflowers
    ),
    Monochrome(
        title = R.string.monochrome,
        previewDrawable = AppIconResources.drawable.it_icon_monochrome,
        monochromeDrawable = AppIconResources.drawable.it_mono_monochrome
    ),
    Pineapple(
        title = R.string.app_icon_pineapple,
        previewDrawable = AppIconResources.drawable.it_icon_pineapple,
        monochromeDrawable = AppIconResources.drawable.it_mono_pineapple
    ),
    Chromatic(
        title = R.string.app_icon_chromatic,
        previewDrawable = AppIconResources.drawable.it_icon_chromatic,
        monochromeDrawable = AppIconResources.drawable.it_mono_chromatic
    );

    companion object {
        fun fromName(name: String?): AppIcon? = entries.find {
            it.name == name
        }
    }
}