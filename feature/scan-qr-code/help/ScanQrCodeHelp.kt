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

package com.t8rin.imagetoolbox.feature.scan_qr_code.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.QrCode
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object ScanQrCodeHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 101,
            id = "qr-code",
            title = R.string.help_tip_qr_code_title,
            subtitle = R.string.help_tip_qr_code_subtitle,
            icon = Icons.Outlined.QrCode,
            category = HelpCategory.TextAndData,
            deepLink = ScanQrCodeScreen(),
            pageTitle = R.string.help_tip_qr_code_page_title,
            description = R.string.help_tip_qr_code_description,
            steps = listOf(
                R.string.help_tip_qr_code_step_1,
                R.string.help_tip_qr_code_step_2,
                R.string.help_tip_qr_code_step_3
            )
        ),
        tip(
            order = 102,
            id = "qr-content-safety",
            title = R.string.help_tip_qr_content_safety_title,
            subtitle = R.string.help_tip_qr_content_safety_subtitle,
            icon = Icons.Outlined.QrCode,
            category = HelpCategory.TextAndData,
            deepLink = ScanQrCodeScreen(),
            pageTitle = R.string.help_tip_qr_content_safety_page_title,
            description = R.string.help_tip_qr_content_safety_description,
            steps = listOf(
                R.string.help_tip_qr_content_safety_step_1,
                R.string.help_tip_qr_content_safety_step_2,
                R.string.help_tip_qr_content_safety_step_3
            )
        ),
        tip(
            order = 103,
            id = "qr-generation",
            title = R.string.help_tip_qr_generation_title,
            subtitle = R.string.help_tip_qr_generation_subtitle,
            icon = Icons.Outlined.QrCode,
            category = HelpCategory.TextAndData,
            deepLink = ScanQrCodeScreen(),
            pageTitle = R.string.help_tip_qr_generation_page_title,
            description = R.string.help_tip_qr_generation_description,
            steps = listOf(
                R.string.help_tip_qr_generation_step_1,
                R.string.help_tip_qr_generation_fields,
                R.string.help_tip_qr_generation_step_2,
                R.string.help_tip_qr_style,
                R.string.help_tip_qr_generation_logo,
                R.string.help_tip_qr_generation_step_3
            )
        )
    )

}