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

package com.t8rin.imagetoolbox.feature.settings.data

import android.graphics.Bitmap
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.feature.settings.data.keys.toAppBackgroundPhotoData
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPhotoImporter
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

internal class AppBackgroundPhotoImporterImpl @Inject constructor(
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageCompressor: ImageCompressor<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : AppBackgroundPhotoImporter, DispatchersHolder by dispatchersHolder {

    override suspend fun importPhoto(uri: String): String? = withContext(ioDispatcher) {
        val bitmap =
            imageGetter.getImage(data = uri, size = MAX_PHOTO_SIDE) ?: return@withContext null
        val longSide = maxOf(bitmap.width, bitmap.height)
        val photo = if (longSide > MAX_PHOTO_SIDE) {
            val scale = MAX_PHOTO_SIDE.toFloat() / longSide
            bitmap.scale(
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            )
        } else bitmap
        try {
            imageCompressor.compress(
                image = photo,
                imageFormat = ImageFormat.Webp.Lossy,
                quality = Quality.Base(88)
            ).toAppBackgroundPhotoData()
        } finally {
            if (photo !== bitmap) photo.recycle()
        }
    }

    private companion object {
        const val MAX_PHOTO_SIDE = 4096
    }
}