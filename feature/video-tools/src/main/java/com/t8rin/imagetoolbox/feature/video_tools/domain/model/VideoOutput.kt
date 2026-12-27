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
    VideoOutput(
        extension = extension,
        mime = MimeType.Single("audio/$mime"),
        type = ExtraDataType.Audio
    )

internal fun VideoInfo.originalAudioOutput(track: Int): VideoOutput? =
    when (audioCodecs.getOrNull(track)) {
        "audio/mp4a-latm" -> audioOutput(
            extension = "m4a",
            mime = "mp4"
        )

        "audio/mpeg" -> audioOutput(
            extension = "mp3",
            mime = "mpeg"
        )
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
            VideoOutput(
                extension = imageFormat.extension,
                mime = imageFormat.mimeType,
                type = null
            )

        is VideoParams.ToAnimation -> when (format) {
            AnimationFormat.Gif -> VideoOutput(
                extension = "gif",
                mime = MimeType.Gif,
                type = ExtraDataType.Gif
            )

            AnimationFormat.Apng -> VideoOutput(
                extension = "apng",
                mime = MimeType.Apng,
                type = null
            )

            AnimationFormat.Webp -> VideoOutput(
                extension = "webp",
                mime = MimeType.Webp,
                type = null
            )

            AnimationFormat.Jxl -> VideoOutput(
                extension = "jxl",
                mime = MimeType.Jxl,
                type = null
            )
        }

        is VideoParams.MotionPhotoCreator -> VideoOutput(
            extension = "jpg",
            mime = MimeType.Jpeg,
            type = null
        )

        is VideoParams.MotionPhoto -> if (part == VideoParams.MotionPhoto.Part.Photo) {
            info?.motionPhoto.photoOutput()
        } else VideoOutput(
            extension = "mp4",
            mime = MimeType.Single("video/mp4"),
            type = ExtraDataType.Video
        )

        is VideoParams.ExtractSubtitles -> if (webVtt) {
            VideoOutput(
                extension = "vtt",
                mime = MimeType.Single("text/vtt"),
                type = ExtraDataType.File
            )
        } else {
            VideoOutput(
                extension = "srt",
                mime = MimeType.Single("application/x-subrip"),
                type = ExtraDataType.File
            )
        }

        is VideoParams.ExtractAudio -> when (format) {
            AudioFormat.Original -> info?.originalAudioOutput(track) ?: audioOutput(
                extension = "m4a",
                mime = "mp4"
            )

            AudioFormat.M4a -> audioOutput(
                extension = "m4a",
                mime = "mp4"
            )
            else -> audioOutput(format.name.lowercase())
        }

        else -> VideoOutput(
            extension = container.extension,
            mime = MimeType.Single(container.mime),
            type = ExtraDataType.Video
        )
    }
}

internal fun MotionPhotoInfo?.photoOutput(): VideoOutput = if (this?.heic == true) {
    VideoOutput(
        extension = "heic",
        mime = MimeType.Heic,
        type = null
    )
} else VideoOutput(
    extension = "jpg",
    mime = MimeType.Jpeg,
    type = null
)