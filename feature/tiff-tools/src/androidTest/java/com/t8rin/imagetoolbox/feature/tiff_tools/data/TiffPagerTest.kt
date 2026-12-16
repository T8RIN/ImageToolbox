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

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.ui.widget.image.TiffPages
import com.t8rin.imagetoolbox.core.ui.widget.image.rememberTiffPages
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.tiff_coder.TiffCoder
import org.beyka.tiffbitmapfactory.CompressionScheme
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import java.io.File

class TiffPagerTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun swipingBetweenFilesKeepsBothVisibleDocuments() {
        val files = List(4) { File.createTempFile("pager", ".tiff", appContext.cacheDir) }
        try {
            val bitmap = createBitmap(8, 8)
            files.forEach { file ->
                repeat(2) { page ->
                    TiffCoder.savePage(file, bitmap, page, CompressionScheme.LZW, null)
                }
            }
            val uris = files.map { it.toUri() }
            lateinit var pager: PagerState
            val documents = mutableStateOf(emptyMap<Int, TiffPages>())
            compose.setContent {
                pager = rememberPagerState(initialPage = 1) { uris.size }
                val pages = rememberTiffPages(pager, uriAt = uris::get)
                SideEffect { documents.value = pages }
            }
            compose.waitUntil(10_000) { documents.value.size == 3 }
            val before = documents.value
            compose.runOnIdle { pager.requestScrollToPage(2) }
            compose.waitUntil(10_000) { 3 in documents.value }
            assertSame(before.getValue(1), documents.value[1])
            assertSame(before.getValue(2), documents.value[2])
        } finally {
            files.forEach { it.delete() }
        }
    }
}