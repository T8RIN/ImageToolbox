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

package com.watermark.androidwm

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.util.Base64
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.t8rin.trickle.Watermark.embedFdWatermark
import com.t8rin.trickle.Watermark.embedLsbWatermark
import kotlinx.coroutines.runInterruptible
import java.io.ByteArrayOutputStream

class WatermarkBuilder(
    image: Bitmap,
    resizeBackgroundImg: Boolean,
    private val watermark: Watermark
) {
    private val background = if (resizeBackgroundImg) image.resize() else image

    fun draw(
        positionX: Float,
        positionY: Float,
        rotation: Int,
        isTileMode: Boolean,
        paint: Paint
    ): Bitmap {
        val bitmap = watermark.asBitmap(background).rotate(rotation)
        return createBitmap(
            width = background.width,
            height = background.height,
            config = requireNotNull(background.config)
        ).applyCanvas {
            drawBitmap(background, 0f, 0f, null)
            if (isTileMode) {
                paint.shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                drawRect(clipBounds, paint)
            } else {
                drawBitmap(
                    bitmap,
                    positionX * background.width,
                    positionY * background.height,
                    paint
                )
            }
        }
    }

    suspend fun embed(isLSB: Boolean): Bitmap? = runInterruptible {
        val payload = when (watermark) {
            is Watermark.Text -> watermark.text
            is Watermark.Image -> {
                val bitmap = watermark.asBitmap(background)
                if (isLSB) {
                    bitmap.encode(Bitmap.CompressFormat.PNG, 100)
                } else {
                    bitmap.encodeForFd() ?: return@runInterruptible null
                }
            }
        }
        val result = createBitmap(background.width, background.height)
        val isImage = watermark is Watermark.Image
        val success = if (isLSB) {
            embedLsbWatermark(background, result, payload, isImage)
        } else {
            embedFdWatermark(background, result, payload, isImage)
        }
        if (success) result else null
    }

    private fun Bitmap.encodeForFd(): String? {
        val blocks = (background.width / 8).toLong() * (background.height / 8)
        val capacity = (blocks - 64) / 8
        var bitmap = this
        while (true) {
            for (quality in 85 downTo 35 step 10) {
                val encoded = bitmap.encode(Bitmap.CompressFormat.JPEG, quality)
                if (encoded.length <= capacity) return encoded
            }
            if (bitmap.width == 1 && bitmap.height == 1) return null
            bitmap = bitmap.scale(
                width = (bitmap.width * 3 / 4).coerceAtLeast(1),
                height = (bitmap.height * 3 / 4).coerceAtLeast(1)
            )
        }
    }

    private fun Bitmap.encode(
        format: Bitmap.CompressFormat,
        quality: Int
    ): String {
        val output = ByteArrayOutputStream()
        compress(format, quality, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    private fun Bitmap.rotate(rotation: Int): Bitmap {
        val matrix = Matrix().apply {
            setRotate(rotation.toFloat(), width / 2f, height / 2f)
        }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }
}