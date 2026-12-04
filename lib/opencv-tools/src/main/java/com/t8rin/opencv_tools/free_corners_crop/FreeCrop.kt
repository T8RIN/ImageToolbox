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

package com.t8rin.opencv_tools.free_corners_crop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Gainmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.t8rin.exif.ExifInterface
import com.t8rin.opencv_tools.free_corners_crop.model.Quad
import com.t8rin.opencv_tools.free_corners_crop.model.distance
import com.t8rin.opencv_tools.free_corners_crop.model.toOpenCVPoint
import com.t8rin.opencv_tools.utils.OpenCV
import com.t8rin.opencv_tools.utils.toBitmap
import com.t8rin.opencv_tools.utils.toMat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import android.graphics.Rect as AndroidRect
import coil3.size.Size as CoilSize

object FreeCrop : OpenCV() {

    suspend fun cropToCache(
        context: Context,
        imageUri: Uri?,
        fallbackBitmap: Bitmap,
        fallbackPoints: List<Offset>,
        sourcePoints: List<Offset>
    ): Uri? = withContext(Dispatchers.Default) {
        runCatching {
            val region = context.loadRegionBitmap(imageUri, sourcePoints, fallbackBitmap)
            val cropped = if (region != null) {
                try {
                    crop(
                        bitmap = region.bitmap,
                        points = region.points
                    )
                } finally {
                    region.bitmap.recycleIfNeeded()
                }
            } else {
                val sourceBitmap = context.loadBitmap(imageUri)
                crop(
                    bitmap = sourceBitmap ?: fallbackBitmap,
                    points = if (sourceBitmap != null) sourcePoints else fallbackPoints
                )
            }
            cropped.cacheAsPng(context)
        }.getOrNull() ?: runCatching {
            crop(
                bitmap = fallbackBitmap,
                points = fallbackPoints
            ).cacheAsPng(context)
        }.getOrNull()
    }

    suspend fun crop(
        bitmap: Bitmap,
        points: List<Offset>
    ): Bitmap = coroutineScope {
        val corners = Quad(
            topLeftCorner = PointF(points[0].x, points[0].y),
            topRightCorner = PointF(points[1].x, points[1].y),
            bottomRightCorner = PointF(points[2].x, points[2].y),
            bottomLeftCorner = PointF(points[3].x, points[3].y)
        )

        val tLC = corners.topLeftCorner.toOpenCVPoint()
        val tRC = corners.topRightCorner.toOpenCVPoint()
        val bRC = corners.bottomRightCorner.toOpenCVPoint()
        val bLC = corners.bottomLeftCorner.toOpenCVPoint()

        val width = min(tLC.distance(tRC), bLC.distance(bRC))
        val height = min(tLC.distance(bLC), tRC.distance(bRC))

        val croppedImage = MatOfPoint2f(
            Point(0.0, 0.0),
            Point(width, 0.0),
            Point(width, height),
            Point(0.0, height),
        )

        val sourceCorners = MatOfPoint2f(tLC, tRC, bRC, bLC)
        try {
            val transform = Geometry.getPerspectiveTransform(sourceCorners, croppedImage)
            try {
                if (bitmap.needsColorPreservingWarp()) {
                    bitmap.warpWithColorInfo(transform, width.toInt(), height.toInt())
                } else {
                    val image = bitmap.toMat()
                    val output = Mat()
                    try {
                        Imgproc.warpPerspective(image, output, transform, Size(width, height))
                    } catch (e: Throwable) {
                        output.release()
                        throw e
                    } finally {
                        image.release()
                    }
                    output.toBitmap()
                }
            } finally {
                transform.release()
            }
        } finally {
            sourceCorners.release()
            croppedImage.release()
        }
    }

}

private fun Bitmap.needsColorPreservingWarp(): Boolean =
    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (colorSpace?.isSrgb == false || config == Bitmap.Config.RGBA_F16)) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && hasGainmap())

private fun Bitmap.warpWithColorInfo(transform: Mat, width: Int, height: Int): Bitmap {
    val coefficients = DoubleArray(9)
    transform.get(0, 0, coefficients)
    val matrix = Matrix().apply {
        setValues(FloatArray(9) { coefficients[it].toFloat() })
        // OpenCV coordinates denote pixel centers. Canvas uses pixel edges.
        preTranslate(-0.5f, -0.5f)
        postTranslate(0.5f, 0.5f)
    }
    val output = drawWarp(width, height, matrix)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        output.gainmap = warpedGainmap(width, height, matrix)
    }
    return output
}

private fun Bitmap.drawWarp(width: Int, height: Int, matrix: Matrix): Bitmap {
    val outputConfig = when {
        config == Bitmap.Config.ALPHA_8 -> Bitmap.Config.ALPHA_8
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                (config == Bitmap.Config.RGBA_F16 || config == Bitmap.Config.HARDWARE) -> Bitmap.Config.RGBA_F16

        else -> Bitmap.Config.ARGB_8888
    }
    val source =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && config == Bitmap.Config.HARDWARE) {
            checkNotNull(copy(outputConfig, false))
        } else this
    val output =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && outputConfig != Bitmap.Config.ALPHA_8) {
            colorSpace?.let { createBitmap(width, height, outputConfig, colorSpace = it) }
        } else null
    val result = output ?: createBitmap(width, height, outputConfig)
    try {
        return result.applyCanvas {
            drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        }
    } finally {
        if (source !== this) source.recycle()
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private fun Bitmap.warpedGainmap(width: Int, height: Int, matrix: Matrix): Gainmap? {
    val original = gainmap ?: return null
    val contents = original.gainmapContents
    val mapWidth = (width * contents.width.toFloat() / this.width).roundToInt().coerceAtLeast(1)
    val mapHeight = (height * contents.height.toFloat() / this.height).roundToInt().coerceAtLeast(1)
    val mapMatrix = Matrix(matrix).apply {
        preScale(
            this@warpedGainmap.width / contents.width.toFloat(),
            this@warpedGainmap.height / contents.height.toFloat()
        )
        postScale(mapWidth / width.toFloat(), mapHeight / height.toFloat())
    }
    val warped = contents.drawWarp(mapWidth, mapHeight, mapMatrix)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        Gainmap(original, warped)
    } else {
        Gainmap(warped).apply {
            original.ratioMin.let { setRatioMin(it[0], it[1], it[2]) }
            original.ratioMax.let { setRatioMax(it[0], it[1], it[2]) }
            original.gamma.let { setGamma(it[0], it[1], it[2]) }
            original.epsilonSdr.let { setEpsilonSdr(it[0], it[1], it[2]) }
            original.epsilonHdr.let { setEpsilonHdr(it[0], it[1], it[2]) }
            minDisplayRatioForHdrTransition = original.minDisplayRatioForHdrTransition
            displayRatioForFullHdr = original.displayRatioForFullHdr
        }
    }
}

private data class RegionBitmap(
    val bitmap: Bitmap,
    val points: List<Offset>
)

@Suppress("DEPRECATION")
private fun Context.loadRegionBitmap(
    uri: Uri?,
    points: List<Offset>,
    preview: Bitmap
): RegionBitmap? {
    uri ?: return null
    if (!hasNormalExifOrientation(uri)) return null

    return runCatching {
        contentResolver.openInputStream(uri)?.use { input ->
            val decoder = BitmapRegionDecoder.newInstance(input, false) ?: return null
            try {
                val rect = points.toBoundingRect(decoder.width, decoder.height)
                    ?: return null
                val bitmap = decoder.decodeRegion(
                    rect,
                    BitmapFactory.Options().apply {
                        inPreferredConfig =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && preview.config == Bitmap.Config.RGBA_F16) {
                                Bitmap.Config.RGBA_F16
                            } else Bitmap.Config.ARGB_8888
                    }
                ) ?: return null
                if (!bitmap.preservesColorInfoOf(preview)) {
                    bitmap.recycle()
                    return null
                }

                RegionBitmap(
                    bitmap = bitmap,
                    points = points.map { point ->
                        Offset(
                            x = point.x - rect.left,
                            y = point.y - rect.top
                        )
                    }
                )
            } finally {
                decoder.recycle()
            }
        }
    }.getOrNull()
}

private fun Bitmap.preservesColorInfoOf(preview: Bitmap): Boolean {
    return !(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            preview.colorSpace?.isSrgb == false && colorSpace != preview.colorSpace) && (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            !preview.hasGainmap() || hasGainmap())
}

private fun Context.hasNormalExifOrientation(uri: Uri): Boolean {
    return runCatching {
        contentResolver.openInputStream(uri)?.use { input ->
            val orientation = ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            )
            orientation == ExifInterface.ORIENTATION_NORMAL || orientation == ExifInterface.ORIENTATION_UNDEFINED
        } == true
    }.getOrDefault(true)
}

private suspend fun Context.loadBitmap(uri: Uri?): Bitmap? {
    uri ?: return null

    return imageLoader.execute(
        ImageRequest.Builder(this)
            .data(uri)
            .size(CoilSize.ORIGINAL)
            .allowHardware(false)
            .build()
    ).image?.toBitmap()
}

private fun List<Offset>.toBoundingRect(
    width: Int,
    height: Int
): AndroidRect? {
    if (isEmpty() || width <= 0 || height <= 0) return null

    val left = floor(minOf { it.x }).toInt()
        .coerceIn(0, (width - 1).coerceAtLeast(0))
    val top = floor(minOf { it.y }).toInt()
        .coerceIn(0, (height - 1).coerceAtLeast(0))
    val right = ceil(maxOf { it.x }).toInt()
        .coerceIn(left + 1, width)
    val bottom = ceil(maxOf { it.y }).toInt()
        .coerceIn(top + 1, height)

    return AndroidRect(left, top, right, bottom)
}

private fun Bitmap.recycleIfNeeded() {
    if (!isRecycled) recycle()
}

private fun Bitmap.cacheAsPng(context: Context): Uri {
    val directory = File(context.cacheDir, "temp").apply(File::mkdirs)
    try {
        val file = File.createTempFile("temp_free_crop_", ".png", directory)
        try {
            FileOutputStream(file).use { output ->
                check(compress(Bitmap.CompressFormat.PNG, 100, output))
            }
            return file.toUri()
        } catch (e: Throwable) {
            file.delete()
            throw e
        }
    } finally {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            gainmap?.gainmapContents?.recycle()
        }
        recycle()
    }
}