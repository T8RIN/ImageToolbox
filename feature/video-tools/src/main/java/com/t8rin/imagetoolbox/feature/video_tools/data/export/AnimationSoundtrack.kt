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

package com.t8rin.imagetoolbox.feature.video_tools.data.export

import android.net.Uri
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.animationToVideo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

internal suspend fun VideoExporter.fromAnimation(
    input: Uri,
    info: VideoInfo,
    params: VideoParams.FromAnimation,
    output: File,
    onProgress: (Float) -> Unit
) {
    currentCoroutineContext().ensureActive()
    val soundtrack = params.soundtrack
        ?: return animationToVideo(
            input = input,
            info = info,
            params = params,
            output = output,
            onProgress = onProgress
        )

    val video = File.createTempFile("animation", ".mp4", output.parentFile)
    try {
        animationToVideo(
            input = input,
            info = info,
            params = params,
            output = video,
            onProgress = { onProgress(it * 0.8f) }
        )
        export(
            inputs = listOf(element = video.toUri()),
            params = soundtrack,
            output = output,
            onProgress = { onProgress(0.8f + it * 0.2f) }
        )
    } finally {
        video.delete()
    }
}