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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.ModelFiles
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

object Lpips {
    private const val MODEL = "lpips_alexnet_v01.tflite"
    private const val CHECKSUM = "5a7a92080a58fe51e7f615d56afdd7e629c5652e5bf4fb6f4f390c46a4b92d3e"
    private const val SIZE = 400
    val model: DownloadableModel
        field = ModelFiles(
            "lpips",
            ModelFiles.Model(
                name = MODEL,
                size = 9_894_844L,
                sha256 = CHECKSUM
            ),
            name = "LPIPS AlexNet"
        )

    fun open(): Session = Session(LiteRtSession(model.file(MODEL), CHECKSUM))

    class Session internal constructor(private val session: LiteRtSession) : AutoCloseable {
        suspend fun distance(first: Bitmap, second: Bitmap): Float {
            val input = FloatArray(2 * 3 * SIZE * SIZE)
            write(first, input, 0)
            write(second, input, 3 * SIZE * SIZE)
            currentCoroutineContext().ensureActive()
            return session.run(input).single()
        }

        private suspend fun write(source: Bitmap, input: FloatArray, offset: Int) {
            val sample = createBitmap(SIZE, SIZE)
            try {
                val scale = SIZE.toFloat() / maxOf(source.width, source.height)
                val width = source.width * scale
                val height = source.height * scale
                val left = (SIZE - width) / 2
                val top = (SIZE - height) / 2
                sample.eraseColor(Color.WHITE)
                Canvas(sample).drawBitmap(
                    source, null, RectF(left, top, left + width, top + height),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                val row = IntArray(SIZE)
                var index = offset
                for (y in 0 until SIZE) {
                    currentCoroutineContext().ensureActive()
                    sample.getPixels(row, 0, SIZE, 0, y, SIZE, 1)
                    for (color in row) {
                        input[index++] = Color.red(color) / 255f
                        input[index++] = Color.green(color) / 255f
                        input[index++] = Color.blue(color) / 255f
                    }
                }
            } finally {
                sample.recycle()
            }
        }

        override fun close() = session.close()
    }
}
