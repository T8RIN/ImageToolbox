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

package com.t8rin.neural_tools.faces

import android.graphics.Bitmap
import androidx.core.graphics.scale
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.ModelFiles
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.Closeable
import kotlin.math.sqrt

object ArcFace {
    private const val CHECKSUM = "2d6b55eeabee6f85b8a4bff65efab582c28136f3804243d9fe24a06e66dcee73"

    private val models = ModelFiles(
        "faces",
        ModelFiles.Model(
            name = "arcface.tflite",
            size = 136_587_132L,
            sha256 = CHECKSUM
        )
    )

    fun isDownloaded() = models.isDownloaded()
    suspend fun download(onProgress: suspend (Float) -> Unit) = models.download(onProgress)
    fun deleteModels() = models.delete()
    fun openEncoder() = Encoder()

    class Encoder internal constructor() : Closeable {
        private val session = LiteRtSession(models.file("arcface.tflite"), CHECKSUM)

        suspend fun encode(image: Bitmap, face: DetectedFace): FloatArray {
            val box = face.bounds
            val marginX = box.width() * 0.2f
            val marginY = box.height() * 0.2f
            val left = ((box.left - marginX) * image.width).toInt().coerceIn(0, image.width - 1)
            val top = ((box.top - marginY) * image.height).toInt().coerceIn(0, image.height - 1)
            val right =
                ((box.right + marginX) * image.width).toInt().coerceIn(left + 1, image.width)
            val bottom =
                ((box.bottom + marginY) * image.height).toInt().coerceIn(top + 1, image.height)
            val crop = Bitmap.createBitmap(image, left, top, right - left, bottom - top)
            val resized = crop.scale(112, 112)
            val pixels = IntArray(112 * 112)
            resized.getPixels(pixels, 0, 112, 0, 0, 112, 112)
            if (resized !== crop) resized.recycle()
            if (crop !== image) crop.recycle()
            val input = FloatArray(pixels.size * 3)
            pixels.forEachIndexed { index, pixel ->
                input[index * 3] = ((pixel shr 16 and 255) - 127.5f) / 127.5f
                input[index * 3 + 1] = ((pixel shr 8 and 255) - 127.5f) / 127.5f
                input[index * 3 + 2] = ((pixel and 255) - 127.5f) / 127.5f
            }
            currentCoroutineContext().ensureActive()
            val vector = session.run(input)
            check(vector.size == 512 && vector.all(Float::isFinite)) { "Invalid face embedding" }
            val norm = sqrt(vector.sumOf { it.toDouble() * it }).toFloat()
            check(norm > 0f) { "Empty face embedding" }
            return FloatArray(vector.size) { vector[it] / norm }
        }

        override fun close() = session.close()
    }
}