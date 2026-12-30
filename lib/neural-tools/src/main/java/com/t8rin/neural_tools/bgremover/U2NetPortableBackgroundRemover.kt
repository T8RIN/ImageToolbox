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

package com.t8rin.neural_tools.bgremover

import android.util.AtomicFile
import androidx.core.util.tryWrite
import com.t8rin.neural_tools.DownloadProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.update
import java.io.DataInputStream
import java.io.OutputStream

internal object U2NetPortableBackgroundRemover : GenericBackgroundRemover(
    path = "bgremove/u2netp.tflite",
    liteRtChecksum = "fd05c978e281ded1528f56997f7de20e184f386a854717258834b52918449279",
    trainedSize = 320
) {

    init {
        extract()
    }

    override fun startDownload(forced: Boolean): Flow<DownloadProgress> = callbackFlow {
        extract()
        close()
    }

    override fun checkModel(): Boolean {
        extract()
        return super.checkModel()
    }

    @Synchronized
    private fun extract() {
        val file = modelFile
        if (file.length() == 0L) {
            DataInputStream(context.assets.open("u2netp.pack")).use { input ->
                AtomicFile(file).tryWrite { output ->
                    unpack(input, output)
                }
            }
        }
        downloadState.update { true }
    }

    private fun unpack(input: DataInputStream, output: OutputStream) {
        val packed = ByteArray(input.readInt())
        val block = ByteArray(packed.size)
        var remaining = input.available()
        while (remaining > 0) {
            val size = minOf(remaining, packed.size)
            input.readFully(packed, 0, size)
            val count = size / Float.SIZE_BYTES
            for (index in 0 until count) {
                val offset = index * Float.SIZE_BYTES
                block[offset] = packed[index]
                block[offset + 1] = packed[count + index]
                block[offset + 2] = packed[2 * count + index]
                block[offset + 3] = packed[3 * count + index]
            }
            output.write(block, 0, size)
            remaining -= size
        }
    }
}