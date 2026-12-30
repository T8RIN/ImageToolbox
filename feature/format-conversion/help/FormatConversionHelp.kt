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

package com.t8rin.imagetoolbox.feature.format_conversion.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageConvert
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.formatTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object FormatConversionHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 66,
            id = "format-conversion",
            title = R.string.help_tip_format_conversion_title,
            subtitle = R.string.help_tip_format_conversion_subtitle,
            icon = Icons.Outlined.ImageConvert,
            category = HelpCategory.FilesAndMetadata,
            deepLink = FormatConversionScreen(),
            pageTitle = R.string.help_tip_format_conversion_page_title,
            description = R.string.help_tip_format_conversion_description,
            steps = listOf(
                R.string.help_tip_format_conversion_step_1,
                R.string.help_tip_format_conversion_step_2,
                R.string.help_tip_format_conversion_step_3
            )
        ),
        tip(
            order = 67,
            id = "format-choice",
            title = R.string.help_tip_format_choice_title,
            subtitle = R.string.help_tip_format_choice_subtitle,
            icon = Icons.Outlined.ImageConvert,
            category = HelpCategory.FilesAndMetadata,
            deepLink = FormatConversionScreen(),
            pageTitle = R.string.help_tip_format_choice_page_title,
            description = R.string.help_tip_format_choice_description,
            steps = listOf(
                R.string.help_tip_format_choice_step_1,
                R.string.help_tip_format_choice_step_2,
                R.string.help_tip_format_choice_step_3
            )
        ),
        tip(
            order = 68,
            id = "export-icc-hdr",
            title = R.string.help_tip_export_icc_hdr_title,
            subtitle = R.string.help_tip_export_icc_hdr_description,
            icon = Icons.Outlined.Palette,
            category = HelpCategory.ImageFormats,
            deepLink = FormatConversionScreen(),
            steps = listOf(
                R.string.help_tip_export_icc_hdr_step_1,
                R.string.help_tip_export_icc_hdr_step_2,
                R.string.help_tip_export_icc_hdr_step_3,
                R.string.help_tip_export_icc_hdr_details
            )
        ),
        formatTip(
            order = 370,
            id = "format-jpeg",
            title = R.string.help_tip_format_jpeg_title,
            subtitle = R.string.help_tip_format_jpeg_subtitle,
            description = R.string.help_tip_format_jpeg_description,
            steps = listOf(
                R.string.help_tip_format_jpeg_step_1,
                R.string.help_tip_format_jpeg_step_2,
                R.string.help_tip_format_jpeg_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 371,
            id = "format-mozjpeg",
            title = R.string.help_tip_format_mozjpeg_title,
            subtitle = R.string.help_tip_format_mozjpeg_subtitle,
            description = R.string.help_tip_format_mozjpeg_description,
            steps = listOf(
                R.string.help_tip_format_mozjpeg_step_1,
                R.string.help_tip_format_mozjpeg_step_2,
                R.string.help_tip_format_mozjpeg_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 372,
            id = "format-jpegli",
            title = R.string.help_tip_format_jpegli_title,
            subtitle = R.string.help_tip_format_jpegli_subtitle,
            description = R.string.help_tip_format_jpegli_description,
            steps = listOf(
                R.string.help_tip_format_jpegli_step_1,
                R.string.help_tip_format_jpegli_step_2,
                R.string.help_tip_format_jpegli_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 373,
            id = "format-jhm17",
            title = R.string.help_tip_format_jhm17_title,
            subtitle = R.string.help_tip_format_jhm17_subtitle,
            description = R.string.help_tip_format_jhm17_description,
            steps = listOf(
                R.string.help_tip_format_jhm17_step_1,
                R.string.help_tip_format_jhm17_step_2
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 374,
            id = "format-png",
            title = R.string.help_tip_format_png_title,
            subtitle = R.string.help_tip_format_png_subtitle,
            description = R.string.help_tip_format_png_description,
            steps = listOf(
                R.string.help_tip_format_png_step_1,
                R.string.help_tip_format_png_step_2,
                R.string.help_tip_format_png_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 375,
            id = "format-png-lossy",
            title = R.string.help_tip_format_png_lossy_title,
            subtitle = R.string.help_tip_format_png_lossy_subtitle,
            description = R.string.help_tip_format_png_lossy_description,
            steps = listOf(
                R.string.help_tip_format_png_lossy_step_1,
                R.string.help_tip_format_png_lossy_step_2,
                R.string.help_tip_format_png_lossy_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 376,
            id = "format-oxipng",
            title = R.string.help_tip_format_oxipng_title,
            subtitle = R.string.help_tip_format_oxipng_subtitle,
            description = R.string.help_tip_format_oxipng_description,
            steps = listOf(
                R.string.help_tip_format_oxipng_step_1,
                R.string.help_tip_format_oxipng_step_2,
                R.string.help_tip_format_oxipng_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 377,
            id = "format-imagequant",
            title = R.string.help_tip_format_imagequant_title,
            subtitle = R.string.help_tip_format_imagequant_subtitle,
            description = R.string.help_tip_format_imagequant_description,
            steps = listOf(
                R.string.help_tip_format_imagequant_step_1,
                R.string.help_tip_format_imagequant_step_2,
                R.string.help_tip_format_imagequant_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 378,
            id = "format-webp",
            title = R.string.help_tip_format_webp_title,
            subtitle = R.string.help_tip_format_webp_subtitle,
            description = R.string.help_tip_format_webp_description,
            steps = listOf(
                R.string.help_tip_format_webp_step_1,
                R.string.help_tip_format_webp_step_2,
                R.string.help_tip_format_webp_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 379,
            id = "format-avif",
            title = R.string.help_tip_format_avif_title,
            subtitle = R.string.help_tip_format_avif_subtitle,
            description = R.string.help_tip_format_avif_description,
            steps = listOf(
                R.string.help_tip_format_avif_step_1,
                R.string.help_tip_format_avif_step_2,
                R.string.help_tip_format_avif_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 380,
            id = "format-av2",
            title = R.string.help_tip_format_av2_title,
            subtitle = R.string.help_tip_format_av2_subtitle,
            description = R.string.help_tip_format_av2_description,
            steps = listOf(
                R.string.help_tip_format_av2_step_1,
                R.string.help_tip_format_av2_step_2,
                R.string.help_tip_format_av2_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 381,
            id = "format-heic",
            title = R.string.help_tip_format_heic_title,
            subtitle = R.string.help_tip_format_heic_subtitle,
            description = R.string.help_tip_format_heic_description,
            steps = listOf(
                R.string.help_tip_format_heic_step_1,
                R.string.help_tip_format_heic_step_2,
                R.string.help_tip_format_heic_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 382,
            id = "format-vvc",
            title = R.string.help_tip_format_vvc_title,
            subtitle = R.string.help_tip_format_vvc_subtitle,
            description = R.string.help_tip_format_vvc_description,
            steps = listOf(
                R.string.help_tip_format_vvc_step_1,
                R.string.help_tip_format_vvc_step_2,
                R.string.help_tip_format_vvc_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 383,
            id = "format-jxl",
            title = R.string.help_tip_format_jxl_title,
            subtitle = R.string.help_tip_format_jxl_subtitle,
            description = R.string.help_tip_format_jxl_description,
            steps = listOf(
                R.string.help_tip_format_jxl_step_1,
                R.string.help_tip_format_jxl_step_2,
                R.string.help_tip_format_jxl_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 384,
            id = "format-jixel",
            title = R.string.help_tip_format_jixel_title,
            subtitle = R.string.help_tip_format_jixel_subtitle,
            description = R.string.help_tip_format_jixel_description,
            steps = listOf(
                R.string.help_tip_format_jixel_step_1,
                R.string.help_tip_format_jixel_step_2,
                R.string.help_tip_format_jixel_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 385,
            id = "format-jp2",
            title = R.string.help_tip_format_jp2_title,
            subtitle = R.string.help_tip_format_jp2_subtitle,
            description = R.string.help_tip_format_jp2_description,
            steps = listOf(
                R.string.help_tip_format_jp2_step_1,
                R.string.help_tip_format_jp2_step_2,
                R.string.help_tip_format_jp2_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 386,
            id = "format-j2k",
            title = R.string.help_tip_format_j2k_title,
            subtitle = R.string.help_tip_format_j2k_subtitle,
            description = R.string.help_tip_format_j2k_description,
            steps = listOf(
                R.string.help_tip_format_j2k_step_1,
                R.string.help_tip_format_j2k_step_2,
                R.string.help_tip_format_j2k_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 387,
            id = "format-tiff",
            title = R.string.help_tip_format_tiff_title,
            subtitle = R.string.help_tip_format_tiff_subtitle,
            description = R.string.help_tip_format_tiff_description,
            steps = listOf(
                R.string.help_tip_format_tiff_step_1,
                R.string.help_tip_format_tiff_step_2,
                R.string.help_tip_format_tiff_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 388,
            id = "format-bmp",
            title = R.string.help_tip_format_bmp_title,
            subtitle = R.string.help_tip_format_bmp_subtitle,
            description = R.string.help_tip_format_bmp_description,
            steps = listOf(
                R.string.help_tip_format_bmp_step_1,
                R.string.help_tip_format_bmp_step_2,
                R.string.help_tip_format_bmp_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 389,
            id = "format-qoi",
            title = R.string.help_tip_format_qoi_title,
            subtitle = R.string.help_tip_format_qoi_subtitle,
            description = R.string.help_tip_format_qoi_description,
            steps = listOf(
                R.string.help_tip_format_qoi_step_1,
                R.string.help_tip_format_qoi_step_2,
                R.string.help_tip_format_qoi_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 390,
            id = "format-ico",
            title = R.string.help_tip_format_ico_title,
            subtitle = R.string.help_tip_format_ico_subtitle,
            description = R.string.help_tip_format_ico_description,
            steps = listOf(
                R.string.help_tip_format_ico_step_1,
                R.string.help_tip_format_ico_step_2,
                R.string.help_tip_format_ico_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 395,
            id = "format-raw",
            title = R.string.help_tip_format_raw_title,
            subtitle = R.string.help_tip_format_raw_subtitle,
            description = R.string.help_tip_format_raw_description,
            steps = listOf(
                R.string.help_tip_format_raw_step_1,
                R.string.help_tip_format_raw_step_2,
                R.string.help_tip_format_raw_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 396,
            id = "format-psd",
            title = R.string.help_tip_format_psd_title,
            subtitle = R.string.help_tip_format_psd_subtitle,
            description = R.string.help_tip_format_psd_description,
            steps = listOf(
                R.string.help_tip_format_psd_step_1,
                R.string.help_tip_format_psd_step_2,
                R.string.help_tip_format_psd_step_3
            ),
            deepLink = FormatConversionScreen()
        ),
        formatTip(
            order = 397,
            id = "format-djvu",
            title = R.string.help_tip_format_djvu_title,
            subtitle = R.string.help_tip_format_djvu_subtitle,
            description = R.string.help_tip_format_djvu_description,
            steps = listOf(
                R.string.help_tip_format_djvu_step_1,
                R.string.help_tip_format_djvu_step_2,
                R.string.help_tip_format_djvu_step_3
            ),
            deepLink = FormatConversionScreen()
        )
    )

}