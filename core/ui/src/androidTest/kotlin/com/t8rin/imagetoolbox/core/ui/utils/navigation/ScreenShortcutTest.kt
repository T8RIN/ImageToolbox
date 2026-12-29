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

package com.t8rin.imagetoolbox.core.ui.utils.navigation

import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.putScreenExtra
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenShortcutTest {

    @Test
    fun everyToolInTheCatalogOpensFromItsShortcut() {
        val screens = Screen.typedEntries.flatMap { it.entries }
            .plus(Screen.PdfTools.options)
            .plus(Screen.VideoTools.options)
            .plus(Screen.SvgTools.options)
        screens.forEach { screen ->
            assertEquals(screen, Intent().putScreenExtra(screen).getScreenExtra())
        }
    }

    @Test
    fun shortcutIdsOpenTheExpectedTools() {
        fun screenFor(id: Int) = Intent().putExtra("screen_id", id).getScreenExtra()

        assertEquals(Screen.PdfTools.Markup(), screenFor(44))
        assertEquals(Screen.PdfTools.Merge(), screenFor(45))
        assertEquals(Screen.PdfTools.ComicToPdf(), screenFor(135))
        assertEquals(Screen.VideoTools.Preview(), screenFor(136))
        assertEquals(Screen.Photomosaic(), screenFor(73))
        assertEquals(Screen.CodePreview, screenFor(80))
        assertEquals(Screen.SvgTools.ImagesToSvg(), screenFor(24))
        assertEquals(Screen.SvgTools.Editor(), screenFor(89))
        assertEquals(Screen.PdfTools.SanitizePdf(), screenFor(88))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(Screen.Gallery, screenFor(81))
        }
    }
}