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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.domain.model.MimeType

internal data class VideoOutput(
    val extension: String,
    val mime: MimeType.Single,
    val type: ExtraDataType?
)

private fun audioOutput(extension: String, mime: String = extension) =
    VideoOutput(extension, MimeType.Single("audio/$mime"), ExtraDataType.Audio)

internal fun VideoInfo.originalAudioOutput(track: Int): VideoOutput? =
    when (audioCodecs.getOrNull(track)) {
        "audio/mp4a-latm" -> audioOutput("m4a", "mp4")
        "audio/mpeg" -> audioOutput("mp3", "mpeg")
        "audio/opus" -> audioOutput("ogg")
        else -> null
    }

internal fun VideoParams.output(
    imageFormat: ImageFormat,
    info: VideoInfo? = null
): VideoOutput {
    val container = exportSettings?.codec?.container ?: VideoContainer.Mp4
    return when (this) {
        is VideoParams.Images, is VideoParams.ContactSheet ->
            VideoOutput(imageFormat.extension, imageFormat.mimeType, null)

        is VideoParams.ToAnimation -> when (format) {
            AnimationFormat.Gif -> VideoOutput("gif", MimeType.Gif, ExtraDataType.Gif)
            AnimationFormat.Apng -> VideoOutput("apng", MimeType.Apng, null)
            AnimationFormat.Webp -> VideoOutput("webp", MimeType.Webp, null)
            AnimationFormat.Jxl -> VideoOutput("jxl", MimeType.Jxl, null)
        }

        is VideoParams.MotionPhotoCreator -> VideoOutput("jpg", MimeType.Jpeg, null)

        is VideoParams.MotionPhoto -> if (part == VideoParams.MotionPhoto.Part.Photo) {
            info?.motionPhoto.photoOutput()
        } else VideoOutput("mp4", MimeType.Single("video/mp4"), ExtraDataType.Video)

        is VideoParams.ExtractSubtitles -> if (webVtt) {
            VideoOutput("vtt", MimeType.Single("text/vtt"), ExtraDataType.File)
        } else {
            VideoOutput("srt", MimeType.Single("application/x-subrip"), ExtraDataType.File)
        }

        is VideoParams.ExtractAudio -> when (format) {
            AudioFormat.Original -> info?.originalAudioOutput(track) ?: audioOutput("m4a", "mp4")
            AudioFormat.M4a -> audioOutput("m4a", "mp4")
            else -> audioOutput(format.name.lowercase())
        }

        else -> VideoOutput(
            container.extension,
            MimeType.Single(container.mime),
            ExtraDataType.Video
        )
    }
}

internal fun MotionPhotoInfo?.photoOutput(): VideoOutput = if (this?.heic == true) {
    VideoOutput("heic", MimeType.Heic, null)
} else VideoOutput("jpg", MimeType.Jpeg, null)