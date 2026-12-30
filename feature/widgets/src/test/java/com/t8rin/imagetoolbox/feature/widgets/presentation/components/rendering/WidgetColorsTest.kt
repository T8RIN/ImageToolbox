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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetTool
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetColorsTest {

    private val colors = WidgetColors(
        background = Color.Black,
        icon = Color.White
    )

    @Test
    fun hidingThePanelKeepsTheDefaultButtonFill() {
        for (layout in WidgetLayout.entries.filter { it.hasContainer }) {
            val config = WidgetConfig(
                layout = layout,
                tools = listOf(WidgetTool(id = 1))
            )
            val button = config.toolBackground(
                index = 0,
                colors = colors
            )
            assertEquals(1f, button.alpha, 0f)
            assertEquals(
                button,
                config.copy(opacity = 0f).toolBackground(
                    index = 0,
                    colors = colors
                )
            )
        }
    }

    @Test
    fun buttonOpacityScalesCustomFillWithoutChangingIconTint() {
        val config = WidgetConfig(
            tools = listOf(
                WidgetTool(
                    id = 1,
                    background = Color(0x80FF0000).toArgb(),
                    tint = Color.Blue.toArgb()
                )
            ),
            opacity = 0f,
            buttonOpacity = 0.5f
        )
        assertEquals(
            Color(0x40FF0000),
            config.toolBackground(
                index = 0,
                colors = colors
            )
        )
        assertEquals(
            Color.Blue,
            config.copy(buttonOpacity = 0f).toolTint(
                index = 0,
                colors = colors
            )
        )
    }
}