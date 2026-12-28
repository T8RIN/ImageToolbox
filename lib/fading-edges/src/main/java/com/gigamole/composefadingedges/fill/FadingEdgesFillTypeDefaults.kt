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

package com.gigamole.composefadingedges.fill

import androidx.compose.ui.graphics.Color

/**
 * The default values for [FadingEdgesFillType].
 *
 * @author GIGAMOLE
 */
object FadingEdgesFillTypeDefaults {

    /**
     * The default fading edges fill gradient stops. Range from 0.0F to 1.0F.
     *
     * @see SecondStopAlpha
     */
    val FillStops: Triple<Float, Float, Float> = Triple(
        first = 0.0F,
        second = 0.5F,
        third = 1.0F
    )

    /**
     * The default fading edges second stop alpha. Range from 0.0F to 1.0F.
     *
     * @see SecondStopAlpha
     */
    const val SecondStopAlpha: Float = 0.5F

    /** The default values for [FadingEdgesFillType.FadeColor]. */
    object FadeColor {

        /** The default fading edges fill gradient color. */
        val FadeColor: Color = Color.White
    }
}