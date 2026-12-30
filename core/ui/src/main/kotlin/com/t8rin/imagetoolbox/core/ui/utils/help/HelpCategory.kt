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

package com.t8rin.imagetoolbox.core.ui.utils.help

import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Brick
import com.t8rin.imagetoolbox.core.resources.icons.ExifEdit
import com.t8rin.imagetoolbox.core.resources.icons.Help
import com.t8rin.imagetoolbox.core.resources.icons.ImageConvert
import com.t8rin.imagetoolbox.core.resources.icons.Lightbulb
import com.t8rin.imagetoolbox.core.resources.icons.MultipleImageEdit
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Pdf
import com.t8rin.imagetoolbox.core.resources.icons.Settings
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary

enum class HelpCategory(
    val key: String,
    val title: Int,
    val subtitle: Int,
    val icon: ImageVector
) {
    GettingStarted(
        key = "getting-started",
        title = R.string.help_category_getting_started,
        subtitle = R.string.help_category_getting_started_sub,
        icon = Icons.Outlined.Lightbulb
    ),
    ImageEditing(
        key = "image-editing",
        title = R.string.help_category_image_editing,
        subtitle = R.string.help_category_image_editing_sub,
        icon = Icons.Outlined.MultipleImageEdit
    ),
    Filters(
        key = "filters",
        title = R.string.filters,
        subtitle = R.string.help_category_filters_subtitle,
        icon = Icons.Outlined.AutoFixHigh
    ),
    Textures(
        key = "textures",
        title = R.string.help_category_textures,
        subtitle = R.string.help_category_textures_sub,
        icon = Icons.Outlined.Brick
    ),
    FilesAndMetadata(
        key = "files-metadata",
        title = R.string.help_category_files_metadata,
        subtitle = R.string.help_category_files_metadata_sub,
        icon = Icons.Outlined.ExifEdit
    ),
    ImageFormats(
        key = "image-formats",
        title = R.string.help_category_image_formats,
        subtitle = R.string.help_category_image_formats_sub,
        icon = Icons.Outlined.ImageConvert
    ),
    PdfAndDocuments(
        key = "pdf-documents",
        title = R.string.help_category_pdf_documents,
        subtitle = R.string.help_category_pdf_documents_sub,
        icon = Icons.Outlined.Pdf
    ),
    VideoTools(
        key = "video-tools",
        title = R.string.video_tools,
        subtitle = R.string.video_tools_sub,
        icon = Icons.Outlined.VideoLibrary
    ),
    TextAndData(
        key = "text-data",
        title = R.string.help_category_text_data,
        subtitle = R.string.help_category_text_data_sub,
        icon = Icons.Outlined.TextSearch
    ),
    ColorTools(
        key = "color-tools",
        title = R.string.help_category_color_tools,
        subtitle = R.string.help_category_color_tools_sub,
        icon = Icons.Outlined.Palette
    ),
    AiTools(
        key = "ai-tools",
        title = R.string.help_category_ai_tools,
        subtitle = R.string.help_category_ai_tools_sub,
        icon = Icons.Outlined.Neurology
    ),
    AiModels(
        key = "ai-models",
        title = R.string.help_category_ai_models,
        subtitle = R.string.help_category_ai_models_sub,
        icon = Icons.Outlined.Neurology
    ),
    CreativeTools(
        key = "creative-tools",
        title = R.string.help_category_creative_tools,
        subtitle = R.string.help_category_creative_tools_sub,
        icon = Icons.Outlined.ImageConvert
    ),
    Customization(
        key = "customization",
        title = R.string.help_category_customization,
        subtitle = R.string.help_category_customization_sub,
        icon = Icons.Outlined.Settings
    ),
    Troubleshooting(
        key = "troubleshooting",
        title = R.string.help_category_troubleshooting,
        subtitle = R.string.help_category_troubleshooting_sub,
        icon = Icons.Outlined.Help
    )
}