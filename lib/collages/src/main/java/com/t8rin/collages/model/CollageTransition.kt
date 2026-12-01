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

package com.t8rin.collages.model

enum class CollageTransition {
    None,
    Smooth,
    Comic,
    Rgb,
    Hearts,
    Sparkles,
    Stars,
    Butterflies,
    Frosted,
    Ripple,
    Halftone,
    StainedGlass,
    TornPaper,
    LightLeak,
    Dissolve,
    Blinds,
    Brush,
    Honeycomb,
    Checkerboard,
    Chevron,
    Bubbles,
    Lightning,
    Pinwheel,
    Pixels,
    Scales,
    Jigsaw,
    Weave,
    Rings,
    Marble,
    Diamonds,
    Drips,
    Zipper,
    Filmstrip,
    Embroidery,
    NeonArc,
    Wildflowers,
    FilmBurn,
    Watercolor,
    LiquidGlass,
    Glitch,
    Cyanotype,
    Lace,
    BarbedWire,
    Pearls,
    Bamboo,
    Soundwave,
    Thermal,
    Lenticular,
    PhotoNegative,
    Tusche,
    AnamorphicFlare
}

internal val CollageTransition.blendFraction: Float
    get() = when (this) {
        // These materials form the dividing edge between the photos.
        CollageTransition.None, CollageTransition.TornPaper, CollageTransition.Zipper,
        CollageTransition.BarbedWire, CollageTransition.Pearls, CollageTransition.Bamboo -> 0f

        CollageTransition.NeonArc, CollageTransition.Soundwave, CollageTransition.Comic,
        CollageTransition.Rgb, CollageTransition.Ripple, CollageTransition.LiquidGlass,
        CollageTransition.Cyanotype, CollageTransition.Lenticular, CollageTransition.Tusche -> .32f

        CollageTransition.Thermal -> .4f
        CollageTransition.PhotoNegative, CollageTransition.Glitch, CollageTransition.Lace -> .45f
        CollageTransition.Halftone, CollageTransition.StainedGlass, CollageTransition.Embroidery -> .65f
        else -> 1f
    }