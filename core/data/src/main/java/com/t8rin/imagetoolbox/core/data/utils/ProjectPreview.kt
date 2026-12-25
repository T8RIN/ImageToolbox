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

package com.t8rin.imagetoolbox.core.data.utils

import android.graphics.Bitmap
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.utils.putEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

const val PROJECT_PREVIEW_SIZE = 512

fun ZipOutputStream.putProjectPreview(
    image: Bitmap,
    name: String = "preview.png"
) = putEntry(name) {
    val size = maxOf(image.width, image.height)
    val preview = if (size <= PROJECT_PREVIEW_SIZE) image else {
        val scale = PROJECT_PREVIEW_SIZE.toFloat() / size
        image.scale(
            width = (image.width * scale).roundToInt().coerceAtLeast(1),
            height = (image.height * scale).roundToInt().coerceAtLeast(1)
        )
    }
    preview.compress(Bitmap.CompressFormat.PNG, 100, it)
}