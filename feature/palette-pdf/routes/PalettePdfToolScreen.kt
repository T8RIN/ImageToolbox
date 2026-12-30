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

package com.t8rin.imagetoolbox.feature.palette_pdf.presentation

import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.PaletteSwatch
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.palette.PaletteFormat
import kotlinx.serialization.Serializable

@Serializable
data class PalettePdfToolScreen(
    val uri: Uri? = null,
    val isPaletteFile: Boolean? = null,
    val paletteFormat: String? = null
) : Screen.Tool(
    id = 74,
    title = R.string.palette_pdf,
    subtitle = R.string.palette_pdf_sub
) {
    override val group get() = Group.Pdf
    override val order get() = 28
    override val simpleName get() = "Palette_PDF"
    override val icon get() = Icons.Outlined.PaletteSwatch
    override val twoToneIcon get() = Icons.TwoTone.PaletteSwatch
    override val searchKeywordsRes
        get() = listOf(
            R.string.palette_pdf_show_names,
            R.string.palette_pdf_show_hex,
            R.string.palette_pdf_color_spacing,
            R.string.palette_pdf_page_margin
        )
    override val replaceOnNavigate get() = false

    override fun ScreenInput.addScreens() {
        if (!includeAllModes) return

        if (extraDataType == null || extraDataType == ExtraDataType.File &&
            PaletteFormat.matchingFilename(firstUri?.filename().orEmpty()).any {
                it != PaletteFormat.IMAGE
            }
        ) {
            extra.add(1, PalettePdfToolScreen(firstUri))
        }
    }
}