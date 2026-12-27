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
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition

internal class VideoLookup(val resource: Int) : VideoEffect()

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.Amatorka::class,
    scale = 100
)
internal val AmatorkaFilter = VideoLookup(R.drawable.lookup_amatorka)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.BleachBypass::class,
    scale = 100
)
internal val BleachBypassFilter = VideoLookup(R.raw.lookup_bleach_bypass)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.Candlelight::class,
    scale = 100
)
internal val CandlelightFilter = VideoLookup(R.raw.lookup_candlelight)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.Celluloid::class,
    scale = 100
)
internal val CelluloidFilter = VideoLookup(R.raw.lookup_celluloid)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.Coffee::class,
    scale = 100
)
internal val CoffeeFilter = VideoLookup(R.raw.lookup_coffee)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.DropBlues::class,
    scale = 100
)
internal val DropBluesFilter = VideoLookup(R.raw.lookup_drop_blues)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.EdgyAmber::class,
    scale = 100
)
internal val EdgyAmberFilter = VideoLookup(R.raw.lookup_edgy_amber)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.FallColors::class,
    scale = 100
)
internal val FallColorsFilter = VideoLookup(R.raw.lookup_fall_colors)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.FilmStock50::class,
    scale = 100
)
internal val FilmStock50Filter = VideoLookup(R.raw.lookup_filmstock_50)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.FoggyNight::class,
    scale = 100
)
internal val FoggyNightFilter = VideoLookup(R.raw.lookup_foggy_night)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.GoldenForest::class,
    scale = 100
)
internal val GoldenForestFilter = VideoLookup(R.raw.lookup_golden_forest)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.Greenish::class,
    scale = 100
)
internal val GreenishFilter = VideoLookup(R.raw.lookup_greenish)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.Kodak::class,
    scale = 100
)
internal val KodakFilter = VideoLookup(R.raw.lookup_kodak)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.LUT512x512::class
)
internal val LUT512x512Filter = VideoLookup(R.drawable.lookup)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.MissEtikate::class,
    scale = 100
)
internal val MissEtikateFilter = VideoLookup(R.raw.lookup_miss_etikate)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.RetroYellow::class,
    scale = 100
)
internal val RetroYellowFilter = VideoLookup(R.raw.lookup_retro_yellow)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.SoftElegance::class,
    scale = 100
)
internal val SoftEleganceFilter = VideoLookup(R.raw.lookup_soft_elegance_1)

@VideoFilterDefinition(
    group = FilterGroups.LUT,
    filter = Filter.SoftEleganceVariant::class,
    scale = 100
)
internal val SoftEleganceVariantFilter = VideoLookup(R.drawable.lookup_soft_elegance_2)