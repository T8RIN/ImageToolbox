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

import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers.WidgetType
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetColors
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.renderWidget
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetRendererTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun changingButtonShapeKeepsTheSameToolIcons() {
        val launcher = WidgetType.Launcher.initialConfig()
        for (layout in WidgetLayout.entries.filter { it.hasContainer && !it.hasPhoto }) {
            val config = launcher.copy(
                layout = layout,
                petals = 4,
                shape = 0,
                buttonOpacity = 0f
            )
            val circles = render(config)
            val cookies = render(config.copy(shape = 1))
            assertTrue(layout.name, circles.sameAs(cookies))
        }
    }

    private fun render(config: WidgetConfig) = renderWidget(
        context = context,
        config = config,
        width = 360,
        height = 360,
        colors = WidgetColors(context),
        photos = emptyList(),
        page = 0
    ).bitmap

}