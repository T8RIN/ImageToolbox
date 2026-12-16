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

package com.t8rin.imagetoolbox.core.ui.widget.image

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import coil3.request.ImageRequest
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.tiff_coder.TiffCoder
import com.t8rin.tiff_coder.coil.tiffPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.beyka.tiffbitmapfactory.CompressionScheme
import java.io.Closeable
import java.io.File

class TiffDocument private constructor(
    val uri: Uri,
    val file: File,
    private val pages: List<Int>
) : Closeable {

    val pageCount: Int get() = pages.size

    fun request(page: Int, thumbnail: Boolean = false): ImageRequest =
        ImageRequest.Builder(appContext)
            .data(file)
            .tiffPage(pages[page])
            .memoryCacheKey(if (thumbnail) "$file#$page-thumb" else "$file#$page")
            .build()

    fun decode(page: Int): Bitmap = checkNotNull(TiffCoder.decode(file, pages[page]))

    internal fun cachePage(page: Int): Uri {
        val prefix = "TIFF_${page + 1}_"
        val tiff = File.createTempFile(prefix, ".tiff", appContext.cacheDir)
        val output =
            if (TiffCoder.copy16BitPage(file, pages[page], tiff, 0, CompressionScheme.LZW)) {
                tiff
            } else {
                tiff.delete()
                File.createTempFile(prefix, ".png", appContext.cacheDir).apply {
                    outputStream().use {
                        check(decode(page).compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                }
            }
        return FileProvider.getUriForFile(appContext, getString(R.string.file_provider), output)
    }

    override fun close() {
        file.delete()
    }

    companion object {
        suspend fun open(uri: Uri): TiffDocument = withContext(Dispatchers.IO) {
            val file = File.createTempFile("pages", ".tiff", appContext.cacheDir)

            try {
                checkNotNull(appContext.contentResolver.openInputStream(uri)).use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val size = input.read(buffer)
                            if (size < 0) break
                            output.write(buffer, 0, size)
                        }
                    }
                }
                val pages = TiffCoder.pageIndices(file)
                require(pages.isNotEmpty())
                TiffDocument(uri, file, pages)
            } catch (t: Throwable) {
                file.delete()
                throw t
            }
        }
    }
}