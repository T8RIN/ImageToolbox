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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.RemoteViews
import com.t8rin.imagetoolbox.feature.widgets.R
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers.WidgetType
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetColors
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.renderWidget
import kotlin.math.min
import com.t8rin.imagetoolbox.core.resources.R as CoreR

fun Context.updateWidgetPreviews() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return

    val manager = AppWidgetManager.getInstance(this)
    for (info in manager.getInstalledProvidersForPackage(packageName, null)) {
        if (info.generatedPreviewCategories and WIDGET_CATEGORY_HOME_SCREEN != 0) continue

        val layout = WidgetType.fromProvider(info.provider.className)?.layout
        val source = when (layout) {
            WidgetLayout.Photo -> CoreR.drawable.filter_preview_source
            WidgetLayout.Slideshow -> CoreR.drawable.filter_preview_source_2
            else -> continue
        }
        val photo = BitmapFactory.decodeResource(
            resources,
            source,
            BitmapFactory.Options().apply { inScaled = false }
        )
        val size = min(photo.width, photo.height)
        val preview = renderWidget(
            context = this,
            config = WidgetConfig(layout = layout),
            width = size,
            height = size,
            colors = WidgetColors(this),
            photos = listOf(photo),
            page = 0
        )
        val views = RemoteViews(packageName, R.layout.widget_photo).apply {
            setImageViewBitmap(R.id.widget_photo, preview.bitmap)
            if (layout == WidgetLayout.Slideshow) {
                setImageViewResource(R.id.widget_controls, R.drawable.slideshow_widget_buttons)
            }
        }
        manager.setWidgetPreview(info.provider, WIDGET_CATEGORY_HOME_SCREEN, views)
    }
}