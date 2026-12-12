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
 */package com.t8rin.neural_tools

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.FloatBuffer

internal fun openImageSession(file: File): OrtSession = OrtSession.SessionOptions().use { options ->
    options.setIntraOpNumThreads(4)
    options.setInterOpNumThreads(1)
    if (Build.HARDWARE == "ranchu" || Build.HARDWARE == "goldfish") {
        options.addConfigEntry("mlas.disable_kleidiai", "1")
    }
    OrtEnvironment.getEnvironment().createSession(file.absolutePath, options)
}

internal fun imageTensor(values: FloatArray, vararg shape: Int): OnnxTensor =
    OnnxTensor.createTensor(
        OrtEnvironment.getEnvironment(),
        FloatBuffer.wrap(values),
        shape.map(Int::toLong).toLongArray()
    )

internal suspend fun Bitmap.rgbPlanes(background: Int = Color.BLACK): FloatArray {
    val size = width * height
    val pixels = IntArray(width)
    val result = FloatArray(size * 3)
    val job = currentCoroutineContext()
    for (y in 0 until height) {
        job.ensureActive()
        getPixels(pixels, 0, width, 0, y, width, 1)
        for (x in pixels.indices) {
            val color = pixels[x]
            val opacity = Color.alpha(color) / 255f
            val transparency = 1f - opacity
            val index = y * width + x
            result[index] =
                (Color.red(color) * opacity + Color.red(background) * transparency) / 255f
            result[size + index] =
                (Color.green(color) * opacity + Color.green(background) * transparency) / 255f
            result[2 * size + index] =
                (Color.blue(color) * opacity + Color.blue(background) * transparency) / 255f
        }
    }
    return result
}
