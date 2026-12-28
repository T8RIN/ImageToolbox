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

package com.t8rin.crop.advanced.util

import android.content.Context
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import com.t8rin.exif.ExifInterface
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import java.io.IOException
import kotlin.math.hypot

internal object BitmapLoadUtils {

    private const val TAG = "BitmapLoadUtils"

    fun openRegionDecoder(path: String): BitmapRegionDecoder? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BitmapRegionDecoder.newInstance(path)
        } else {
            BitmapRegionDecoder.newInstance(path, false)
        }

    fun getExifOrientation(context: Context, imageUri: Uri): Int = try {
        context.contentResolver.openInputStream(imageUri)?.use {
            ImageHeaderParser.getOrientation(it)
        } ?: ExifInterface.ORIENTATION_UNDEFINED
    } catch (e: IOException) {
        e.makeLog(TAG, Logger.Level.Error) { "getExifOrientation: $imageUri" }
        ExifInterface.ORIENTATION_UNDEFINED
    }

    fun calculateMaxBitmapSize(context: Context): Int {
        val size = context.resources.displayMetrics
        var maxSize = hypot(size.widthPixels.toDouble(), size.heightPixels.toDouble()).toInt()
        val canvas = Canvas()
        val maxCanvasSize = minOf(canvas.maximumBitmapWidth, canvas.maximumBitmapHeight)
        if (maxCanvasSize > 0) maxSize = minOf(maxSize, maxCanvasSize)
        val maxTextureSize = EglUtils.getMaxTextureSize()
        if (maxTextureSize > 0) maxSize = minOf(maxSize, maxTextureSize)
        "maxBitmapSize: $maxSize".makeLog(TAG)
        return maxSize
    }
}