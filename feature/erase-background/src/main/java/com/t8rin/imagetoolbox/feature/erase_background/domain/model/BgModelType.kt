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

package com.t8rin.imagetoolbox.feature.erase_background.domain.model

import com.t8rin.imagetoolbox.core.domain.utils.Flavor

enum class BgModelType(
    val title: String,
    val recommendedRamGb: Int? = null
) {
    MlKit("MlKit"),
    U2NetP("U2NetP", 2),
    Selfie("Selfie"),
    U2Net("U2Net", 3),
    RMBG("RMBG", 3),
    InSPyReNet("InSPyReNet", 6),
    BiRefNetTiny("BiRefNet", 8),
    ISNet("ISNet", 4),
    YOLO("YOLO", 4),
    MODNet("MODNet", 2),
    MobileSAM("MobileSAM", 4);

    companion object {
        val Default = if (Flavor.isFoss()) U2NetP else MlKit
    }
}