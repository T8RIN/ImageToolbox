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

package com.t8rin.imagetoolbox.feature.video_tools.presentation

import androidx.annotation.StringRes
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen

internal object VideoToolsHelp : HelpContributor {

    override fun tips(): List<HelpTip> = buildList {
        fun video(
            id: String,
            screen: Screen,
            @StringRes description: Int,
            @StringRes vararg steps: Int
        ) {
            add(
                tip(
                    order = 398,
                    id = "video-$id",
                    title = screen.title,
                    subtitle = screen.subtitle,
                    icon = screen.icon ?: Icons.Outlined.VideoLibrary,
                    category = HelpCategory.VideoTools,
                    deepLink = screen,
                    description = description,
                    steps = steps.toList()
                )
            )
        }

        video(
            "hub",
            VideoToolsScreen,
            R.string.help_tip_video_hub_description,
            R.string.help_tip_video_hub_step_1,
            R.string.help_tip_video_hub_step_2
        )
        video(
            "preview",
            VideoToolsScreen.Preview(),
            R.string.video_preview_sub,
            R.string.help_tip_video_preview_step_1,
            R.string.help_tip_video_preview_step_2
        )
        video(
            "trim",
            VideoToolsScreen.Trim(),
            R.string.help_tip_video_trim_description,
            R.string.help_tip_video_trim_step_1,
            R.string.help_tip_video_trim_step_2
        )
        video(
            "crop",
            VideoToolsScreen.Crop(),
            R.string.help_tip_video_crop_description,
            R.string.help_tip_video_crop_step_1,
            R.string.help_tip_video_crop_step_2
        )
        video(
            "speed",
            VideoToolsScreen.Speed(),
            R.string.help_tip_video_speed_description,
            R.string.help_tip_video_speed_step_1,
            R.string.help_tip_video_speed_step_2,
            R.string.help_tip_video_speed_ramp_step_1,
            R.string.help_tip_video_speed_ramp_step_2
        )
        video(
            "merge",
            VideoToolsScreen.Merge(),
            R.string.help_tip_video_merge_description,
            R.string.help_tip_video_merge_step_1,
            R.string.help_tip_video_transitions_step_2,
            R.string.help_tip_video_merge_step_2,
            R.string.help_tip_video_merge_step_3,
            R.string.help_tip_video_images_to_video_step_1,
            R.string.help_tip_video_images_to_video_step_2
        )
        video(
            "split",
            VideoToolsScreen.Split(),
            R.string.help_tip_video_split_description,
            R.string.help_tip_video_split_step_1,
            R.string.help_tip_video_split_step_2
        )
        video(
            "compress",
            VideoToolsScreen.Compress(),
            R.string.help_tip_video_compress_description,
            R.string.help_tip_video_compress_step_1,
            R.string.help_tip_video_compress_step_2
        )
        video(
            "resize",
            VideoToolsScreen.Resize(),
            R.string.help_tip_video_resize_description,
            R.string.help_tip_video_resize_step_1,
            R.string.help_tip_video_resize_step_2,
            R.string.help_tip_video_padding_step_1,
            R.string.help_tip_video_padding_step_2
        )
        video(
            "rotate",
            VideoToolsScreen.Rotate(),
            R.string.help_tip_video_rotate_description,
            R.string.help_tip_video_rotate_step_1,
            R.string.help_tip_video_rotate_step_2
        )
        video(
            "reverse",
            VideoToolsScreen.Reverse(),
            R.string.help_tip_video_reverse_description,
            R.string.help_tip_video_reverse_step_1,
            R.string.help_tip_video_reverse_step_2
        )
        video(
            "mute",
            VideoToolsScreen.Mute(),
            R.string.help_tip_video_mute_description,
            R.string.help_tip_video_mute_step_1,
            R.string.help_tip_video_mute_step_2
        )
        video(
            "extract-audio",
            VideoToolsScreen.ExtractAudio(),
            R.string.help_tip_video_extract_audio_description,
            R.string.help_tip_video_extract_audio_step_1,
            R.string.help_tip_video_extract_audio_step_2
        )
        video(
            "replace-audio",
            VideoToolsScreen.ReplaceAudio(),
            R.string.help_tip_video_replace_audio_description,
            R.string.help_tip_video_replace_audio_step_1,
            R.string.help_tip_video_replace_audio_step_2
        )
        video(
            "watermark",
            VideoToolsScreen.Watermark(),
            R.string.help_tip_video_watermark_description,
            R.string.help_tip_video_watermark_step_1,
            R.string.help_tip_video_watermark_step_2
        )
        video(
            "repair",
            VideoToolsScreen.Repair(),
            R.string.video_repair_sub,
            R.string.help_tip_video_repair_step_1,
            R.string.help_tip_video_repair_step_2
        )
        video(
            "metadata",
            VideoToolsScreen.Metadata(),
            R.string.help_tip_video_metadata_description,
            R.string.help_tip_video_metadata_step_1,
            R.string.help_tip_video_metadata_step_2
        )
        video(
            "images",
            VideoToolsScreen.Images(),
            R.string.help_tip_video_images_description,
            R.string.help_tip_video_images_step_1,
            R.string.help_tip_video_images_step_2
        )
        video(
            "contact-sheet",
            VideoToolsScreen.ContactSheet(),
            R.string.help_tip_video_contact_sheet_description,
            R.string.help_tip_video_contact_sheet_step_1,
            R.string.help_tip_video_contact_sheet_step_2
        )
        video(
            "subtitles",
            VideoToolsScreen.Subtitles(),
            R.string.help_tip_video_subtitles_description,
            R.string.help_tip_video_subtitles_step_1,
            R.string.help_tip_video_subtitles_step_2
        )
        video(
            "convert",
            VideoToolsScreen.Convert(),
            R.string.help_tip_video_convert_description,
            R.string.help_tip_video_convert_step_1,
            R.string.help_tip_video_convert_step_2,
            R.string.help_tip_video_hdr_to_sdr_step_1,
            R.string.help_tip_video_hdr_to_sdr_step_2
        )
        video(
            "to-animation",
            VideoToolsScreen.ToAnimation(),
            R.string.help_tip_video_to_animation_description,
            R.string.help_tip_video_to_animation_step_1,
            R.string.help_tip_video_to_animation_step_2
        )
        video(
            "from-animation",
            VideoToolsScreen.FromAnimation(),
            R.string.help_tip_video_from_animation_description,
            R.string.help_tip_video_from_animation_step_1,
            R.string.help_tip_video_from_animation_step_2
        )
        video(
            "adjust",
            VideoToolsScreen.Adjust(),
            R.string.video_adjust_sub,
            R.string.help_tip_video_adjust_step_1,
            R.string.help_tip_video_adjust_step_2,
            R.string.help_tip_video_adjust_step_3
        )
        video(
            "filters",
            VideoToolsScreen.Filters(),
            R.string.video_filters_sub,
            R.string.help_tip_video_filters_step_1,
            R.string.help_tip_video_filters_step_2,
            R.string.help_tip_video_filters_step_3,
            R.string.help_tip_video_filters_step_4,
            R.string.help_tip_video_lut_step_1,
            R.string.help_tip_video_lut_step_2
        )
        video(
            "framing",
            VideoToolsScreen.Framing(),
            R.string.video_framing_sub,
            R.string.help_tip_video_framing_step_1,
            R.string.help_tip_video_framing_step_2
        )
        video(
            "silence",
            VideoToolsScreen.Silence(),
            R.string.video_silence_sub,
            R.string.help_tip_video_silence_step_1,
            R.string.help_tip_video_silence_step_2
        )
        video(
            "visualizer",
            VideoToolsScreen.Visualizer(),
            R.string.video_visualizer_sub,
            R.string.help_tip_video_visualizer_step_1,
            R.string.help_tip_video_visualizer_step_2,
            R.string.help_tip_video_visualizer_step_3
        )
        video(
            "motion-photo-creator",
            VideoToolsScreen.MotionPhotoCreator(),
            R.string.video_motion_photo_creator_sub,
            R.string.help_tip_video_motion_photo_creator_step_1,
            R.string.help_tip_video_motion_photo_creator_step_2
        )
        video(
            "stabilizer",
            VideoToolsScreen.Stabilizer(),
            R.string.video_stabilizer_sub,
            R.string.help_tip_video_stabilizer_step_1,
            R.string.help_tip_video_stabilizer_step_2,
            R.string.help_tip_video_stabilizer_step_3
        )
        video(
            "fade",
            VideoToolsScreen.Fade(),
            R.string.video_fade_sub,
            R.string.help_tip_video_fade_step_1,
            R.string.help_tip_video_fade_step_2
        )
        video(
            "volume",
            VideoToolsScreen.Volume(),
            R.string.video_volume_sub,
            R.string.help_tip_video_volume_step_1,
            R.string.help_tip_video_volume_step_2,
            R.string.help_tip_video_fade_audio_step_1,
            R.string.help_tip_video_fade_audio_step_2
        )
        video(
            "audio-to-video",
            VideoToolsScreen.AudioToVideo(),
            R.string.video_audio_to_video_sub,
            R.string.help_tip_video_audio_to_video_step_1,
            R.string.help_tip_video_audio_to_video_step_2
        )
        video(
            "overlay",
            VideoToolsScreen.Overlay(),
            R.string.video_overlay_sub,
            R.string.help_tip_video_overlay_step_1,
            R.string.help_tip_video_overlay_step_2,
            R.string.help_tip_video_overlay_step_3
        )
        video(
            "dual-crop",
            VideoToolsScreen.DualCrop(),
            R.string.video_dual_crop_sub,
            R.string.help_tip_video_dual_crop_step_1,
            R.string.help_tip_video_dual_crop_step_2
        )
        video(
            "collage",
            VideoToolsScreen.Collage(),
            R.string.video_collage_sub,
            R.string.help_tip_video_collage_step_1,
            R.string.help_tip_video_collage_step_2
        )
        video(
            "motion-photo",
            VideoToolsScreen.MotionPhoto(),
            R.string.video_motion_photo_sub,
            R.string.help_tip_video_motion_photo_step_1,
            R.string.help_tip_video_motion_photo_step_2
        )
        video(
            "freeze",
            VideoToolsScreen.Freeze(),
            R.string.video_freeze_sub,
            R.string.help_tip_video_freeze_step_1,
            R.string.help_tip_video_freeze_step_2
        )
        video(
            "extract-subtitles",
            VideoToolsScreen.ExtractSubtitles(),
            R.string.video_extract_subtitles_sub,
            R.string.help_tip_video_extract_subtitles_step_1,
            R.string.help_tip_video_extract_subtitles_step_2
        )
    }

}