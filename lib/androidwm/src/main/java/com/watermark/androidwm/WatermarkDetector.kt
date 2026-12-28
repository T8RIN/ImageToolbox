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
import android.graphics.BitmapFactory
import android.util.Base64
import com.t8rin.trickle.Watermark.extractFdWatermark
import com.t8rin.trickle.Watermark.extractLsbWatermark
import kotlinx.coroutines.runInterruptible

sealed interface DetectedWatermark {
    data class Text(val text: String) : DetectedWatermark
    data class Image(val bitmap: Bitmap) : DetectedWatermark
}

suspend fun Bitmap.detectWatermark(): DetectedWatermark? = runInterruptible {
    extractLsbWatermark(this, false)?.let(DetectedWatermark::Text)
        ?: extractLsbWatermark(this, true)?.decodeWatermark()
        ?: extractFdWatermark(this, false)?.let(DetectedWatermark::Text)
        ?: extractFdWatermark(this, true)?.decodeWatermark()
}

private fun String.decodeWatermark(): DetectedWatermark.Image? = runCatching {
    val bytes = Base64.decode(this, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let(DetectedWatermark::Image)
}.getOrNull()