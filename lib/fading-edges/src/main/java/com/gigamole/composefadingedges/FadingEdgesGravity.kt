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

import com.gigamole.composefadingedges.content.FadingEdgesContentType
import com.gigamole.composefadingedges.fill.FadingEdgesFillType

/**
 * The fading edges gravity for [fadingEdges].
 *
 * @see FadingEdgesContentType
 * @see FadingEdgesFillType
 * @see FadingEdgesGravity
 * @author GIGAMOLE
 */
enum class FadingEdgesGravity {

    /** The fading edges at the [Start] and [End] gravity. */
    All,

    /** The fading edge at the [Start] gravity. */
    Start,

    /** The fading edge at the [End] gravity. */
    End;

    /**
     * Util function to check whether the fading edge at the [Start] gravity.
     *
     * @return The indication whether the fading edge at the [Start] or not.
     */
    fun isStart(): Boolean = this == All || this == Start

    /**
     * Util function to check whether the fading edge at the [End] gravity.
     *
     * @return The indication whether the fading edge at the [End] or not.
     */
    fun isEnd(): Boolean = this == All || this == End
}