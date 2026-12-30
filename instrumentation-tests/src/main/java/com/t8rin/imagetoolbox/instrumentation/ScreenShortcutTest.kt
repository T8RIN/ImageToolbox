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

import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.putScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.code_preview.presentation.CodePreviewScreen
import com.t8rin.imagetoolbox.feature.media_picker.presentation.GalleryScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.photomosaic.presentation.PhotomosaicScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.video_tools.presentation.VideoToolsScreen
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenShortcutTest {

    @Test
    fun everyToolInTheCatalogOpensFromItsShortcut() {
        Screen.entries.forEach { screen ->
            assertEquals(screen, Intent().putScreenExtra(screen).getScreenExtra())
        }
    }

    @Test
    fun shortcutIdsOpenTheExpectedTools() {
        fun screenFor(id: Int) = Intent().putExtra("screen_id", id).getScreenExtra()

        assertEquals(PdfToolsScreen.Markup(), screenFor(44))
        assertEquals(PdfToolsScreen.Merge(), screenFor(45))
        assertEquals(PdfToolsScreen.ComicToPdf(), screenFor(135))
        assertEquals(VideoToolsScreen.Preview(), screenFor(136))
        assertEquals(PhotomosaicScreen(), screenFor(73))
        assertEquals(CodePreviewScreen, screenFor(80))
        assertEquals(SvgToolsScreen.ImagesToSvg(), screenFor(24))
        assertEquals(SvgToolsScreen.Editor(), screenFor(89))
        assertEquals(PdfToolsScreen.SanitizePdf(), screenFor(88))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(GalleryScreen, screenFor(81))
        }
    }
}