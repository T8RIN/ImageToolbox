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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.export

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.Mp4Box
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.RandomAccessFile

internal fun VideoParams.Metadata.writeMetadata(output: File) {
    if (clear) return

    val tags = mapOf(
        "©nam" to title,
        "©ART" to artist,
        "©cmt" to comment,
        "©alb" to album,
        "©gen" to genre,
        "©day" to year
    ).filterValues { it.isNotEmpty() }
    if (tags.isEmpty()) return

    RandomAccessFile(output, "rw").use { file ->
        val moov = checkNotNull(
            file.findBox(
                type = Mp4Box.TYPE_moov,
                end = file.length()
            )
        )
        val udta = file.findBox(
            type = Mp4Box.TYPE_udta,
            end = moov.end
        )
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { data ->
            if (udta == null) data.box(
                type = "udta",
                block = { writeTags(tags) }
            )
            else data.writeTags(tags)
        }
        file.insert(
            offset = udta?.end ?: moov.end,
            data = bytes.toByteArray()
        )
        file.extend(
            box = moov,
            count = bytes.size()
        )
        if (udta != null) file.extend(
            box = udta,
            count = bytes.size()
        )
    }
}

private fun DataOutputStream.writeTags(tags: Map<String, String>) {
    box(
        type = "meta",
        block = {
            writeInt(0)
            box(
                type = "hdlr",
                block = {
                    writeLong(0)
                    writeBytes("mdirappl")
                    writeLong(0)
                    writeByte(0)
                }
            )
            box(
                type = "ilst",
                block = {
                    tags.forEach { [key, value] ->
                        box(
                            type = key,
                            block = {
                                box(
                                    type = "data",
                                    block = {
                                        writeInt(1)
                                        writeInt(0)
                                        write(value.encodeToByteArray())
                                    }
                                )
                            }
                        )
                    }
                }
            )
        }
    )
}

internal fun DataOutputStream.box(type: String, block: DataOutputStream.() -> Unit) {
    val payload = ByteArrayOutputStream()
    DataOutputStream(payload).use(block)
    writeInt(Mp4Box.HEADER_SIZE + payload.size())
    writeBytes(type)
    payload.writeTo(this)
}

internal class Box(val start: Long, val size: Long) {
    val end = start + size
}

internal fun RandomAccessFile.findBox(type: Int, end: Long): Box? {
    while (filePointer < end) {
        val start = filePointer
        val size = readInt().toLong() and 0xffffffffL
        val name = readInt()
        val length = if (size == 1L) readLong() else size
        check(length in Mp4Box.HEADER_SIZE..end - start)
        if (name == type) return Box(
            start = start,
            size = length
        )
        seek(start + length)
    }
    return null
}

private fun RandomAccessFile.extend(box: Box, count: Int) {
    seek(box.start)
    writeInt((box.size + count).toInt())
}

internal fun RandomAccessFile.insert(offset: Long, data: ByteArray) {
    var end = length()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (end > offset) {
        val count = minOf(end - offset, buffer.size.toLong()).toInt()
        end -= count
        seek(end)
        readFully(buffer, 0, count)
        seek(end + data.size)
        write(buffer, 0, count)
    }
    seek(offset)
    write(data)
}