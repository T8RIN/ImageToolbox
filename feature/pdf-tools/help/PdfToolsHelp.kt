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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.BatchPrediction
import com.t8rin.imagetoolbox.core.resources.icons.Bolt
import com.t8rin.imagetoolbox.core.resources.icons.BubbleDelete
import com.t8rin.imagetoolbox.core.resources.icons.Build
import com.t8rin.imagetoolbox.core.resources.icons.Compare
import com.t8rin.imagetoolbox.core.resources.icons.Counter
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.DarkMode
import com.t8rin.imagetoolbox.core.resources.icons.DeleteSweep
import com.t8rin.imagetoolbox.core.resources.icons.Draw
import com.t8rin.imagetoolbox.core.resources.icons.FilterBAndW
import com.t8rin.imagetoolbox.core.resources.icons.FindInPage
import com.t8rin.imagetoolbox.core.resources.icons.FolderZip
import com.t8rin.imagetoolbox.core.resources.icons.GridOn
import com.t8rin.imagetoolbox.core.resources.icons.HouseholdSupplies
import com.t8rin.imagetoolbox.core.resources.icons.ImageCombine
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.resources.icons.KeyVariant
import com.t8rin.imagetoolbox.core.resources.icons.Manga
import com.t8rin.imagetoolbox.core.resources.icons.Panorama
import com.t8rin.imagetoolbox.core.resources.icons.Pdf
import com.t8rin.imagetoolbox.core.resources.icons.Preview
import com.t8rin.imagetoolbox.core.resources.icons.Print
import com.t8rin.imagetoolbox.core.resources.icons.Rotate90Cw
import com.t8rin.imagetoolbox.core.resources.icons.Scanner
import com.t8rin.imagetoolbox.core.resources.icons.ShieldLock
import com.t8rin.imagetoolbox.core.resources.icons.SplitAlt
import com.t8rin.imagetoolbox.core.resources.icons.Stylus
import com.t8rin.imagetoolbox.core.resources.icons.SwapVerticalCircle
import com.t8rin.imagetoolbox.core.resources.icons.TagText
import com.t8rin.imagetoolbox.core.resources.icons.Unarchive
import com.t8rin.imagetoolbox.core.resources.icons.WatermarkAlt
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.formatTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object PdfToolsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 2,
            id = "pdf-compression",
            title = R.string.compress_pdf,
            subtitle = R.string.help_tip_pdf_compression_subtitle,
            icon = Icons.Outlined.Bolt,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Compress(),
            description = R.string.help_tip_pdf_compression_description,
            steps = listOf(
                R.string.help_tip_pdf_compression_step_1,
                R.string.help_tip_pdf_compression_step_2,
                R.string.help_tip_pdf_compression_step_3
            )
        ),
        tip(
            order = 3,
            id = "pdf-annotation-cleanup",
            title = R.string.remove_annotations,
            subtitle = R.string.help_tip_pdf_annotation_cleanup_subtitle,
            icon = Icons.Outlined.BubbleDelete,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.RemoveAnnotations(),
            description = R.string.help_tip_pdf_annotation_cleanup_description,
            steps = listOf(
                R.string.help_tip_pdf_annotation_cleanup_step_1,
                R.string.help_tip_pdf_annotation_cleanup_step_2,
                R.string.help_tip_pdf_annotation_cleanup_step_3
            )
        ),
        tip(
            order = 85,
            id = "pdf-hub",
            title = R.string.help_tip_pdf_hub_title,
            subtitle = R.string.help_tip_pdf_hub_subtitle,
            icon = Icons.Outlined.Pdf,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen,
            pageTitle = R.string.help_tip_pdf_hub_page_title,
            description = R.string.help_tip_pdf_hub_description,
            steps = listOf(
                R.string.help_tip_pdf_hub_step_1,
                R.string.help_tip_pdf_hub_step_2,
                R.string.help_tip_pdf_hub_step_3
            )
        ),
        tip(
            order = 86,
            id = "pdf-batch",
            title = R.string.help_tip_pdf_batch_title,
            subtitle = R.string.help_tip_pdf_batch_subtitle,
            icon = Icons.Outlined.BatchPrediction,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen,
            description = R.string.help_tip_pdf_batch_description,
            steps = listOf(
                R.string.help_tip_pdf_batch_step_1,
                R.string.help_tip_pdf_batch_step_2,
                R.string.help_tip_pdf_batch_step_3
            )
        ),
        HelpTip(
            order = 87,
            id = "images-to-pdf",
            title = R.string.help_tip_images_to_pdf_title,
            subtitle = R.string.help_tip_images_to_pdf_subtitle,
            icon = Icons.Outlined.Scanner,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.ImagesToPdf(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_images_to_pdf_page_title,
                    description = R.string.help_tip_images_to_pdf_description,
                    steps = listOf(
                        R.string.help_tip_images_to_pdf_step_1,
                        R.string.help_tip_images_to_pdf_step_2,
                        R.string.help_tip_images_to_pdf_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_images_to_pdf_page_2_title,
                    description = R.string.help_tip_images_to_pdf_page_2_description,
                    steps = listOf(
                        R.string.help_tip_images_to_pdf_page_2_step_1,
                        R.string.help_tip_images_to_pdf_page_2_step_2,
                        R.string.help_tip_images_to_pdf_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 88,
            id = "pdf-page-size-margins",
            title = R.string.help_tip_pdf_page_size_margins_title,
            subtitle = R.string.help_tip_pdf_page_size_margins_subtitle,
            icon = Icons.Outlined.Pdf,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen,
            pageTitle = R.string.help_tip_pdf_page_size_margins_page_title,
            description = R.string.help_tip_pdf_page_size_margins_description,
            steps = listOf(
                R.string.help_tip_pdf_page_size_margins_step_1,
                R.string.help_tip_pdf_page_size_margins_step_2,
                R.string.help_tip_pdf_page_size_margins_step_3
            )
        ),
        HelpTip(
            order = 91,
            id = "pdf-protection",
            title = R.string.help_tip_pdf_protection_title,
            subtitle = R.string.help_tip_pdf_protection_subtitle,
            icon = Icons.Outlined.ShieldLock,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen,
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_protection_page_title,
                    description = R.string.help_tip_pdf_protection_description,
                    steps = listOf(
                        R.string.help_tip_pdf_protection_step_1,
                        R.string.help_tip_pdf_protection_step_2,
                        R.string.help_tip_pdf_protection_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_pdf_protection_page_2_title,
                    description = R.string.help_tip_pdf_protection_page_2_description,
                    steps = listOf(
                        R.string.help_tip_pdf_protection_page_2_step_1,
                        R.string.help_tip_pdf_protection_page_2_step_2,
                        R.string.help_tip_pdf_protection_page_2_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 92,
            id = "pdf-page-organization",
            title = R.string.help_tip_pdf_page_organization_title,
            subtitle = R.string.help_tip_pdf_page_organization_subtitle,
            icon = Icons.Outlined.SwapVerticalCircle,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen,
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_page_organization_page_title,
                    description = R.string.help_tip_pdf_page_organization_description,
                    steps = listOf(
                        R.string.help_tip_pdf_page_organization_step_1,
                        R.string.help_tip_pdf_page_organization_step_2,
                        R.string.help_tip_pdf_page_organization_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_pdf_page_organization_page_2_title,
                    description = R.string.help_tip_pdf_page_organization_page_2_description,
                    steps = listOf(
                        R.string.help_tip_pdf_page_organization_page_2_step_1,
                        R.string.help_tip_pdf_page_organization_page_2_step_2,
                        R.string.help_tip_pdf_page_organization_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 93,
            id = "pdf-annotations",
            title = R.string.help_tip_pdf_annotations_title,
            subtitle = R.string.help_tip_pdf_annotations_subtitle,
            icon = Icons.Outlined.BubbleDelete,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen,
            pageTitle = R.string.help_tip_pdf_annotations_page_title,
            description = R.string.help_tip_pdf_annotations_description,
            steps = listOf(
                R.string.help_tip_pdf_annotations_step_1,
                R.string.help_tip_pdf_annotations_step_2,
                R.string.help_tip_pdf_annotations_step_3
            )
        ),
        tip(
            order = 94,
            id = "pdf-optimize-repair",
            title = R.string.help_tip_pdf_optimize_repair_title,
            subtitle = R.string.help_tip_pdf_optimize_repair_subtitle,
            icon = Icons.Outlined.Pdf,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen,
            pageTitle = R.string.help_tip_pdf_optimize_repair_page_title,
            description = R.string.help_tip_pdf_optimize_repair_description,
            steps = listOf(
                R.string.help_tip_pdf_optimize_repair_step_1,
                R.string.help_tip_pdf_optimize_repair_step_2,
                R.string.help_tip_pdf_optimize_repair_step_3
            )
        ),
        tip(
            order = 95,
            id = "pdf-extract-images",
            title = R.string.help_tip_pdf_extract_images_title,
            subtitle = R.string.help_tip_pdf_extract_images_subtitle,
            icon = Icons.Outlined.Unarchive,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.ExtractImages(),
            pageTitle = R.string.help_tip_pdf_extract_images_page_title,
            description = R.string.help_tip_pdf_extract_images_description,
            steps = listOf(
                R.string.help_tip_pdf_extract_images_step_1,
                R.string.help_tip_pdf_extract_images_step_2,
                R.string.help_tip_pdf_extract_images_step_3
            )
        ),
        tip(
            order = 96,
            id = "pdf-metadata-flatten-print",
            title = R.string.help_tip_pdf_metadata_flatten_print_title,
            subtitle = R.string.help_tip_pdf_metadata_flatten_print_subtitle,
            icon = Icons.Outlined.TagText,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Metadata(),
            pageTitle = R.string.help_tip_pdf_metadata_flatten_print_page_title,
            description = R.string.help_tip_pdf_metadata_flatten_print_description,
            steps = listOf(
                R.string.help_tip_pdf_metadata_flatten_print_step_1,
                R.string.help_tip_pdf_metadata_flatten_print_step_2,
                R.string.help_tip_pdf_metadata_flatten_print_step_3
            )
        ),
        HelpTip(
            order = 177,
            id = "pdf-comparison",
            title = R.string.help_tip_pdf_comparison_title,
            subtitle = R.string.help_tip_pdf_comparison_subtitle,
            icon = Icons.Outlined.Compare,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.ComparePdf(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_comparison_page_title,
                    description = R.string.help_tip_pdf_comparison_description,
                    steps = listOf(
                        R.string.help_tip_pdf_comparison_step_1,
                        R.string.help_tip_pdf_comparison_step_2,
                        R.string.help_tip_pdf_comparison_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 178,
            id = "pdf-page-resizing",
            title = R.string.help_tip_pdf_page_resizing_title,
            subtitle = R.string.help_tip_pdf_page_resizing_subtitle,
            icon = Icons.Outlined.ImageResize,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.ResizePdfPages(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_page_resizing_page_title,
                    description = R.string.help_tip_pdf_page_resizing_description,
                    steps = listOf(
                        R.string.help_tip_pdf_page_resizing_step_1,
                        R.string.help_tip_pdf_page_resizing_modes,
                        R.string.help_tip_pdf_page_resizing_step_2,
                        R.string.help_tip_pdf_page_resizing_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 179,
            id = "pdf-sanitizing",
            title = R.string.help_tip_pdf_sanitizing_title,
            subtitle = R.string.help_tip_pdf_sanitizing_subtitle,
            icon = Icons.Outlined.HouseholdSupplies,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.SanitizePdf(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_sanitizing_page_title,
                    description = R.string.help_tip_pdf_sanitizing_description,
                    steps = listOf(
                        R.string.help_tip_pdf_sanitizing_step_1,
                        R.string.help_tip_pdf_sanitizing_step_2,
                        R.string.help_tip_pdf_sanitizing_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 180,
            id = "pdf-contact-sheets",
            title = R.string.help_tip_pdf_contact_sheets_title,
            subtitle = R.string.help_tip_pdf_contact_sheets_subtitle,
            icon = Icons.Outlined.GridOn,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.PdfContactSheet(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_contact_sheets_page_title,
                    description = R.string.help_tip_pdf_contact_sheets_description,
                    steps = listOf(
                        R.string.help_tip_pdf_contact_sheets_step_1,
                        R.string.help_tip_pdf_contact_sheets_step_2,
                        R.string.help_tip_pdf_contact_sheets_captions,
                        R.string.help_tip_pdf_contact_sheets_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 181,
            id = "pdf-dark-reading",
            title = R.string.help_tip_pdf_dark_reading_title,
            subtitle = R.string.help_tip_pdf_dark_reading_subtitle,
            icon = Icons.Outlined.DarkMode,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.DarkMode(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_dark_reading_page_title,
                    description = R.string.help_tip_pdf_dark_reading_description,
                    steps = listOf(
                        R.string.help_tip_pdf_dark_reading_step_1,
                        R.string.help_tip_pdf_dark_reading_step_2,
                        R.string.help_tip_pdf_dark_reading_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 182,
            id = "pdf-image-extraction",
            title = R.string.help_tip_pdf_image_extraction_title,
            subtitle = R.string.help_tip_pdf_image_extraction_subtitle,
            icon = Icons.Outlined.ArtTrack,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.ExtractPages(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_pdf_image_extraction_page_title,
                    description = R.string.help_tip_pdf_image_extraction_description,
                    steps = listOf(
                        R.string.help_tip_pdf_image_extraction_step_1,
                        R.string.help_tip_pdf_image_extraction_step_2,
                        R.string.help_tip_pdf_image_extraction_step_3
                    )
                )
            )
        ),
        tip(
            order = 191,
            id = "pdf-merge",
            title = R.string.merge_pdf,
            subtitle = R.string.merge_pdf_sub,
            icon = Icons.Rounded.ImageCombine,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Merge(),
            description = R.string.help_tip_pdf_merge_description,
            steps = listOf(
                R.string.help_tip_pdf_merge_step_1,
                R.string.help_tip_pdf_merge_step_2,
                R.string.help_tip_pdf_merge_step_3
            )
        ),
        tip(
            order = 192,
            id = "pdf-split-selection",
            title = R.string.split_pdf,
            subtitle = R.string.split_pdf_sub,
            icon = Icons.Outlined.SplitAlt,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Split(),
            description = R.string.help_tip_pdf_split_selection_description,
            steps = listOf(
                R.string.help_tip_pdf_split_selection_step_1,
                R.string.help_tip_pdf_split_selection_step_2,
                R.string.help_tip_pdf_split_selection_step_3
            )
        ),
        tip(
            order = 193,
            id = "pdf-remove-pages",
            title = R.string.remove_pages_pdf,
            subtitle = R.string.remove_pages_pdf_sub,
            icon = Icons.Outlined.DeleteSweep,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.RemovePages(),
            description = R.string.help_tip_pdf_remove_pages_description,
            steps = listOf(
                R.string.help_tip_pdf_remove_pages_step_1,
                R.string.help_tip_pdf_remove_pages_step_2,
                R.string.help_tip_pdf_remove_pages_step_3
            )
        ),
        tip(
            order = 194,
            id = "pdf-rearrange",
            title = R.string.rearrange_pdf,
            subtitle = R.string.rearrange_pdf_sub,
            icon = Icons.Outlined.SwapVerticalCircle,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Rearrange(),
            description = R.string.help_tip_pdf_rearrange_description,
            steps = listOf(
                R.string.help_tip_pdf_rearrange_step_1,
                R.string.help_tip_pdf_rearrange_step_2,
                R.string.help_tip_pdf_rearrange_step_3
            )
        ),
        tip(
            order = 195,
            id = "pdf-rotate-pages",
            title = R.string.rotate_pdf,
            subtitle = R.string.rotate_pdf_sub,
            icon = Icons.Outlined.Rotate90Cw,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Rotate(),
            description = R.string.help_tip_pdf_rotate_pages_description,
            steps = listOf(
                R.string.help_tip_pdf_rotate_pages_step_1,
                R.string.help_tip_pdf_rotate_pages_step_2,
                R.string.help_tip_pdf_rotate_pages_step_3
            )
        ),
        tip(
            order = 196,
            id = "pdf-crop-pages",
            title = R.string.crop_pdf,
            subtitle = R.string.crop_pdf_sub,
            icon = Icons.Rounded.CropSmall,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Crop(),
            description = R.string.help_tip_pdf_crop_pages_description,
            steps = listOf(
                R.string.help_tip_pdf_crop_pages_step_1,
                R.string.help_tip_pdf_crop_pages_step_2,
                R.string.help_tip_pdf_crop_pages_step_3
            )
        ),
        tip(
            order = 197,
            id = "pdf-page-numbers",
            title = R.string.page_numbers,
            subtitle = R.string.page_numbers_sub,
            icon = Icons.Outlined.Counter,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.PageNumbers(),
            description = R.string.help_tip_pdf_page_numbers_description,
            steps = listOf(
                R.string.help_tip_pdf_page_numbers_step_1,
                R.string.help_tip_pdf_page_numbers_step_2,
                R.string.help_tip_pdf_page_numbers_step_3
            )
        ),
        tip(
            order = 198,
            id = "pdf-text-watermark",
            title = R.string.watermark_pdf,
            subtitle = R.string.watermark_pdf_sub,
            icon = Icons.Outlined.WatermarkAlt,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Watermark(),
            description = R.string.help_tip_pdf_text_watermark_description,
            steps = listOf(
                R.string.help_tip_pdf_text_watermark_step_1,
                R.string.help_tip_pdf_text_watermark_step_2,
                R.string.help_tip_pdf_text_watermark_step_3
            )
        ),
        tip(
            order = 199,
            id = "pdf-markup",
            title = R.string.pdf_markup,
            subtitle = R.string.pdf_markup_sub,
            icon = Icons.Outlined.Draw,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Markup(),
            steps = listOf(
                R.string.help_tip_pdf_markup_step_1,
                R.string.help_tip_pdf_markup_step_2
            )
        ),
        tip(
            order = 200,
            id = "pdf-visible-signature",
            title = R.string.signature,
            subtitle = R.string.signature_sub,
            icon = Icons.Outlined.Stylus,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Signature(),
            description = R.string.help_tip_pdf_visible_signature_description,
            steps = listOf(
                R.string.help_tip_pdf_visible_signature_step_1,
                R.string.help_tip_pdf_visible_signature_draw,
                R.string.help_tip_pdf_visible_signature_step_2,
                R.string.help_tip_pdf_visible_signature_step_3
            )
        ),
        tip(
            order = 201,
            id = "pdf-password-protection",
            title = R.string.protect_pdf,
            subtitle = R.string.protect_pdf_sub,
            icon = Icons.Outlined.ShieldLock,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Protect(),
            description = R.string.help_tip_pdf_password_protection_description,
            steps = listOf(
                R.string.help_tip_pdf_password_protection_step_1,
                R.string.help_tip_pdf_password_protection_step_2,
                R.string.help_tip_pdf_password_protection_step_3
            )
        ),
        tip(
            order = 202,
            id = "pdf-unlock-password",
            title = R.string.unlock_pdf,
            subtitle = R.string.unlock_pdf_sub,
            icon = Icons.Outlined.KeyVariant,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Unlock(),
            description = R.string.help_tip_pdf_unlock_password_description,
            steps = listOf(
                R.string.help_tip_pdf_unlock_password_step_1,
                R.string.help_tip_pdf_unlock_password_step_2,
                R.string.help_tip_pdf_unlock_password_step_3
            )
        ),
        tip(
            order = 203,
            id = "pdf-grayscale-images",
            title = R.string.grayscale,
            subtitle = R.string.grayscale_pdf_sub,
            icon = Icons.Rounded.FilterBAndW,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Grayscale(),
            description = R.string.help_tip_pdf_grayscale_images_description,
            steps = listOf(
                R.string.help_tip_pdf_grayscale_images_step_1,
                R.string.help_tip_pdf_grayscale_images_step_2,
                R.string.help_tip_pdf_grayscale_images_step_3
            )
        ),
        tip(
            order = 204,
            id = "pdf-repair-structure",
            title = R.string.repair_pdf,
            subtitle = R.string.repair_pdf_sub,
            icon = Icons.Outlined.Build,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Repair(),
            description = R.string.help_tip_pdf_repair_structure_description,
            steps = listOf(
                R.string.help_tip_pdf_repair_structure_step_1,
                R.string.help_tip_pdf_repair_structure_step_2,
                R.string.help_tip_pdf_repair_structure_step_3
            )
        ),
        tip(
            order = 205,
            id = "pdf-flatten-pages",
            title = R.string.flatten_pdf,
            subtitle = R.string.flatten_pdf_sub,
            icon = Icons.Outlined.Panorama,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Flatten(),
            description = R.string.help_tip_pdf_flatten_pages_description,
            steps = listOf(
                R.string.help_tip_pdf_flatten_pages_step_1,
                R.string.help_tip_pdf_flatten_pages_step_2,
                R.string.help_tip_pdf_flatten_pages_step_3
            )
        ),
        tip(
            order = 206,
            id = "pdf-split-zip",
            title = R.string.zip_pdf,
            subtitle = R.string.zip_pdf_sub,
            icon = Icons.Outlined.FolderZip,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.ZipConvert(),
            description = R.string.help_tip_pdf_split_zip_description,
            steps = listOf(
                R.string.help_tip_pdf_split_zip_step_1,
                R.string.help_tip_pdf_split_zip_step_2,
                R.string.help_tip_pdf_split_zip_step_3
            )
        ),
        tip(
            order = 207,
            id = "pdf-comic-archive",
            title = R.string.comic_to_pdf,
            subtitle = R.string.comic_to_pdf_sub,
            icon = Icons.Outlined.Manga,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.ComicToPdf(),
            description = R.string.help_tip_pdf_comic_archive_description,
            steps = listOf(
                R.string.help_tip_pdf_comic_archive_step_1,
                R.string.help_tip_pdf_comic_archive_step_2,
                R.string.help_tip_pdf_comic_archive_step_3
            )
        ),
        tip(
            order = 208,
            id = "pdf-print-layout",
            title = R.string.print_pdf,
            subtitle = R.string.print_pdf_sub,
            icon = Icons.Outlined.Print,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Print(),
            description = R.string.help_tip_pdf_print_layout_description,
            steps = listOf(
                R.string.help_tip_pdf_print_layout_step_1,
                R.string.help_tip_pdf_print_layout_step_2,
                R.string.help_tip_pdf_print_layout_step_3
            )
        ),
        tip(
            order = 209,
            id = "pdf-preview-search",
            title = R.string.preview_pdf,
            subtitle = R.string.preview_pdf_sub,
            icon = Icons.Outlined.Preview,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.Preview(),
            description = R.string.help_tip_pdf_preview_search_description,
            steps = listOf(
                R.string.help_tip_pdf_preview_search_step_1,
                R.string.help_tip_pdf_preview_search_step_2,
                R.string.help_tip_pdf_preview_search_step_3
            )
        ),
        tip(
            order = 210,
            id = "pdf-text-extraction",
            title = R.string.pdf_to_text,
            subtitle = R.string.pdf_to_text_sub,
            icon = Icons.Outlined.FindInPage,
            category = HelpCategory.PdfAndDocuments,
            deepLink = PdfToolsScreen.OCR(),
            description = R.string.help_tip_pdf_text_extraction_description,
            steps = listOf(
                R.string.help_tip_pdf_text_extraction_step_1,
                R.string.help_tip_pdf_text_extraction_step_2,
                R.string.help_tip_pdf_text_extraction_step_3
            )
        ),
        formatTip(
            order = 394,
            id = "format-pdf",
            title = R.string.help_tip_format_pdf_title,
            subtitle = R.string.help_tip_format_pdf_subtitle,
            description = R.string.help_tip_format_pdf_description,
            steps = listOf(
                R.string.help_tip_format_pdf_step_1,
                R.string.help_tip_format_pdf_step_2,
                R.string.help_tip_format_pdf_step_3
            ),
            deepLink = PdfToolsScreen
        )
    )

}