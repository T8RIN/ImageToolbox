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

package com.gigamole.composefadingedges

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gigamole.composefadingedges.fill.FadingEdgesFillType

/**
 * The default values for [fadingEdges].
 *
 * @see FadingEdgesGravity
 * @see FadingEdgesFillType
 * @author GIGAMOLE
 */
object FadingEdgesDefaults {

    /** The default fading edges [FadingEdgesGravity]. */
    val Gravity: FadingEdgesGravity = FadingEdgesGravity.All

    /** The default fading edges length. */
    val Length: Dp = 16.dp

    /** The default fading edges [FadingEdgesFillType]. */
    val FillType: FadingEdgesFillType = FadingEdgesFillType.FadeClip()

    /**
     * Determines whether the [horizontalFadingEdges] and horizontal text marquee should be automatically aligned in the layout process (due to the additional text
     * paddings for a correct fading edges drawing).
     *
     * @see marqueeHorizontalFadingEdges
     */
    const val IsMarqueeAutoLayout: Boolean = true

    /**
     * Determines whether the [horizontalFadingEdges] and horizontal text marquee should apply paddings paddings according to the gravity and length.
     *
     * @see marqueeHorizontalFadingEdges
     */
    const val IsMarqueeAutoPadding: Boolean = true

}