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

package com.t8rin.opencv_tools.red_eye

import android.graphics.Bitmap
import android.graphics.Rect
import com.t8rin.opencv_tools.utils.OpenCV
import com.t8rin.opencv_tools.utils.toBitmap
import com.t8rin.opencv_tools.utils.toMat
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc

object RedEyeRemover : OpenCV() {

    suspend fun removeRedEyes(
        bitmap: Bitmap,
        eyes: List<Rect>,
        redThreshold: Double = 150.0
    ): Bitmap = coroutineScope {
        ensureActive()
        val srcMat = bitmap.toMat()

        val resultMat = Mat()
        val kernel = Mat()
        try {
            Imgproc.cvtColor(srcMat, srcMat, Imgproc.COLOR_RGBA2BGR)
            srcMat.copyTo(resultMat)
            for (rect in eyes) {
                ensureActive()
                val eyeMat = srcMat.submat(rect.top, rect.bottom, rect.left, rect.right)
                val resultEye = resultMat.submat(rect.top, rect.bottom, rect.left, rect.right)
                val channels = ArrayList<Mat>()
                val bg = Mat()
                val maskRed = Mat()
                val maskCmp = Mat()
                val redEyeMask = Mat()
                val dilatedMask = Mat()
                val meanMat = Mat()
                val mean3 = Mat()
                val eyeOut = Mat()
                var filledMask: Mat? = null
                try {
                    Core.split(eyeMat, channels)
                    val blue = channels[0]
                    val green = channels[1]
                    val red = channels[2]
                    Core.add(blue, green, bg)
                    Imgproc.threshold(red, maskRed, redThreshold, 255.0, Imgproc.THRESH_BINARY)
                    Core.compare(red, bg, maskCmp, Core.CMP_GT)
                    Core.bitwise_and(maskRed, maskCmp, redEyeMask)
                    filledMask = fillHoles(redEyeMask)
                    Imgproc.dilate(filledMask, dilatedMask, kernel, Point(-1.0, -1.0), 3)
                    Core.divide(bg, Scalar(2.0), meanMat)
                    Core.merge(listOf(meanMat, meanMat, meanMat), mean3)
                    eyeMat.copyTo(eyeOut)
                    mean3.copyTo(eyeOut, dilatedMask)
                    eyeOut.copyTo(resultEye)
                } finally {
                    eyeMat.release()
                    resultEye.release()
                    channels.forEach(Mat::release)
                    bg.release()
                    maskRed.release()
                    maskCmp.release()
                    redEyeMask.release()
                    filledMask?.release()
                    dilatedMask.release()
                    meanMat.release()
                    mean3.release()
                    eyeOut.release()
                }
            }
            Imgproc.cvtColor(resultMat, resultMat, Imgproc.COLOR_BGR2RGBA)
            resultMat.toBitmap()
        } finally {
            srcMat.release()
            resultMat.release()
            kernel.release()
        }
    }

    private fun fillHoles(mask: Mat): Mat {
        val maskFloodfill = mask.clone()
        val rows = maskFloodfill.rows()
        val cols = maskFloodfill.cols()
        val floodfillMask = Mat.zeros(rows + 2, cols + 2, CvType.CV_8UC1)
        try {
            Imgproc.floodFill(maskFloodfill, floodfillMask, Point(0.0, 0.0), Scalar(255.0))
            Core.bitwise_not(maskFloodfill, maskFloodfill)
            Core.bitwise_or(maskFloodfill, mask, maskFloodfill)
            return maskFloodfill
        } catch (t: Throwable) {
            maskFloodfill.release()
            throw t
        } finally {
            floodfillMask.release()
        }
    }
}