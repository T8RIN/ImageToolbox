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

package com.t8rin.imagetoolbox.instrumentation

import android.os.Build
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.navigation.searchText
import com.t8rin.imagetoolbox.feature.media_picker.presentation.GalleryScreen
import com.t8rin.imagetoolbox.feature.palette_pdf.presentation.PalettePdfToolScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.video_tools.presentation.VideoToolsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenCatalogTest {

    @Test
    fun existingToolsKeepTheirGroupAndRelativeOrder() {
        fun assertGroup(title: Int, vararg ids: Int) {
            val group = Screen.typedEntries.single { it.title == title }
            val expected = ids.filter {
                it != GalleryScreen.id || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            }
            assertEquals(expected, group.entries.map { it.id }.filter { it in ids })
        }

        assertGroup(R.string.edit, 0, 1, 25, 3, 38, 2, 15, 37, 13, 70)
        assertGroup(
            R.string.create,
            4, 5, 7, 34, 42, 72, 33, 73, 9, 28, 29, 19, 18, 77, 68, 80, 83, 32, 69, 82
        )
        assertGroup(R.string.image, 11, 17, 14, 78, 71, 81, 8, 40, 35, 12, 10)
        assertGroup(
            R.string.tools,
            16, 93, 26, 27, 30, 43, 84, 20, 6, 36, 91, 22, 41, 23, 21, 31, 90, 39, 85
        )

        val ids = Screen.entries.map { it.id }
        assertEquals(ids.distinct().sorted(), ids)
    }

    @Test
    fun shortcutIdsKeepTheirAssistantKeysAndSearchTerms() {
        fun assertTool(id: Int, key: String, keyword: Int) {
            val screen = Screen.entries.single { it.id == id }
            assertEquals(key, screen.simpleName)
            assertEquals(key, screen.assistantContext().parameters["toolKey"])
            assertTrue(key, keyword.toString() in screen.searchText { it.toString() }.split(' '))
        }

        assertTool(2, "Resize_By_Bytes", R.string.search_keywords_weight_resize)
        assertTool(22, "ArchiveTools", R.string.search_keywords_zip)
        assertTool(24, "Svg", R.string.search_keywords_svg_maker)
        assertTool(25, "Convert", R.string.search_keywords_format_conversion)
        assertTool(75, "PdfTools_Compare", R.string.search_keywords_compare)
        assertTool(76, "PdfTools_ResizePages", R.string.page_size)
        assertTool(88, "PdfTools_Sanitize", R.string.pdf_attachments)
        assertTool(136, "VideoTools_Preview", R.string.play)
    }

    @Test
    fun toolPickersRespectEmptySingleAndMultipleSelections() {
        val inputs = List(3) { "content://provider/$it".toUri() }
        for (count in 0..inputs.size) {
            val uris = inputs.take(count)
            val uri = uris.singleOrNull()
            val pdf = PdfToolsScreen.options(uris)
            assertEquals(count <= 1, PalettePdfToolScreen() in pdf)
            assertEquals(count <= 1, PdfToolsScreen.PdfContactSheet(uris) in pdf)
            assertEquals(count <= 2, PdfToolsScreen.ComparePdf(uris) in pdf)
            assertTrue(PdfToolsScreen.Merge(uris) in pdf)

            val video = VideoToolsScreen.options(uris)
            assertEquals(count == 0, VideoToolsScreen.FromAnimation() in video)
            assertEquals(count == 0, VideoToolsScreen.AudioToVideo() in video)
            assertEquals(count == 0, VideoToolsScreen.MotionPhoto() in video)
            assertEquals(count <= 1, VideoToolsScreen.MotionPhotoCreator(uri) in video)
            assertTrue(VideoToolsScreen.Metadata(uris) in video)

            val svg = SvgToolsScreen.options(uris)
            assertFalse(svg.any { it is SvgToolsScreen.ImagesToSvg })
            assertEquals(count == 1, SvgToolsScreen.Editor(uri) in svg)
            assertTrue(SvgToolsScreen.Optimizer(uris) in svg)
        }

        val allModes = PdfToolsScreen.options(inputs, includeAllModes = true)
        assertTrue(PdfToolsScreen.ComparePdf(inputs) in allModes)
        assertFalse(allModes.any { it is PdfToolsScreen.Split })
    }
}