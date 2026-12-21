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
import android.graphics.RectF
import androidx.core.graphics.scale
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.NeuralTool
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.Closeable

class UltraFaceDetector : NeuralTool(), Closeable {

    private val session = LiteRtSession(
        asset = "version-RFB-320.tflite",
        checksum = "f5458d82cef7258dbde195b6492f44f796bc0e11045097aa7677ad7a8921ed03"
    )

    suspend fun detect(image: Bitmap, minimumConfidence: Float = 0.7f): List<DetectedFace> {
        val resized = image.scale(320, 240)
        val pixels = IntArray(320 * 240)
        resized.getPixels(pixels, 0, 320, 0, 0, 320, 240)
        if (resized !== image) resized.recycle()
        val input = FloatArray(pixels.size * 3)
        pixels.forEachIndexed { index, pixel ->
            input[index * 3] = ((pixel shr 16 and 255) - 127f) / 128f
            input[index * 3 + 1] = ((pixel shr 8 and 255) - 127f) / 128f
            input[index * 3 + 2] = ((pixel and 255) - 127f) / 128f
        }
        currentCoroutineContext().ensureActive()
        val faces = session.run(input)
        check(faces.size == 4420 * 6) { "Unexpected UltraFace output dimensions" }
        val candidates = (faces.indices step 6).mapNotNull { index ->
            val confidence = faces[index + 1]
            if (!confidence.isFinite() || confidence < minimumConfidence) return@mapNotNull null
            val bounds = RectF(
                faces[index + 2].coerceIn(0f, 1f),
                faces[index + 3].coerceIn(0f, 1f),
                faces[index + 4].coerceIn(0f, 1f),
                faces[index + 5].coerceIn(0f, 1f)
            )
            DetectedFace(bounds, confidence).takeIf { bounds.width() > 0 && bounds.height() > 0 }
        }.sortedByDescending { it.confidence }
        return buildList {
            for (candidate in candidates) {
                if (none { overlap(it.bounds, candidate.bounds) > 0.3f }) add(candidate)
            }
        }
    }

    private fun overlap(a: RectF, b: RectF): Float {
        val width = (minOf(a.right, b.right) - maxOf(a.left, b.left)).coerceAtLeast(0f)
        val height = (minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)).coerceAtLeast(0f)
        val intersection = width * height
        return intersection / (a.width() * a.height() + b.width() * b.height() - intersection).coerceAtLeast(1e-6f)
    }

    override fun close() = session.close()
}