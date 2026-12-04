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

import com.t8rin.imagetoolbox.core.domain.model.GradientFill

data class AppBackground(
    val isEnabled: Boolean = false,
    val mode: Mode = Mode.Gradient,
    val gradient: GradientFill = GradientFill(angle = 90f),
    val photo: Photo = Photo.Coast,
    val customPhoto: String? = null,
    val transparency: Float = 0.6f,
    val blurRadius: Int = 0,
    val useBackgroundColors: Boolean = false
) {
    val hasBackgroundColors: Boolean
        get() = isEnabled && useBackgroundColors

    companion object {
        val BlurRadiusRange = 0..32
    }

    enum class Mode {
        Gradient, Photo
    }

    enum class Photo {
        Coast, Hills, Mountains, Forest, Sunset, Desert, Arctic, CherryBlossom, Aurora, Waterfall, Custom
    }
}