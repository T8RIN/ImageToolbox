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

data class VideoInfo(
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val fps: Float = 0f,
    val bitrate: Int = 0,
    val sizeBytes: Long = 0,
    val rotation: Int = 0,
    val isHdr: Boolean = false,
    val canPreview: Boolean = true,
    val isImage: Boolean = false,
    val isFlipped: Boolean = false,
    val audioTracks: List<String> = emptyList(),
    val audioCodecs: List<String> = emptyList(),
    val subtitleTracks: Int = 0,
    val textTracks: List<String> = emptyList(),
    val videoProfile: String = "",
    val colorSpace: String = "",
    val audioDetails: List<String> = emptyList(),
    val motionPhoto: MotionPhotoInfo? = null,
    val codec: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val year: String = "",
    val comment: String = ""
)

data class MotionPhotoInfo(
    val photoStart: Long,
    val photoSize: Long,
    val videoStart: Long,
    val videoSize: Long,
    val heic: Boolean
)