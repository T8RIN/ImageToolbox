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

package com.t8rin.imagetoolbox.feature.draw.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BlurCircular
import com.t8rin.imagetoolbox.core.resources.icons.Draw
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.modelTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object DrawHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 57,
            id = "partial-blur",
            title = R.string.help_tip_partial_blur_title,
            subtitle = R.string.help_tip_partial_blur_subtitle,
            icon = Icons.Outlined.BlurCircular,
            category = HelpCategory.ImageEditing,
            deepLink = DrawScreen(),
            pageTitle = R.string.help_tip_partial_blur_page_title,
            description = R.string.help_tip_partial_blur_description,
            steps = listOf(
                R.string.help_tip_partial_blur_step_1,
                R.string.help_tip_partial_blur_step_2,
                R.string.help_tip_partial_blur_step_3
            )
        ),
        tip(
            order = 138,
            id = "ai-inpainting",
            title = R.string.help_tip_ai_inpainting_title,
            subtitle = R.string.help_tip_ai_inpainting_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = DrawScreen(),
            description = R.string.help_tip_ai_inpainting_description,
            steps = listOf(
                R.string.help_tip_ai_inpainting_step_1,
                R.string.help_tip_ai_inpainting_mask,
                R.string.help_tip_ai_inpainting_manual,
                R.string.help_tip_ai_inpainting_step_2,
                R.string.help_tip_ai_inpainting_step_3,
                R.string.help_tip_ai_inpainting_resolution
            )
        ),
        tip(
            order = 170,
            id = "face-privacy",
            title = R.string.help_tip_face_privacy_title,
            subtitle = R.string.help_tip_face_privacy_subtitle,
            icon = Icons.Outlined.Draw,
            category = HelpCategory.ImageEditing,
            deepLink = DrawScreen(),
            isCompleteWorkflow = true,
            description = R.string.help_tip_face_privacy_description,
            steps = listOf(
                R.string.help_tip_face_privacy_step_1,
                R.string.help_tip_face_privacy_step_2,
                R.string.help_tip_face_privacy_step_3,
                R.string.help_tip_face_privacy_step_4
            )
        ),
        HelpTip(
            order = 171,
            id = "drawing-workflow",
            title = R.string.help_tip_drawing_workflow_title,
            subtitle = R.string.help_tip_drawing_workflow_subtitle,
            icon = Icons.Outlined.Draw,
            category = HelpCategory.ImageEditing,
            deepLink = DrawScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_drawing_workflow_page_title,
                    description = R.string.help_tip_drawing_workflow_description,
                    steps = listOf(
                        R.string.help_tip_drawing_brushes,
                        R.string.help_tip_drawing_workflow_step_2,
                        R.string.help_tip_drawing_paths,
                        R.string.help_tip_drawing_workflow_fill,
                        R.string.help_tip_drawing_warp
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_drawing_lines_title,
                    description = R.string.help_tip_drawing_lines_description,
                    steps = listOf(
                        R.string.help_tip_drawing_workflow_arrow,
                        R.string.help_tip_drawing_shapes,
                        R.string.help_tip_drawing_workflow_shape,
                        R.string.help_tip_drawing_gradient_lines,
                        R.string.help_tip_drawing_gradient_mirror
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_drawing_notes_title,
                    description = R.string.help_tip_drawing_notes_description,
                    steps = listOf(
                        R.string.help_tip_drawing_workflow_step_1,
                        R.string.help_tip_drawing_workflow_step_3,
                        R.string.help_tip_drawing_workflow_step_4
                    )
                )
            )
        ),
        modelTip(402, "LaMa", "LaMa", R.string.help_tip_model_lama, DrawScreen()),
        modelTip(407, "YuNet", "YuNet", R.string.help_tip_model_yunet, DrawScreen()),
        modelTip(407, "UltraFace", "UltraFace RFB-320", R.string.help_tip_model_ultraface, DrawScreen())
    )

}