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

package com.t8rin.imagetoolbox.feature.video_tools.data.input

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceInputStream
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.extractor.metadata.MotionPhotoMetadata
import androidx.media3.inspector.MetadataRetriever
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.mimeType
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MotionPhotoInfo
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import java.io.EOFException
import java.io.File
import java.util.UUID

@OptIn(UnstableApi::class)
internal suspend fun Uri.extractMotionVideo(): Pair<File, MotionPhotoInfo> {
    val motion = runInterruptible {
        MetadataRetriever.Builder(appContext, MediaItem.fromUri(this)).build().use { retriever ->
            val groups = retriever.retrieveTrackGroups().get()
            for (index in 0 until groups.length) {
                val entries = groups[index].getFormat(0).metadata ?: continue
                for (entry in 0 until entries.length()) {
                    val item = entries[entry] as? MotionPhotoMetadata ?: continue
                    if (item.photoSize <= 0 || item.videoSize <= 0) continue
                    return@use MotionPhotoInfo(
                        photoStart = item.photoStartPosition,
                        photoSize = item.photoSize,
                        videoStart = item.videoStartPosition,
                        videoSize = item.videoSize,
                        heic = mimeType() in listOf("image/heic", "image/heif")
                    )
                }
            }
            error(getString(R.string.video_no_motion))
        }
    }
    val folder = File(appContext.cacheDir, "cache/${UUID.randomUUID()}")
    check(folder.mkdirs())
    val output = File(folder, "motion.mp4")
    try {
        copyPart(motion.videoStart, motion.videoSize, output)
        return output to motion
    } catch (throwable: Throwable) {
        folder.deleteRecursively()
        throw throwable
    }
}

@OptIn(UnstableApi::class)
internal suspend fun Uri.copyPart(start: Long, size: Long, output: File) {
    val source = DefaultDataSource.Factory(appContext).createDataSource()
    val spec = DataSpec.Builder().setUri(this).setPosition(start).setLength(size).build()
    DataSourceInputStream(source, spec).use { input ->
        output.outputStream().use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (input.bytesRead() < size) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) throw EOFException()
                stream.write(buffer, 0, count)
            }
        }
    }
}