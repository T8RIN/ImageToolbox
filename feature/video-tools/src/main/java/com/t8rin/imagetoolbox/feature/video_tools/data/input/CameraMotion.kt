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

package com.t8rin.imagetoolbox.feature.video_tools.data.input

import android.media.Image
import android.net.Uri
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.CameraPath
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.CameraPath.Sample
import com.t8rin.opencv_tools.utils.OpenCV
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfByte
import org.opencv.core.MatOfFloat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.features.Features
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import org.opencv.video.Video
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal suspend fun Uri.cameraPath(onProgress: (Float) -> Unit): CameraPath {
    val info = runInterruptible { videoInfo() }
    val scale = minOf(1f, 384f / maxOf(info.width, info.height))
    val width = (scale * info.width).roundToInt().coerceAtLeast(1)
    val height = (scale * info.height).roundToInt().coerceAtLeast(1)
    val path = mutableListOf<Sample>()
    val durationUs = info.durationMs * 1000
    var percent = -1
    MotionTracker(width, height, info.rotation.mod(360)).use { tracker ->
        MediaDecoder(this, video = true).use { decoder ->
            decoder.frames(0, durationUs) { image, timeUs ->
                currentCoroutineContext().ensureActive()
                val last = path.lastOrNull()
                if (last != null && timeUs - last.timeUs < 15_000) return@frames
                path.add(tracker.track(image, timeUs, last))
                val progress = (timeUs / (info.durationMs * 10)).toInt()
                if (percent != progress) {
                    percent = progress
                    onProgress(progress / 100f)
                }
            }
        }
    }
    currentCoroutineContext().ensureActive()
    require(path.isNotEmpty())
    return CameraPath(path)
}

private class MotionTracker(
    private val width: Int,
    private val height: Int,
    private val rotation: Int
) : OpenCV(), AutoCloseable {
    private val size = if (rotation % 180 == 0) {
        Size(width.toDouble(), height.toDouble())
    } else Size(height.toDouble(), width.toDouble())
    private val window = Size(21.0, 21.0)
    private val scaled = Mat()
    private var previous = Mat()
    private var current = Mat()
    private val corners = MatOfPoint()
    private val points = MatOfPoint2f()
    private val tracked = MatOfPoint2f()
    private val status = MatOfByte()
    private val errors = MatOfFloat()
    private val from = MatOfPoint2f()
    private val to = MatOfPoint2f()
    private val inliers = Mat()

    fun track(image: Image, timeUs: Long, last: Sample?): Sample {
        val plane = image.planes.first()
        val crop = image.cropRect
        val buffer = plane.buffer.duplicate()
        buffer.position(crop.top * plane.rowStride + crop.left)
        val luma = Mat(
            crop.height(),
            crop.width(),
            CvType.CV_8UC1,
            buffer.slice(),
            plane.rowStride.toLong()
        )
        try {
            val target = if (rotation == 0) current else scaled
            Imgproc.resize(luma, target, size, 0.0, 0.0, Imgproc.INTER_AREA)
            when (rotation) {
                90 -> Core.rotate(scaled, current, Core.ROTATE_90_CLOCKWISE)
                180 -> Core.rotate(scaled, current, Core.ROTATE_180)
                270 -> Core.rotate(scaled, current, Core.ROTATE_90_COUNTERCLOCKWISE)
            }
        } finally {
            luma.release()
        }
        val sample = if (last == null) null else estimate(timeUs, last)
        val old = previous
        previous = current
        current = old
        return sample ?: Sample(timeUs, 0f, 0f, 0f, (last?.scene ?: -1) + 1)
    }

    private fun estimate(timeUs: Long, last: Sample): Sample? {
        Features.goodFeaturesToTrack(previous, corners, 150, 0.01, 8.0)
        if (corners.total() < 8) return null
        corners.convertTo(points, CvType.CV_32F)
        Video.calcOpticalFlowPyrLK(previous, current, points, tracked, status, errors, window, 2)
        val found = status.toArray()
        val error = errors.toArray()
        val start = points.toArray()
        val next = tracked.toArray()
        val valid = start.indices.filter { found[it].toInt() != 0 && error[it] < 24 }
        if (valid.size < 8) return null
        from.fromList(valid.map { start[it] })
        to.fromList(valid.map { next[it] })
        val transform = Geometry.estimateAffinePartial2D(from, to, inliers, Geometry.RANSAC, 2.0)
        try {
            if (transform.empty() || Core.countNonZero(inliers) * 2 < valid.size) return null
            val m = DoubleArray(6)
            transform.get(0, 0, m)
            val dx = ((m[0] - 1) * width / 2 + m[1] * height / 2 + m[2]) / width
            val dy = (m[3] * width / 2 + (m[4] - 1) * height / 2 + m[5]) / height
            val angle = atan2(m[3], m[0])
            if (abs(dx) > 0.18 || abs(dy) > 0.18 || abs(angle) > 0.18) return null
            val rotation = last.angle + angle
            val c = cos(rotation)
            val s = sin(rotation)
            return Sample(
                timeUs = timeUs,
                x = last.x + (c * dx + s * dy * height / width).toFloat(),
                y = last.y + (c * dy - s * dx * width / height).toFloat(),
                angle = rotation.toFloat(),
                scene = last.scene
            )
        } finally {
            transform.release()
        }
    }

    override fun close() {
        listOf(
            scaled,
            current,
            previous,
            corners,
            points,
            tracked,
            status,
            errors,
            from,
            to,
            inliers
        )
            .forEach(Mat::release)
    }
}