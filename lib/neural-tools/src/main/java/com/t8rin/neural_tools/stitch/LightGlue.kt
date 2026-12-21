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

package com.t8rin.neural_tools.stitch

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.openLiteRtInterpreter
import com.t8rin.neural_tools.rgbPlanes
import com.t8rin.neural_tools.runCancellable
import org.tensorflow.lite.Interpreter
import java.nio.FloatBuffer
import java.nio.IntBuffer
import java.nio.LongBuffer

object LightGlue {
    private const val ALIKED = "aliked-n16rot-top1k-640.tflite"
    private const val MATCHER = "lightglue_for_aliked.tflite"
    private const val SIZE = 640
    val model: DownloadableModel
        field = ModelFiles(
            "lightglue",
            ModelFiles.Model(
                ALIKED, 6_568_696,
                sha256 = "63d8b88ec4fa6ba9854295d844d877612b7678beddab7ebe009d698e4efd4a3f"
            ),
            ModelFiles.Model(
                MATCHER, 45_623_460,
                sha256 = "b35b34d72ea8922fa4a31ccd6714bea43eb8ed1e09e02c6a0ea8adb77852e0bd"
            ),
            name = "ALIKED + LightGlue"
        )

    fun isDownloaded() = model.isDownloaded()

    fun open(): Session {
        val detector = openLiteRtInterpreter(model.file(ALIKED))
        return try {
            Session(detector, openLiteRtInterpreter(model.file(MATCHER)))
        } catch (error: Throwable) {
            detector.close()
            throw error
        }
    }

    data class Match(val sourceX: Float, val sourceY: Float, val targetX: Float, val targetY: Float)

    class Features internal constructor(
        internal val normalizedPoints: FloatArray,
        internal val imagePoints: FloatArray,
        internal val descriptors: FloatArray
    ) {
        internal fun matchesWith(target: Features, pairs: LongBuffer): List<Match> =
            buildList(pairs.remaining() / 2) {
                val sourceCount = imagePoints.size / 2
                val targetCount = target.imagePoints.size / 2
                while (pairs.remaining() >= 2) {
                    val from = pairs.get()
                    val to = pairs.get()
                    if (from < 0 || from >= sourceCount || to < 0 || to >= targetCount) continue
                    val i = from.toInt() * 2
                    val j = to.toInt() * 2
                    add(
                        Match(
                            imagePoints[i], imagePoints[i + 1],
                            target.imagePoints[j], target.imagePoints[j + 1]
                        )
                    )
                }
            }
    }

    class Session internal constructor(
        private val aliked: Interpreter,
        private val matcher: Interpreter
    ) : AutoCloseable {

        suspend fun extract(image: Bitmap): Features {
            val scale = SIZE.toFloat() / maxOf(image.width, image.height)
            val width = image.width * scale
            val height = image.height * scale
            val left = (SIZE - width) / 2
            val top = (SIZE - height) / 2
            val sample = createBitmap(SIZE, SIZE)
            val input = try {
                Canvas(sample).drawBitmap(
                    image, null, RectF(left, top, left + width, top + height),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                sample.rgbPlanes()
            } finally {
                sample.recycle()
            }
            aliked.runCancellable {
                runForMultipleInputsOutputs(arrayOf(FloatBuffer.wrap(input)), emptyMap())
            }
            val keypoints = aliked.getOutputTensor(0).asReadOnlyBuffer().asFloatBuffer()
            val descriptorData = aliked.getOutputTensor(1).asReadOnlyBuffer().asFloatBuffer()
            val count = keypoints.limit() / 2
            val normalized = FloatArray(count * 2)
            val imagePoints = FloatArray(count * 2)
            val descriptors = FloatArray(count * 128)
            var used = 0
            for (index in 0 until count) {
                val normX = keypoints[2 * index]
                val normY = keypoints[2 * index + 1]
                val x = ((normX + 1) * (SIZE - 1) / 2 - left) / scale
                val y = ((normY + 1) * (SIZE - 1) / 2 - top) / scale
                if (!x.isFinite() || !y.isFinite() ||
                    x < 0 || y < 0 || x >= image.width || y >= image.height
                ) continue
                normalized[used * 2] = normX
                normalized[used * 2 + 1] = normY
                imagePoints[used * 2] = x
                imagePoints[used * 2 + 1] = y
                descriptorData.position(index * 128)
                descriptorData.get(descriptors, used * 128, 128)
                used++
            }
            if (used == count) return Features(normalized, imagePoints, descriptors)
            return Features(
                normalized.copyOf(used * 2),
                imagePoints.copyOf(used * 2),
                descriptors.copyOf(used * 128)
            )
        }

        suspend fun match(source: Features, target: Features): List<Match> {
            val sourceCount = source.normalizedPoints.size / 2
            val targetCount = target.normalizedPoints.size / 2
            if (sourceCount < 4 || targetCount < 4) return emptyList()
            val targets = IntArray(sourceCount)
            matcher.runCancellable {
                resizeInput(0, intArrayOf(1, sourceCount, 2))
                resizeInput(1, intArrayOf(1, targetCount, 2))
                resizeInput(2, intArrayOf(1, sourceCount, 128))
                resizeInput(3, intArrayOf(1, targetCount, 128))
                runForMultipleInputsOutputs(
                    arrayOf(
                        FloatBuffer.wrap(source.normalizedPoints),
                        FloatBuffer.wrap(target.normalizedPoints),
                        FloatBuffer.wrap(source.descriptors),
                        FloatBuffer.wrap(target.descriptors)
                    ),
                    mapOf(0 to IntBuffer.wrap(targets))
                )
            }
            val pairs = LongBuffer.allocate(sourceCount * 2)
            targets.forEachIndexed { index, match ->
                if (match >= 0) pairs.put(index.toLong()).put(match.toLong())
            }
            pairs.flip()
            return source.matchesWith(target, pairs)
        }

        override fun close() {
            try {
                aliked.close()
            } finally {
                matcher.close()
            }
        }
    }
}
