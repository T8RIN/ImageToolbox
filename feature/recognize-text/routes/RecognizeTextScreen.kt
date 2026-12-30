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

package com.t8rin.imagetoolbox.feature.recognize.text.presentation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Exif
import com.t8rin.imagetoolbox.core.resources.icons.FilePresent
import com.t8rin.imagetoolbox.core.resources.icons.Pdf
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecognizeTextScreen(
    @SerialName("dataType") override val type: Type? = null
) : Screen.Tool(
    id = 17,
    title = R.string.recognize_text,
    subtitle = R.string.recognize_text_sub
) {
    override val group get() = Group.Image
    override val order get() = 2
    override val simpleName get() = "Recognize_Text"
    override val icon get() = Icons.Outlined.TextSearch
    override val twoToneIcon get() = Icons.TwoTone.TextSearch
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_recognize_text)

    override fun ScreenInput.addScreens() {
        singleImage?.add(10, RecognizeTextScreen(Type.Extraction(firstUri)))
        multipleImages?.apply {
            add(14, RecognizeTextScreen(Type.WriteToFile(uris)))
            add(15, RecognizeTextScreen(Type.WriteToMetadata(uris)))
            add(16, RecognizeTextScreen(Type.WriteToSearchablePdf(uris)))
        }
    }

    @Serializable
    sealed class Type(
        @StringRes override val title: Int,
        @StringRes override val subtitle: Int
    ) : Screen.Mode {

        override val icon: ImageVector
            get() = when (this) {
                is Extraction -> Icons.Outlined.TextSearch
                is WriteToFile -> Icons.Outlined.FilePresent
                is WriteToMetadata -> Icons.Outlined.Exif
                is WriteToSearchablePdf -> Icons.Outlined.Pdf
            }

        @Serializable
        data class Extraction(
            val uri: Uri? = null
        ) : Type(
            title = R.string.recognize_text,
            subtitle = R.string.recognize_text_sub
        )

        @Serializable
        data class WriteToFile(
            val uris: List<Uri>? = null
        ) : Type(
            title = R.string.ocr_write_to_file,
            subtitle = R.string.ocr_write_to_file_sub
        )

        @Serializable
        data class WriteToMetadata(
            val uris: List<Uri>? = null
        ) : Type(
            title = R.string.ocr_write_to_metadata,
            subtitle = R.string.ocr_write_to_metadata_sub
        )

        @Serializable
        data class WriteToSearchablePdf(
            val uris: List<Uri>? = null
        ) : Type(
            title = R.string.ocr_write_to_searchable_pdf,
            subtitle = R.string.ocr_write_to_searchable_pdf_sub
        )

        companion object {
            val entries by lazy {
                listOf(
                    Extraction(),
                    WriteToFile(),
                    WriteToMetadata(),
                    WriteToSearchablePdf()
                )
            }
        }
    }
}