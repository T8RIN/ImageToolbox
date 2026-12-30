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

import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AnimatedImages
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.AudioFile
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Build
import com.t8rin.imagetoolbox.core.resources.icons.CenterFocusStrong
import com.t8rin.imagetoolbox.core.resources.icons.ClosedCaptionAdd
import com.t8rin.imagetoolbox.core.resources.icons.Collage
import com.t8rin.imagetoolbox.core.resources.icons.Compress
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.FilterFrames
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.GridOn
import com.t8rin.imagetoolbox.core.resources.icons.HorizontalSplit
import com.t8rin.imagetoolbox.core.resources.icons.ImageCombine
import com.t8rin.imagetoolbox.core.resources.icons.ImageOverlay
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.resources.icons.MotionPhotosAuto
import com.t8rin.imagetoolbox.core.resources.icons.MotionPhotosOn
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.core.resources.icons.MusicAdd
import com.t8rin.imagetoolbox.core.resources.icons.NoiseAlt
import com.t8rin.imagetoolbox.core.resources.icons.PaletteSwatch
import com.t8rin.imagetoolbox.core.resources.icons.PauseCircle
import com.t8rin.imagetoolbox.core.resources.icons.Preview
import com.t8rin.imagetoolbox.core.resources.icons.Repeat
import com.t8rin.imagetoolbox.core.resources.icons.ReplaceAudio
import com.t8rin.imagetoolbox.core.resources.icons.Rotate90Cw
import com.t8rin.imagetoolbox.core.resources.icons.Scissors
import com.t8rin.imagetoolbox.core.resources.icons.Speed
import com.t8rin.imagetoolbox.core.resources.icons.SplitAlt
import com.t8rin.imagetoolbox.core.resources.icons.TagText
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.resources.icons.VideoSettings
import com.t8rin.imagetoolbox.core.resources.icons.VolumeOff
import com.t8rin.imagetoolbox.core.resources.icons.Watermark
import com.t8rin.imagetoolbox.core.resources.icons.Waves
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import com.t8rin.imagetoolbox.core.ui.utils.navigation.withInput
import kotlinx.serialization.Serializable
import android.net.Uri as AndroidUri

@Serializable
data object VideoToolsScreen : Screen.Tool(
    id = 93,
    title = R.string.video_tools,
    subtitle = R.string.video_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 2
    override val isStackRoot get() = true
    override val simpleName get() = "Video_Tools"
    override val icon get() = Icons.Outlined.VideoLibrary
    override val twoToneIcon get() = Icons.TwoTone.VideoLibrary
    override val searchKeywordsRes
        get() = listOf(
            R.string.edit,
            R.string.video_filters,
            R.string.convert_video,
            R.string.trim_video,
            R.string.merge_video
        )

    override fun ScreenInput.addScreens() {
        images(single = 26, multiple = 7) { Merge(uris) }
        singleImage?.add(27, AudioToVideo(firstUri))

        when (extraDataType) {
            ExtraDataType.Video -> primary.addAll(1, options(uris))
            ExtraDataType.Audio -> uris.singleOrNull()?.let { primary.add(2, Visualizer(it)) }
            ExtraDataType.Gif -> extra.add(3, FromAnimation(uris))
            null -> {
                val motionPhotoExtensions = listOf("jpg", "jpeg", "heic", "heif")
                if (uris.size == 1 && motionPhotoExtensions.any(firstExtension::contains)) {
                    singleImage?.add(43, MotionPhoto(firstUri))
                }
                val animated = extensions.all {
                    "gif" in it || "apng" in it || "webp" in it || "jxl" in it
                }
                if (uris.isNotEmpty() && animated) {
                    extra.add(3, FromAnimation(uris))
                }
            }

            else -> Unit
        }
    }

    val options: List<Screen> get() = Screen.inGroup(Group.Video)

    fun options(uris: List<AndroidUri>?): List<Screen> {
        if (uris == null) return options

        return options.mapNotNull { screen ->
            when (screen) {
                is FromAnimation, is AudioToVideo, is MotionPhoto -> screen.takeIf { uris.isEmpty() }
                else -> screen.withInput(uris)
            }
        }
    }

    @Serializable
    data class Preview(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 136,
        title = R.string.video_preview,
        subtitle = R.string.video_preview_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 5
        override val simpleName get() = "VideoTools_Preview"
        override val icon get() = Icons.Outlined.Preview
        override val twoToneIcon get() = Icons.TwoTone.Preview
        override val searchKeywordsRes
            get() = listOf(
                R.string.search_keywords_image_preview,
                R.string.play,
                R.string.help_tip_video_preview_step_1
            )
        override val replaceOnNavigate get() = false
    }

    @Serializable
    data class Trim(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 94,
        title = R.string.trim_video,
        subtitle = R.string.trim_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 1
        override val simpleName get() = "VideoTools_Trim"
        override val icon get() = Icons.Rounded.Scissors
        override val twoToneIcon get() = Icons.TwoTone.Scissors
        override val searchKeywordsRes
            get() = listOf(
                R.string.cut,
                R.string.video_fast_trim,
                R.string.video_add_range,
                R.string.video_remove_range
            )
    }

    @Serializable
    data class Crop(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 95,
        title = R.string.crop_video,
        subtitle = R.string.crop_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 2
        override val simpleName get() = "VideoTools_Crop"
        override val icon get() = Icons.Rounded.CropSmall
        override val twoToneIcon get() = Icons.TwoTone.CropSmall
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_crop, R.string.video_keep_ratio)
    }

    @Serializable
    data class Speed(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 96,
        title = R.string.change_video_speed,
        subtitle = R.string.change_video_speed_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 11
        override val simpleName get() = "VideoTools_Speed"
        override val icon get() = Icons.Outlined.Speed
        override val twoToneIcon get() = Icons.TwoTone.Speed
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_constant_speed,
                R.string.video_variable_speed,
                R.string.video_start_speed,
                R.string.video_end_speed,
                R.string.video_pitch
            )
    }

    @Serializable
    data class Merge(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 97,
        title = R.string.merge_video,
        subtitle = R.string.merge_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 9
        override val simpleName get() = "VideoTools_Merge"
        override val icon get() = Icons.Rounded.ImageCombine
        override val twoToneIcon get() = Icons.TwoTone.ImageCombine
        override val searchKeywordsRes
            get() = listOf(
                R.string.transition,
                R.string.video_transition_duration,
                R.string.video_slide_duration,
                R.string.video_pick_audio
            )
    }

    @Serializable
    data class Split(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 98,
        title = R.string.split_video,
        subtitle = R.string.split_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 10
        override val simpleName get() = "VideoTools_Split"
        override val icon get() = Icons.Outlined.SplitAlt
        override val twoToneIcon get() = Icons.TwoTone.SplitAlt
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_split_points,
                R.string.video_parts,
                R.string.video_add_point
            )
    }

    @Serializable
    data class Compress(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 99,
        title = R.string.compress_video,
        subtitle = R.string.compress_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 6
        override val simpleName get() = "VideoTools_Compress"
        override val icon get() = Icons.Rounded.Compress
        override val twoToneIcon get() = Icons.TwoTone.Compress
        override val searchKeywordsRes
            get() = listOf(
                R.string.search_keywords_weight_resize,
                R.string.video_target_size,
                R.string.video_bitrate
            )
    }

    @Serializable
    data class Resize(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 100,
        title = R.string.resize_video,
        subtitle = R.string.resize_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 8
        override val simpleName get() = "VideoTools_Resize"
        override val icon get() = Icons.Outlined.ImageResize
        override val twoToneIcon get() = Icons.TwoTone.ImageResize
        override val searchKeywordsRes
            get() = listOf(
                R.string.resolution,
                R.string.scale,
                R.string.video_keep_ratio
            )
    }

    @Serializable
    data class Rotate(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 101,
        title = R.string.rotate_flip_video,
        subtitle = R.string.rotate_flip_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 12
        override val simpleName get() = "VideoTools_Rotate"
        override val icon get() = Icons.Outlined.Rotate90Cw
        override val twoToneIcon get() = Icons.TwoTone.Rotate90Cw
        override val searchKeywordsRes
            get() = listOf(
                R.string.rotation,
                R.string.orientation,
                R.string.video_flip_h,
                R.string.video_flip_v
            )
    }

    @Serializable
    data class Reverse(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 102,
        title = R.string.reverse_loop_video,
        subtitle = R.string.reverse_loop_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 14
        override val simpleName get() = "VideoTools_Reverse"
        override val icon get() = Icons.Rounded.Repeat
        override val twoToneIcon get() = Icons.Rounded.Repeat
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_reverse_audio,
                R.string.video_loop_pause,
                R.string.video_hold_end
            )
    }

    @Serializable
    data class Mute(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 103,
        title = R.string.mute_video,
        subtitle = R.string.mute_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 23
        override val simpleName get() = "VideoTools_Mute"
        override val icon get() = Icons.Outlined.VolumeOff
        override val twoToneIcon get() = Icons.TwoTone.VolumeOff
        override val searchKeywordsRes
            get() = listOf(
                R.string.audio,
                R.string.video_audio_track,
                R.string.video_volume
            )
    }

    @Serializable
    data class ExtractAudio(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 104,
        title = R.string.extract_audio,
        subtitle = R.string.extract_audio_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 25
        override val simpleName get() = "VideoTools_ExtractAudio"
        override val icon get() = Icons.Outlined.AudioFile
        override val twoToneIcon get() = Icons.TwoTone.AudioFile
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_audio_track,
                R.string.video_audio_codec,
                R.string.video_sample_rate
            )
    }

    @Serializable
    data class ReplaceAudio(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 105,
        title = R.string.replace_audio,
        subtitle = R.string.replace_audio_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 26
        override val simpleName get() = "VideoTools_ReplaceAudio"
        override val icon get() = Icons.Rounded.ReplaceAudio
        override val twoToneIcon get() = Icons.Rounded.ReplaceAudio
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_pick_audio,
                R.string.video_loop_audio,
                R.string.video_original_volume
            )
    }

    @Serializable
    data class Watermark(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 106,
        title = R.string.watermark_video,
        subtitle = R.string.watermark_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 21
        override val simpleName get() = "VideoTools_Watermark"
        override val icon get() = Icons.Outlined.Watermark
        override val twoToneIcon get() = Icons.TwoTone.Watermark
        override val searchKeywordsRes
            get() = listOf(
                R.string.search_keywords_watermarking,
                R.string.video_y_position
            )
    }

    @Serializable
    data class Repair(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 134,
        title = R.string.video_repair,
        subtitle = R.string.video_repair_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 37
        override val simpleName get() = "VideoTools_Repair"
        override val icon get() = Icons.Outlined.Build
        override val twoToneIcon get() = Icons.TwoTone.Build
        override val searchKeywordsRes get() = listOf(R.string.video_repair_reference)
    }

    @Serializable
    data class Metadata(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 107,
        title = R.string.metadata,
        subtitle = R.string.video_metadata_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 38
        override val simpleName get() = "VideoTools_Metadata"
        override val icon get() = Icons.Outlined.TagText
        override val twoToneIcon get() = Icons.TwoTone.TagText
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_artist,
                R.string.video_album,
                R.string.video_genre,
                R.string.video_year,
                R.string.video_comment
            )
    }

    @Serializable
    data class Images(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 108,
        title = R.string.video_to_images,
        subtitle = R.string.video_to_images_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 29
        override val simpleName get() = "VideoTools_Images"
        override val icon get() = Icons.Outlined.ArtTrack
        override val twoToneIcon get() = Icons.TwoTone.ArtTrack
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_selected_frames,
                R.string.video_all_frames,
                R.string.video_frame_interval
            )
    }

    @Serializable
    data class ContactSheet(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 109,
        title = R.string.video_contact_sheet,
        subtitle = R.string.video_contact_sheet_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 30
        override val simpleName get() = "VideoTools_ContactSheet"
        override val icon get() = Icons.Outlined.GridOn
        override val twoToneIcon get() = Icons.TwoTone.GridOn
        override val searchKeywordsRes get() = listOf(R.string.video_timestamps, R.string.frames)
    }

    @Serializable
    data class Subtitles(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 110,
        title = R.string.add_subtitles,
        subtitle = R.string.add_subtitles_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 22
        override val simpleName get() = "VideoTools_Subtitles"
        override val icon get() = Icons.Outlined.ClosedCaptionAdd
        override val twoToneIcon get() = Icons.TwoTone.ClosedCaptionAdd
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_pick_subtitles,
                R.string.video_y_position,
                R.string.font_size
            )
    }

    @Serializable
    data class Convert(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 111,
        title = R.string.convert_video,
        subtitle = R.string.convert_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 7
        override val simpleName get() = "VideoTools_Convert"
        override val icon get() = Icons.Outlined.VideoSettings
        override val twoToneIcon get() = Icons.TwoTone.VideoSettings
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_codec,
                R.string.video_profile,
                R.string.video_audio_codec,
                R.string.video_keyframe_interval,
                R.string.video_convert_to_sdr
            )
    }

    @Serializable
    data class ToAnimation(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 112,
        title = R.string.video_to_animation,
        subtitle = R.string.video_to_animation_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 31
        override val simpleName get() = "VideoTools_ToAnimation"
        override val icon get() = Icons.Outlined.AnimatedImages
        override val twoToneIcon get() = Icons.TwoTone.AnimatedImages
        override val searchKeywordsRes
            get() = listOf(
                R.string.frames,
                R.string.video_max_fps,
                R.string.frame_delay
            )
    }

    @Serializable
    data class FromAnimation(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 113,
        title = R.string.animation_to_video,
        subtitle = R.string.animation_to_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 32
        override val simpleName get() = "VideoTools_FromAnimation"
        override val icon get() = Icons.Outlined.Movie
        override val twoToneIcon get() = Icons.TwoTone.Movie
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_original_timing,
                R.string.frame_delay,
                R.string.video_max_fps
            )
    }

    @Serializable
    data class Adjust(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 114,
        title = R.string.video_adjust,
        subtitle = R.string.video_adjust_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 4
        override val simpleName get() = "VideoTools_Adjust"
        override val icon get() = Icons.Outlined.PaletteSwatch
        override val twoToneIcon get() = Icons.TwoTone.PaletteSwatch
        override val searchKeywordsRes
            get() = listOf(
                R.string.exposure,
                R.string.highlights,
                R.string.shadows,
                R.string.contrast,
                R.string.saturation
            )
    }

    @Serializable
    data class Filters(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 115,
        title = R.string.video_filters,
        subtitle = R.string.video_filters_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 3
        override val simpleName get() = "VideoTools_Filters"
        override val icon get() = Icons.Outlined.AutoFixHigh
        override val twoToneIcon get() = Icons.TwoTone.AutoFixHigh
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_chroma_key,
                R.string.video_heatmap,
                R.string.video_filter_deinterlace,
                R.string.video_filter_temporal_denoise,
                R.string.type_denoise,
                R.string.cube_lut
            )
    }

    @Serializable
    data class Framing(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 125,
        title = R.string.video_framing,
        subtitle = R.string.video_framing_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 20
        override val simpleName get() = "VideoTools_Framing"
        override val icon get() = Icons.Outlined.FilterFrames
        override val twoToneIcon get() = Icons.TwoTone.FilterFrames
        override val searchKeywordsRes
            get() = listOf(
                R.string.border_thickness,
                R.string.border_color,
                R.string.frame_color
            )
    }

    @Serializable
    data class Silence(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 129,
        title = R.string.video_silence,
        subtitle = R.string.video_silence_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 27
        override val simpleName get() = "VideoTools_Silence"
        override val icon get() = Icons.Outlined.NoiseAlt
        override val twoToneIcon get() = Icons.TwoTone.NoiseAlt
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_silence_minimum,
                R.string.video_silence_padding,
                R.string.video_skip_silence,
                R.string.threshold
            )
    }

    @Serializable
    data class Visualizer(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 130,
        title = R.string.video_visualizer,
        subtitle = R.string.video_visualizer_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 34
        override val simpleName get() = "VideoTools_Visualizer"
        override val icon get() = Icons.Rounded.Waves
        override val twoToneIcon get() = Icons.Rounded.Waves
        override val searchKeywordsRes
            get() = listOf(
                R.string.waveform,
                R.string.video_radial_spectrum,
                R.string.video_spectrum_bands
            )
    }

    @Serializable
    data class MotionPhotoCreator(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 131,
        title = R.string.video_motion_photo_creator,
        subtitle = R.string.video_motion_photo_creator_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 36
        override val simpleName get() = "VideoTools_MotionPhotoCreator"
        override val icon get() = Icons.Rounded.MotionPhotosAuto
        override val twoToneIcon get() = Icons.TwoTone.MotionPhotosAuto
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_motion_cover,
                R.string.video_selected_frames
            )
    }

    @Serializable
    data class Stabilizer(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 132,
        title = R.string.video_stabilizer,
        subtitle = R.string.video_stabilizer_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 13
        override val simpleName get() = "VideoTools_Stabilizer"
        override val icon get() = Icons.Rounded.CenterFocusStrong
        override val twoToneIcon get() = Icons.TwoTone.CenterFocusStrong
        override val searchKeywordsRes get() = listOf(R.string.video_camera_smoothing, R.string.auto_crop)
    }

    @Serializable
    data class Fade(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 117,
        title = R.string.video_fade,
        subtitle = R.string.video_fade_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 15
        override val simpleName get() = "VideoTools_Fade"
        override val icon get() = Icons.Outlined.Gradient
        override val twoToneIcon get() = Icons.TwoTone.Gradient
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_fade_in,
                R.string.video_fade_out,
                R.string.video_fade_audio
            )
    }

    @Serializable
    data class Volume(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 118,
        title = R.string.video_adjust_audio,
        subtitle = R.string.video_volume_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 24
        override val simpleName get() = "VideoTools_Volume"
        override val icon get() = Icons.Outlined.GraphicEq
        override val twoToneIcon get() = Icons.Outlined.GraphicEq
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_semitones,
                R.string.video_audio_channels,
                R.string.video_stereo,
                R.string.video_mono,
                R.string.video_fade_audio
            )
    }

    @Serializable
    data class AudioToVideo(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 119,
        title = R.string.video_audio_to_video,
        subtitle = R.string.video_audio_to_video_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 33
        override val simpleName get() = "VideoTools_AudioToVideo"
        override val icon get() = Icons.Rounded.MusicAdd
        override val twoToneIcon get() = Icons.Rounded.MusicAdd
        override val searchKeywordsRes get() = listOf(R.string.video_pick_audio, R.string.video_motion_cover)
    }

    @Serializable
    data class Overlay(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 120,
        title = R.string.video_overlay,
        subtitle = R.string.video_overlay_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 17
        override val simpleName get() = "VideoTools_Overlay"
        override val icon get() = Icons.Outlined.ImageOverlay
        override val twoToneIcon get() = Icons.TwoTone.ImageOverlay
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_sticker,
                R.string.video_overlay_start,
                R.string.video_overlay_duration
            )
    }

    @Serializable
    data class DualCrop(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 133,
        title = R.string.video_dual_crop,
        subtitle = R.string.video_dual_crop_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 18
        override val simpleName get() = "VideoTools_DualCrop"
        override val icon get() = Icons.Rounded.HorizontalSplit
        override val twoToneIcon get() = Icons.Rounded.HorizontalSplit
        override val searchKeywordsRes get() = listOf(R.string.vertical, R.string.horizontal)
    }

    @Serializable
    data class Collage(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 121,
        title = R.string.video_collage,
        subtitle = R.string.video_collage_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 19
        override val simpleName get() = "VideoTools_Collage"
        override val icon get() = Icons.Outlined.Collage
        override val twoToneIcon get() = Icons.TwoTone.Collage
        override val searchKeywordsRes
            get() = listOf(
                R.string.search_keywords_collage_maker,
                R.string.horizontal,
                R.string.vertical
            )
    }

    @Serializable
    data class MotionPhoto(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 122,
        title = R.string.video_motion_photo,
        subtitle = R.string.video_motion_photo_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 35
        override val simpleName get() = "VideoTools_MotionPhoto"
        override val icon get() = Icons.Outlined.MotionPhotosOn
        override val twoToneIcon get() = Icons.TwoTone.MotionPhotosOn
        override val searchKeywordsRes get() = listOf(R.string.video_motion_cover, R.string.extract)
    }

    @Serializable
    data class Freeze(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 123,
        title = R.string.video_freeze,
        subtitle = R.string.video_freeze_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 16
        override val simpleName get() = "VideoTools_Freeze"
        override val icon get() = Icons.Outlined.PauseCircle
        override val twoToneIcon get() = Icons.TwoTone.PauseCircle
        override val searchKeywordsRes
            get() = listOf(
                R.string.video_freeze_here,
                R.string.video_freeze_duration
            )
    }

    @Serializable
    data class ExtractSubtitles(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 124,
        title = R.string.video_extract_subtitles,
        subtitle = R.string.video_extract_subtitles_sub
    ) {
        override val group get() = Group.Video
        override val order get() = 28
        override val simpleName get() = "VideoTools_ExtractSubtitles"
        override val icon get() = Icons.Outlined.TextSearch
        override val twoToneIcon get() = Icons.TwoTone.TextSearch
        override val searchKeywordsRes get() = listOf(R.string.video_subtitle_track, R.string.export)
    }
}