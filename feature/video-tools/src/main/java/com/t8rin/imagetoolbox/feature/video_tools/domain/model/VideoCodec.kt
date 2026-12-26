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

enum class VideoContainer(
    val title: String,
    val extension: String,
    val mime: String
) {
    Mp4("MP4", "mp4", "video/mp4"),
    Webm("WebM", "webm", "video/webm"),
    ThreeGp("3GP", "3gp", "video/3gpp")
}

enum class VideoCodec(
    val title: String,
    val container: VideoContainer = VideoContainer.Mp4
) {
    Avc("H.264"),
    Hevc("H.265"),
    Av1("AV1"),
    Mp4Vp9("VP9"),
    Mpeg4("MPEG-4 Visual"),
    H263("H.263"),
    Apv("APV"),
    DolbyVision("Dolby Vision"),
    Vp8("VP8", VideoContainer.Webm),
    Vp9("VP9", VideoContainer.Webm),
    ThreeGpAvc("H.264", VideoContainer.ThreeGp),
    ThreeGpMpeg4("MPEG-4 Visual", VideoContainer.ThreeGp),
    ThreeGpH263("H.263", VideoContainer.ThreeGp)
}