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

package com.t8rin.neural_tools.svg

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.litert.Q4Decoder
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.openLiteRtInterpreter
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.withCancellableInference
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

object UnlimitedSvg {
    const val SIZE = 2048
    private const val DECODER = "unlimited_svg_q4.tflite"
    private const val TOKENS = "tokens.bin"
    private const val VOCAB_SIZE = 129280
    private const val MAX_TOKENS = 12288
    private const val SVG_END = 127986

    val model: DownloadableModel
        field = ModelFiles(
            "Unlimited-SVG",
            ModelFiles.Model(
                "vision_1.tflite", 98_465_832L,
                sha256 = "26df494e7c26a418c27700f42e6286853a17a22ed9f9afab7e342126297b42b2"
            ),
            ModelFiles.Model(
                "vision_2.tflite", 46_952_236L,
                sha256 = "085eff6cb7b11b551cae2292911c7411a6a94e7dd42faf9ce1a79011c6877d10"
            ),
            ModelFiles.Model(
                "vision_3.tflite", 46_952_236L,
                sha256 = "b4e5f23dcec711f6a1419fdb64dc4bc1c5504cddef38e09f5183988d5332f573"
            ),
            ModelFiles.Model(
                "vision_4.tflite", 60_337_864L,
                sha256 = "dba5827d1eb2e6e3195982e28ece3144cb8703905e3029ce635eff07412a9059"
            ),
            ModelFiles.Model(
                "vision_5.tflite", 153_303_288L,
                sha256 = "43e9250c102f8a3dae0ed6d2988a58f6db6570972534174fc780f6b72cf81ff2"
            ),
            ModelFiles.Model(
                "vision_6.tflite", 151_196_436L,
                sha256 = "c5bf0f3b92d5e51911ae26d94222fa26e9693a710374de53d69242fad787a3fb"
            ),
            ModelFiles.Model(
                "vision_7.tflite", 151_196_436L,
                sha256 = "95dc00dc6a3ba4a34e4c2dc3d7e0f12d19055adb6c7ec517a37a4b375a202fec"
            ),
            ModelFiles.Model(
                "vision_8.tflite", 156_528_432L,
                sha256 = "5b3d4b7cde91563b51ce2a86e5f710c31b6891f27209829801206448d0b4b023"
            ),
            ModelFiles.Model(
                DECODER, 1_854_262_272L,
                sha256 = "51bf1683f204d19f9012bd82c2718f720256914ce4c613376f52187b2b7e8620"
            ),
            ModelFiles.Model(
                TOKENS, 1_076_681L,
                sha256 = "f67a207cbc7a7e5c992b9fc7b9581eaa742a3eac57fde4b73da3813fd9668ebb"
            )
        )

    private val lock = Mutex()

    suspend fun trace(
        bitmap: Bitmap,
        onProgress: (Int) -> Unit
    ): ByteArray = lock.withLock {
        check(model.isDownloaded()) { "Incomplete Unlimited SVG model" }
        val features = encode(bitmap)
        currentCoroutineContext().ensureActive()
        onProgress(0)
        decode(features, onProgress)
    }

    private fun buffer(size: Int): ByteBuffer =
        ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder())

    private suspend fun encode(bitmap: Bitmap): FloatBuffer {
        val scale = SIZE.toFloat() / maxOf(bitmap.width, bitmap.height)
        val x = (SIZE - bitmap.width * scale) / 2
        val y = (SIZE - bitmap.height * scale) / 2
        val bounds = RectF(x, y, SIZE - x, SIZE - y)
        val area = SIZE * SIZE
        val input = buffer(3 * area * Float.SIZE_BYTES).asFloatBuffer()
        val square = createBitmap(SIZE, SIZE)
        try {
            Canvas(square).apply {
                drawColor(Color.rgb(127, 127, 127))
                drawRect(bounds, Paint().apply { color = Color.WHITE })
                drawBitmap(bitmap, null, bounds, Paint(Paint.FILTER_BITMAP_FLAG))
            }
            val row = IntArray(SIZE)
            for (j in 0 until SIZE) {
                currentCoroutineContext().ensureActive()
                square.getPixels(row, 0, SIZE, 0, j, SIZE, 1)
                for (i in row.indices) {
                    val p = j * SIZE + i
                    input.put(p, Color.red(row[i]) / 127.5f - 1f)
                    input.put(p + area, Color.green(row[i]) / 127.5f - 1f)
                    input.put(p + 2 * area, Color.blue(row[i]) / 127.5f - 1f)
                }
            }
        } finally {
            square.recycle()
        }
        var features = input
        var skip: FloatBuffer? = null
        for (stage in 1..8) {
            currentCoroutineContext().ensureActive()
            openLiteRtInterpreter(model.file("vision_$stage.tflite")).use { encoder ->
                val output = buffer(encoder.getOutputTensor(0).numBytes()).asFloatBuffer()
                encoder.runCancellable {
                    if (stage == 8) {
                        runForMultipleInputsOutputs(
                            arrayOf(features, checkNotNull(skip)),
                            mapOf(0 to output)
                        )
                    } else {
                        run(features, output)
                    }
                }
                features = output.apply { rewind() }
                if (stage == 4) skip = features
            }
        }
        return features
    }

    private suspend fun decode(
        features: FloatBuffer,
        onProgress: (Int) -> Unit
    ): ByteArray {
        val vocabulary = ByteBuffer.wrap(model.file(TOKENS).readBytes())
        val offsets = IntArray(VOCAB_SIZE) {
            val size = vocabulary.short.toInt() and 0xffff
            val start = vocabulary.position()
            vocabulary.position(start + size)
            start
        }
        val svg = ByteArrayOutputStream()
        val context = currentCoroutineContext()
        return Q4Decoder(model.file(DECODER)).use { decoder ->
            withCancellableInference { signal ->
                try {
                    signal.setOnCancelListener(decoder::cancel)
                    repeat(MAX_TOKENS) { step ->
                        context.ensureActive()
                        val id = decoder.next(if (step == 0) features else null)
                        context.ensureActive()
                        check(id in offsets.indices) { "Unlimited SVG decoding failed" }
                        val offset = offsets[id]
                        val size = vocabulary.getShort(offset - 2).toInt() and 0xffff
                        svg.write(vocabulary.array(), offset, size)
                        onProgress(step + 1)
                        if (id == SVG_END) return@withCancellableInference svg.toByteArray()
                        if (id == 1) error("Incomplete SVG")
                    }
                    error("Unlimited-SVG token limit reached")
                } finally {
                    signal.setOnCancelListener(null)
                }
            }
        }
    }
}