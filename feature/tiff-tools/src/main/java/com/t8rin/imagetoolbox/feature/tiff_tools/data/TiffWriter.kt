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

package com.t8rin.imagetoolbox.feature.tiff_tools.data

import android.graphics.Bitmap
import android.net.Uri
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.ui.widget.image.TiffDocument
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.extension
import com.t8rin.tiff_coder.TiffCoder
import com.t8rin.trickle.colorProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import org.beyka.tiffbitmapfactory.CompressionScheme
import java.io.File

suspend fun writeTiff(
    pageCount: Int,
    quality: Quality.Tiff,
    sourceUri: (Int) -> Uri? = { null },
    getImage: suspend (Int) -> Bitmap,
    onProgress: () -> Unit,
    onComplete: suspend (File) -> Unit
) = withContext(Dispatchers.IO) {
    val file = File.createTempFile("images", ".tiff", appContext.cacheDir)
    val compression = CompressionScheme.entries[quality.compressionScheme]
    try {
        repeat(pageCount) { index ->
            currentCoroutineContext().ensureActive()
            val uri = sourceUri(index)
            val copied = uri != null && uri.extension()?.lowercase() in listOf(
                "tif",
                "tiff"
            ) && TiffDocument.open(uri).use { document ->
                runInterruptible {
                    TiffCoder.copy16BitPage(document.file, 0, file, index, compression)
                }
            }
            if (!copied) {
                val source = getImage(index)
                runInterruptible {
                    TiffCoder.savePage(
                        file = file,
                        bitmap = source,
                        page = index,
                        compression = compression,
                        iccProfile = source.colorProfile()
                    )
                }
            }
            onProgress()
        }
        currentCoroutineContext().ensureActive()
        onComplete(file)
    } finally {
        file.delete()
    }
}