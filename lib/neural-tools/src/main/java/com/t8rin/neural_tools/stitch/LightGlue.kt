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

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.imageTensor
import com.t8rin.neural_tools.openImageSession
import com.t8rin.neural_tools.rgbPlanes
import com.t8rin.neural_tools.runCancellable
import java.nio.LongBuffer

object LightGlue {
    private const val ALIKED = "aliked-n16rot-top1k-640.onnx"
    private const val MATCHER = "lightglue_for_aliked.onnx"
    private const val SIZE = 640
    val model: DownloadableModel
        field = ModelFiles(
            "lightglue",
            ModelFiles.Model(
                ALIKED, 6_438_045,
                inputs = setOf("image"),
                outputs = listOf("keypoints", "descriptors", "scores")
            ),
            ModelFiles.Model(
                MATCHER, 45_844_463,
                inputs = setOf("kpts0", "kpts1", "desc0", "desc1"),
                outputs = listOf("matches0", "mscores0")
            ),
            name = "ALIKED + LightGlue"
        )

    fun isDownloaded() = model.isDownloaded()

    fun open(): Session {
        val detector = openImageSession(model.file(ALIKED))
        return try {
            Session(detector, openImageSession(model.file(MATCHER)))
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
        private val aliked: OrtSession,
        private val matcher: OrtSession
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
            return imageTensor(input, 1, 3, SIZE, SIZE).use { tensor ->
                aliked.runCancellable(mapOf("image" to tensor)).use { result ->
                    val keypoints = (result[0] as OnnxTensor).floatBuffer
                    val descriptorData = (result[1] as OnnxTensor).floatBuffer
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
                    Features(
                        normalized.copyOf(used * 2),
                        imagePoints.copyOf(used * 2),
                        descriptors.copyOf(used * 128)
                    )
                }
            }
        }

        suspend fun match(source: Features, target: Features): List<Match> {
            val sourceCount = source.normalizedPoints.size / 2
            val targetCount = target.normalizedPoints.size / 2
            if (sourceCount < 4 || targetCount < 4) return emptyList()
            imageTensor(source.normalizedPoints, 1, sourceCount, 2).use { sourcePoints ->
                imageTensor(target.normalizedPoints, 1, targetCount, 2).use { targetPoints ->
                    imageTensor(source.descriptors, 1, sourceCount, 128).use { sourceDescriptors ->
                        imageTensor(
                            target.descriptors,
                            1,
                            targetCount,
                            128
                        ).use { targetDescriptors ->
                            return matcher.runCancellable(
                                mapOf(
                                    "kpts0" to sourcePoints,
                                    "kpts1" to targetPoints,
                                    "desc0" to sourceDescriptors,
                                    "desc1" to targetDescriptors
                                )
                            ).use { result ->
                                val matches = (result[0] as OnnxTensor).longBuffer
                                source.matchesWith(target, matches)
                            }
                        }
                    }
                }
            }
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
