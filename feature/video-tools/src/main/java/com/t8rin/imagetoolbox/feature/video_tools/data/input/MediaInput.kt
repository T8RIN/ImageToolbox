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
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.fileSize
import com.t8rin.imagetoolbox.core.utils.getString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.InputStream

internal fun maxMediaBufferSize(): Long = Runtime.getRuntime().run {
    val available = maxMemory() - totalMemory() + freeMemory()
    minOf(available / 2, Int.MAX_VALUE.toLong())
}

internal suspend fun Uri.readMediaBytes(stream: InputStream): ByteArray =
    withContext(Dispatchers.IO) {
        val limit = maxMediaBufferSize()
        require((fileSize() ?: 0L) <= limit) { getString(R.string.file_is_too_large) }

        var data = ByteArray(0)
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var size = 0
        while (true) {
            ensureActive()
            val count = stream.read(buffer)
            if (count < 0) break
            val next = size.toLong() + count
            require(next <= limit) { getString(R.string.file_is_too_large) }
            if (next > data.size) {
                data = data.copyOf(maxOf(next, data.size * 2L).coerceAtMost(limit).toInt())
            }
            buffer.copyInto(data, size, endIndex = count)
            size += count
        }
        ensureActive()
        if (size == data.size) data else data.copyOf(size)
    }