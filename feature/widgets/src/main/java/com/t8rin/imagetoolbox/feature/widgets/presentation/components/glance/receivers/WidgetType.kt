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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers

import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.t8rin.imagetoolbox.collage_maker.presentation.CollageMakerScreen
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.crop.presentation.CropScreen
import com.t8rin.imagetoolbox.feature.draw.presentation.DrawScreen
import com.t8rin.imagetoolbox.feature.filters.presentation.FilterScreen
import com.t8rin.imagetoolbox.feature.palette_tools.presentation.PaletteToolsScreen
import com.t8rin.imagetoolbox.feature.pick_color.presentation.PickColorFromImageScreen
import com.t8rin.imagetoolbox.feature.resize_convert.presentation.ResizeAndConvertScreen
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetTool

internal enum class WidgetType(
    val receiver: Class<out GlanceAppWidgetReceiver>,
    val layout: WidgetLayout,
    val title: Int,
    val columns: Int,
    val rows: Int
) {
    Launcher(
        receiver = LauncherWidgetReceiver::class.java,
        layout = WidgetLayout.Flower,
        title = R.string.widget_launcher,
        columns = 3,
        rows = 3
    ),
    SmallLauncher(
        receiver = SmallLauncherWidgetReceiver::class.java,
        layout = WidgetLayout.Grid,
        title = R.string.widget_launcher,
        columns = 2,
        rows = 2
    ),
    SingleTool(
        receiver = SingleToolWidgetReceiver::class.java,
        layout = WidgetLayout.Single,
        title = R.string.widget_single_tool,
        columns = 1,
        rows = 1
    ),
    Photo(
        receiver = PhotoWidgetReceiver::class.java,
        layout = WidgetLayout.Photo,
        title = R.string.widget_photo,
        columns = 2,
        rows = 2
    ),
    PhotoTools(
        receiver = PhotoToolsWidgetReceiver::class.java,
        layout = WidgetLayout.PhotoTools,
        title = R.string.widget_photo_tools,
        columns = 4,
        rows = 2
    ),
    PhotoGrid(
        receiver = PhotoGridWidgetReceiver::class.java,
        layout = WidgetLayout.PhotoGrid,
        title = R.string.widget_photo_grid,
        columns = 4,
        rows = 2
    ),
    Slideshow(
        receiver = SlideshowWidgetReceiver::class.java,
        layout = WidgetLayout.Slideshow,
        title = R.string.widget_slideshow,
        columns = 2,
        rows = 2
    );

    fun initialConfig() = when (layout) {
        WidgetLayout.Photo, WidgetLayout.Slideshow -> WidgetConfig(layout = layout)
        WidgetLayout.PhotoGrid -> WidgetConfig(
            layout = layout,
            shape = 38,
            columns = 2
        )

        WidgetLayout.Single -> WidgetConfig(
            layout = layout,
            shape = 1,
            tools = listOf(WidgetTool(CropScreen().id))
        )

        WidgetLayout.Grid -> WidgetConfig(
            layout = layout,
            columns = 2,
            shape = -1,
            tools = listOf(
                CropScreen(),
                PaletteToolsScreen(),
                FilterScreen(),
                CollageMakerScreen()
            ).map {
                WidgetTool(it.id)
            }
        )

        WidgetLayout.PhotoTools -> WidgetConfig(
            layout = layout,
            shape = -1,
            tools = listOf(
                CropScreen(),
                PickColorFromImageScreen(),
                PaletteToolsScreen(),
                FilterScreen(),
                ResizeAndConvertScreen(),
                DrawScreen()
            ).map {
                WidgetTool(it.id)
            }
        )

        else -> WidgetConfig(
            shape = -1,
            tools = listOf(
                CropScreen(),
                PaletteToolsScreen(),
                FilterScreen(),
                CollageMakerScreen(),
                ResizeAndConvertScreen(),
                PickColorFromImageScreen()
            ).map {
                WidgetTool(it.id)
            }
        )
    }

    companion object {
        fun fromProvider(provider: String) = entries.find { it.receiver.name == provider }
    }
}