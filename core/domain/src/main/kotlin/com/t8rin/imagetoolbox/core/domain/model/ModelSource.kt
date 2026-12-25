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

package com.t8rin.imagetoolbox.core.domain.model

import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.imagetoolbox.core.resources.R

data class ModelSource(
    private val path: String,
    val license: ModelLicense
) {
    val url: String
        get() = if (path.startsWith("https://")) path else "$HF_ORIGIN/$path"
}

enum class ModelLicense(
    val title: String,
    val description: Int,
    val nonCommercial: Boolean = false
) {
    Apache("Apache 2.0", R.string.model_license_apache),
    MIT("MIT", R.string.model_license_mit),
    BSD3("BSD 3-Clause", R.string.model_license_bsd),
    GPL("GPL-3.0-only", R.string.model_license_gpl),
    WTFPL("WTFPL", R.string.model_license_unrestricted),
    CC0("CC0 1.0", R.string.model_license_unrestricted),
    Attribution("CC BY 4.0", R.string.model_license_by),
    AttributionShareAlike("CC BY-SA 4.0", R.string.model_license_by_sa),
    AttributionNonCommercial("CC BY-NC 4.0", R.string.model_license_by_nc, true),
    AttributionNonCommercialShareAlike("CC BY-NC-SA 4.0", R.string.model_license_by_nc_sa, true),
    ZeroDce("Zero-DCE++", R.string.model_license_academic, true),
    Bria("BRIA RMBG 1.4", R.string.model_license_bria, true),
    AGPL("AGPL-3.0", R.string.model_license_agpl),
    OpenRail("CreativeML Open RAIL-M", R.string.model_license_rail),
    OpenRailPlus("CreativeML Open RAIL++-M", R.string.model_license_rail),
    ChilloutMix("OpenRAIL + SD 1.5", R.string.model_license_rail),
    QteaMix("CC0 1.0 + SD 1.5", R.string.model_license_rail),
    FluxNonCommercial("FLUX Non-Commercial", R.string.model_license_flux, true),
    FluxKommunity("FLUX Kommunity", R.string.model_license_flux_kommunity),
    Krea("Krea 2 Community", R.string.model_license_krea),
    Qwen("Qwen Research", R.string.model_license_qwen, true)
}