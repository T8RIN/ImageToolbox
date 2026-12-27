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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.awxkee.jxlcoderlibjxl.JxlCoder
import com.t8rin.imagetoolbox.core.data.image.utils.static
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.VideoLookup
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Lut
import java.io.File

private const val LOOKUP_SIZE = 512

internal val Type.lookupResource: Int?
    get() = (registration.effect as? VideoLookup)?.resource

internal fun Int.decodeLookup(): Bitmap = appContext.resources.openRawResource(this).use { stream ->
    when (this) {
        R.drawable.lookup, R.drawable.lookup_amatorka, R.drawable.lookup_soft_elegance_2 ->
            requireNotNull(BitmapFactory.decodeStream(stream))

        else -> JxlCoder.decode(stream.readBytes())
    }
}

internal suspend fun String.readLookupBitmap(): Bitmap {
    val request = ImageRequest.Builder(appContext)
        .data(this)
        .static()
        .allowHardware(false)
        .size(LOOKUP_SIZE)
        .build()
    val bitmap = requireNotNull(appContext.imageLoader.execute(request).image).toBitmap()
    require(bitmap.width == bitmap.height)
    return bitmap.scale(LOOKUP_SIZE, LOOKUP_SIZE)
}

internal fun Bitmap.lookupTable(): Lut.Table {
    val colors = IntArray(width * height)
    getPixels(colors, 0, width, 0, 0, width, height)
    return Lut.Table(
        size = width,
        colors = colors
    )
}

internal fun Lut.Table.lookupBitmap(): Bitmap = createBitmap(size, size).apply {
    setPixels(colors, 0, size, 0, 0, size, size)
}

internal fun File.validateLookupImage() {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    require(bounds.outWidth == LOOKUP_SIZE && bounds.outHeight == LOOKUP_SIZE && bounds.outMimeType == "image/png")
    requireNotNull(BitmapFactory.decodeFile(path)).recycle()
}