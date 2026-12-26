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

data class VideoExportParams(
    val codec: VideoCodec = VideoCodec.Avc,
    val bitrate: Int = 0,
    val audioBitrate: Int = 128,
    val height: Int = 0,
    val fps: Int = 0,
    val removeAudio: Boolean = false,
    val audioSupported: Boolean = true,
    val toneMapHdr: Boolean = false,
    val useOpus: Boolean = false,
    val mp4Mode: Mp4Mode = Mp4Mode.Standard,
    val bitrateMode: VideoBitrateMode = VideoBitrateMode.Auto,
    val keyframeInterval: Int = 0,
    val profile: VideoProfile? = null
) {
    val mute: Boolean get() = removeAudio || !audioSupported

    val opus: Boolean
        get() = when (codec.container) {
            VideoContainer.Webm -> true
            VideoContainer.Mp4 -> useOpus
            VideoContainer.ThreeGp -> false
        }

    internal fun withCodec(codec: VideoCodec, audioSupported: Boolean) = copy(
        codec = codec,
        audioSupported = audioSupported,
        bitrateMode = VideoBitrateMode.Auto,
        profile = null
    )
}

enum class VideoBitrateMode {
    Auto, Cbr, Vbr
}

enum class Mp4Mode {
    Standard, FastStart, Fragmented
}

data class VideoProfile(
    val name: String,
    val id: Int,
    val level: Int
)

internal val VideoParams.exportSettings: VideoExportParams?
    get() = when (this) {
        is VideoParams.Compress -> settings
        is VideoParams.Convert -> settings
        else -> null
    }

internal fun VideoExportParams.frameSize(
    capabilities: VideoCapabilities,
    info: VideoInfo
): Pair<Int, Int>? {
    val sizes = capabilities.frameSizes(codec)
    val targetHeight = height.takeIf { it > 0 } ?: info.height
    return sizes.firstOrNull { it.second <= targetHeight } ?: sizes.lastOrNull()
}