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
 */package com.t8rin.neural_tools.compare

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.imageTensor
import com.t8rin.neural_tools.openImageSession
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.writeRgbPlanes

object Lpips {
    private const val MODEL = "lpips_alexnet_v01.onnx"
    private const val SIZE = 400
    val model: DownloadableModel
        field = ModelFiles(
            "lpips",
            ModelFiles.Model(
                MODEL, 9_994_671,
                inputs = setOf("input"),
                outputs = listOf("lpips")
            ),
            name = "LPIPS AlexNet"
        )

    fun open(): Session = Session(openImageSession(model.file(MODEL)))

    class Session internal constructor(private val session: OrtSession) : AutoCloseable {
        suspend fun distance(first: Bitmap, second: Bitmap): Float {
            val input = FloatArray(2 * 3 * SIZE * SIZE)
            write(first, input, 0)
            write(second, input, 3 * SIZE * SIZE)
            return imageTensor(input, 2, 3, SIZE, SIZE).use { tensor ->
                session.runCancellable(mapOf("input" to tensor)).use { result ->
                    (result[0] as OnnxTensor).floatBuffer.get()
                }
            }
        }

        private suspend fun write(source: Bitmap, input: FloatArray, offset: Int) {
            val sample = createBitmap(SIZE, SIZE)
            try {
                val scale = SIZE.toFloat() / maxOf(source.width, source.height)
                val width = source.width * scale
                val height = source.height * scale
                val left = (SIZE - width) / 2
                val top = (SIZE - height) / 2
                Canvas(sample).drawBitmap(
                    source, null, RectF(left, top, left + width, top + height),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                sample.writeRgbPlanes(input, offset, Color.WHITE)
            } finally {
                sample.recycle()
            }
        }

        override fun close() = session.close()
    }
}
