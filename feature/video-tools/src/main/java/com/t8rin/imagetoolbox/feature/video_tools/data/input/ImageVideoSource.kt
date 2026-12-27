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

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.t8rin.exif.ExifInterface
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo

private fun Uri.readImage(options: BitmapFactory.Options): Bitmap? =
    appContext.contentResolver.openInputStream(this)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }

internal fun Uri.imageVideoInfo(): VideoInfo = requireNotNull(imageVideoInfoOrNull())

internal fun Uri.imageVideoInfoOrNull(): VideoInfo? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    readImage(bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val exif = appContext.contentResolver.openInputStream(this)?.use { ExifInterface(it) }
    val rotation = exif?.rotationDegrees ?: 0
    val rotated = rotation % 180 != 0
    return imageVideoInfo(
        width = if (rotated) bounds.outHeight else bounds.outWidth,
        height = if (rotated) bounds.outWidth else bounds.outHeight,
        codec = bounds.outMimeType.orEmpty(),
        rotation = rotation,
        isFlipped = exif?.isFlipped == true
    )
}

internal fun imageVideoInfo(
    width: Int,
    height: Int,
    codec: String,
    rotation: Int = 0,
    isFlipped: Boolean = false
) = VideoInfo(
    width = width,
    height = height,
    durationMs = 3000,
    fps = 30f,
    rotation = rotation,
    codec = codec,
    isImage = true,
    isFlipped = isFlipped
)

internal fun Uri.imageVideoFrame(info: VideoInfo, size: Int): Bitmap {
    val longest = maxOf(info.width, info.height)
    val options = BitmapFactory.Options().apply {
        inSampleSize = (longest / size.coerceAtLeast(1)).coerceAtLeast(1).takeHighestOneBit()
    }
    val bitmap = requireNotNull(readImage(options))
    if (info.rotation == 0 && !info.isFlipped) return bitmap

    val transform = Matrix().apply {
        if (info.isFlipped) postScale(-1f, 1f)
        postRotate(info.rotation.toFloat())
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
}