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

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.net.toUri
import androidx.media3.common.MimeTypes
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.FramesConverter
import com.t8rin.imagetoolbox.feature.video_tools.data.input.maxMediaBufferSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.DataOutputStream
import java.io.File
import java.io.OutputStream
import kotlin.math.sqrt

internal fun IntegerSize?.motionCoverSize(maxBytes: Long): IntegerSize {
    val pixels = maxBytes / 8.0
    val side = if (this == null) {
        sqrt(pixels)
    } else {
        val scale = minOf(1.0, sqrt(pixels / width / height))
        maxOf(width, height) * scale
    }.toInt().coerceIn(1, 4096)

    return IntegerSize(
        width = side,
        height = side
    )
}

internal suspend fun VideoExporter.createMotionPhoto(
    input: Uri,
    info: VideoInfo,
    cover: Bitmap?,
    positionMs: Long,
    output: File,
    onProgress: (Float) -> Unit
) = coroutineScope {
    val position = positionMs.coerceIn(0, info.durationMs - 1)
    val video = File.createTempFile("motion", ".mp4", output.parentFile)
    val still = File.createTempFile("cover", ".jpg", output.parentFile)
    try {
        val image = cover ?: input.motionFrame(
            info = info,
            positionMs = position
        )
        still.outputStream().buffered().use {
            check(image.compress(Bitmap.CompressFormat.JPEG, 97, it))
        }
        currentCoroutineContext().ensureActive()
        val copy =
            info.codec in listOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_H265, MimeTypes.VIDEO_AV1) &&
                    info.sizeBytes > 0 && input.hasMp4Header()
        if (!copy) {
            export(
                inputs = listOf(input),
                params = VideoParams.Convert(),
                output = video,
                source = info,
                onProgress = { onProgress(it * 0.9f) }
            )
        }
        val source = if (copy) input else video.toUri()
        val length = if (copy) info.sizeBytes else video.length()
        output.outputStream().buffered().use { stream ->
            stream.writeMotionPhoto(
                still = still,
                timestampUs = position * 1000,
                length = length,
                video = source,
                onProgress = { fraction ->
                    onProgress(if (copy) fraction else 0.9f + 0.1f * fraction)
                }
            )
        }
    } finally {
        video.delete()
        still.delete()
    }
}

private suspend fun Uri.motionFrame(info: VideoInfo, positionMs: Long): Bitmap {
    val size = IntegerSize(
        width = info.width,
        height = info.height
    ).motionCoverSize(maxMediaBufferSize())
    var frame: Bitmap? = null
    FramesConverter.previews(
        input = this,
        positions = listOf(positionMs),
        size = size.width,
        source = info,
        onFrame = { _, bitmap -> frame = bitmap }
    )
    return requireNotNull(frame)
}

private fun Uri.hasMp4Header(): Boolean {
    val stream = appContext.contentResolver.openInputStream(this) ?: return false
    return stream.buffered().use {
        val bytes = ByteArray(12)
        it.read(bytes) == bytes.size && bytes.decodeToString(4, 8) == "ftyp" &&
                bytes.decodeToString(8, 12) != "qt  "
    }
}

private suspend fun OutputStream.writeMotionPhoto(
    still: File,
    timestampUs: Long,
    length: Long,
    video: Uri,
    onProgress: (Float) -> Unit
) {
    val xmp = """
        <x:xmpmeta xmlns:x="adobe:ns:meta/">
          <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
            <rdf:Description rdf:about=""
              xmlns:Camera="http://ns.google.com/photos/1.0/camera/"
              xmlns:Container="http://ns.google.com/photos/1.0/container/"
              xmlns:Item="http://ns.google.com/photos/1.0/container/item/"
              Camera:MotionPhoto="1"
              Camera:MotionPhotoVersion="1"
              Camera:MotionPhotoPresentationTimestampUs="$timestampUs">
              <Container:Directory>
                <rdf:Seq>
                  <rdf:li rdf:parseType="Resource">
                    <Container:Item Item:Mime="image/jpeg" Item:Semantic="Primary" Item:Length="0" Item:Padding="0"/>
                  </rdf:li>
                  <rdf:li rdf:parseType="Resource">
                    <Container:Item Item:Mime="video/mp4" Item:Semantic="MotionPhoto" Item:Length="$length" Item:Padding="0"/>
                  </rdf:li>
                </rdf:Seq>
              </Container:Directory>
            </rdf:Description>
          </rdf:RDF>
        </x:xmpmeta>
    """.trimIndent()
    val packet = "http://ns.adobe.com/xap/1.0/\u0000$xmp".toByteArray()
    still.inputStream().buffered().use { input ->
        require(input.read() == 0xFF && input.read() == 0xD8)
        DataOutputStream(this).apply {
            writeShort(0xFFD8)
            writeShort(0xFFE1)
            writeShort(packet.size + 2)
            write(packet)
        }
        input.copyTo(this)
    }
    val stream = requireNotNull(appContext.contentResolver.openInputStream(video))
    stream.use {
        val buffer = ByteArray(64 * 1024)
        var written = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = it.read(buffer)
            if (count == -1) break
            write(buffer, 0, count)
            written += count
            onProgress(written.toFloat() / length)
        }
        check(written == length)
    }
}