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

package com.t8rin.neural_tools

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

internal fun openImageSession(
    file: File,
    intraOpThreads: Int = 4,
    interOpThreads: Int = 1,
    configure: OrtSession.SessionOptions.() -> Unit = {}
): OrtSession = OrtSession.SessionOptions().use { options ->
    options.setIntraOpNumThreads(intraOpThreads)
    options.setInterOpNumThreads(interOpThreads)
    if (Build.HARDWARE == "ranchu" || Build.HARDWARE == "goldfish") {
        options.addConfigEntry("mlas.disable_kleidiai", "1")
    }
    options.configure()
    OrtEnvironment.getEnvironment().createSession(file.absolutePath, options)
}

internal fun imageTensor(values: FloatArray, vararg shape: Int): OnnxTensor =
    OnnxTensor.createTensor(
        OrtEnvironment.getEnvironment(),
        FloatBuffer.wrap(values),
        shape.map(Int::toLong).toLongArray()
    )

internal suspend fun Bitmap.rgbPlanes(): FloatArray =
    FloatArray(width * height * 3).also { writeRgbPlanes(it) }

internal suspend fun Bitmap.writeRgbPlanes(
    result: FloatArray,
    offset: Int = 0,
    background: Int = Color.BLACK,
    rowStride: Int = width,
    planeSize: Int = rowStride * height,
    signed: Boolean = false
) {
    require(rowStride >= width && planeSize >= rowStride * height)
    require(offset >= 0 && result.size - offset >= 3 * planeSize)
    val pixels = IntArray(width)
    val job = currentCoroutineContext()
    val backgroundRed = Color.red(background)
    val backgroundGreen = Color.green(background)
    val backgroundBlue = Color.blue(background)
    for (y in 0 until height) {
        job.ensureActive()
        getPixels(pixels, 0, width, 0, y, width, 1)
        val start = offset + y * rowStride
        for (x in pixels.indices) {
            val color = pixels[x]
            val opacity = (color ushr 24) / 255f
            val transparency = 1f - opacity
            val red = (((color ushr 16) and 255) * opacity + backgroundRed * transparency) / 255f
            val green = (((color ushr 8) and 255) * opacity + backgroundGreen * transparency) / 255f
            val blue = ((color and 255) * opacity + backgroundBlue * transparency) / 255f
            val index = start + x
            result[index] = if (signed) red * 2f - 1f else red
            result[planeSize + index] = if (signed) green * 2f - 1f else green
            result[2 * planeSize + index] = if (signed) blue * 2f - 1f else blue
        }
    }
}
