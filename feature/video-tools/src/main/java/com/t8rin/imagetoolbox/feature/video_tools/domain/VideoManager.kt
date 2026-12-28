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

package com.t8rin.imagetoolbox.feature.video_tools.domain

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.CameraPath
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MotionPhotoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCapabilities
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame

internal interface VideoManager<Image, Preview, Output> {

    val capabilities: VideoCapabilities

    suspend fun inspect(
        uri: String,
        animation: Boolean,
        includeImages: Boolean = false
    ): VideoInfo

    suspend fun prepareAnimation(uri: String): Pair<Output, VideoInfo>?

    suspend fun motionVideo(uri: String): Pair<Output, MotionPhotoInfo>

    suspend fun repair(
        uri: String,
        reference: String?,
        onProgress: (Float) -> Unit
    ): Pair<Output, VideoInfo>

    suspend fun cameraPath(uri: String, onProgress: (Float) -> Unit): CameraPath

    suspend fun prepareForEditing(uri: String, info: VideoInfo, params: VideoParams): Output?

    suspend fun cacheFrame(image: Image, format: ImageFormat): Output

    fun releasePreview(file: Output) = releaseFiles(listOf(file))

    fun releaseFiles(files: List<Output>)

    suspend fun readLut(
        uri: String,
        type: VideoFilter.Type = VideoFilter.Type.CubeLut
    ): VideoParams.Filters.Lut

    suspend fun audioDuration(uri: String): Long

    suspend fun analyzeAudio(
        uri: String,
        durationMs: Long,
        track: Int,
        visualize: Boolean,
        onProgress: (Float) -> Unit
    ): AudioAnalysis

    suspend fun frameTimes(uri: String): List<Long>

    suspend fun frames(
        uri: String,
        info: VideoInfo?,
        positions: List<Long>,
        width: Int,
        timestamps: List<Long>? = null,
        onFrame: (Int, Image) -> Unit
    )

    suspend fun preview(
        uris: List<String>,
        info: VideoInfo,
        frame: () -> VideoPreviewFrame
    ): Preview

    suspend fun contactSheetFrames(
        uri: String,
        info: VideoInfo,
        params: VideoParams.ContactSheet,
        size: Int
    ): List<Pair<Long, Image>>

    suspend fun contactSheet(
        info: VideoInfo,
        params: VideoParams.ContactSheet,
        frames: List<Pair<Long, Image>>,
        size: Int
    ): Image

    suspend fun export(
        inputs: List<String>,
        info: VideoInfo,
        params: VideoParams,
        imageInfo: ImageInfo,
        filename: String,
        onProgress: (Float) -> Unit,
        onOutput: suspend (Output) -> Unit
    )
}