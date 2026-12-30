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
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.util.SizeF
import android.widget.RemoteViews
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.LocalState
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.fillMaxSize
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.feature.widgets.R
import com.t8rin.imagetoolbox.feature.widgets.di.WidgetEntryPoint
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetState
import com.t8rin.imagetoolbox.feature.widgets.presentation.WidgetConfigurationActivity
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetColors
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetRender
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.renderWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal class ToolboxWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    private fun DpSize.renderSize(
        context: Context,
        appWidgetId: Int,
        variants: Int
    ): IntSize? {
        val metrics = context.resources.displayMetrics
        val budget = metrics.widthPixels.toFloat() * metrics.heightPixels / variants
        val [w, h] = if (width <= 0.dp || height <= 0.dp) {
            // Until the launcher reports its cells, allow for upscaling the default widget.
            val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
                ?: return null
            IntSize(
                width = info.minWidth * 2,
                height = info.minHeight * 2
            )
        } else {
            IntSize(
                width = (width.value * metrics.density).roundToInt().coerceAtLeast(1),
                height = (height.value * metrics.density).roundToInt().coerceAtLeast(1)
            )
        }
        val scale = min(1f, sqrt(budget / (w.toFloat() * h)))
        return IntSize(
            width = (w * scale).roundToInt().coerceAtLeast(1),
            height = (h * scale).roundToInt().coerceAtLeast(1)
        )
    }

    suspend fun save(
        context: Context,
        id: GlanceId,
        config: WidgetConfig,
        isNewWidget: Boolean
    ) {
        if (isNewWidget) {
            showInitialContent(
                context = context,
                id = id,
                config = config
            )
        }
        context.entryPoint<WidgetEntryPoint>().storage.save(
            id = id,
            config = config
        )
        if (config.layout == WidgetLayout.Slideshow) {
            SlideshowWorker.schedule(
                context = context,
                id = id,
                minutes = if (config.photos.size > 1) config.intervalMinutes else 0
            )
        }
        update(
            context = context,
            id = id
        )
    }

    private suspend fun showInitialContent(
        context: Context,
        id: GlanceId,
        config: WidgetConfig
    ) = withContext(Dispatchers.Default) {
        val manager = GlanceAppWidgetManager(context)
        val appWidgetId = manager.getAppWidgetId(id)
        val hasTools = config.layout.hasTools
        val layout = when {
            !config.layout.hasPhoto -> R.layout.widget_photo
            hasTools -> R.layout.widget_loading_content
            else -> R.layout.widget_loading
        }
        val sizes = if (hasTools) manager.getAppWidgetSizes(id).distinct() else emptyList()

        fun initialView(size: DpSize?) = RemoteViews(context.packageName, layout).apply {
            if (size != null) {
                val pixels = size.renderSize(
                    context = context,
                    appWidgetId = appWidgetId,
                    variants = sizes.size
                ) ?: return@apply
                val render = renderWidget(
                    context = context,
                    config = config,
                    width = pixels.width,
                    height = pixels.height,
                    colors = WidgetColors(context),
                    photos = emptyList(),
                    page = 0,
                    isLoading = config.layout.hasPhoto
                )
                // Tools are ready before Glance binds their click targets.
                if (!config.layout.hasPhoto) {
                    setImageViewBitmap(R.id.widget_photo, render.bitmap)
                    return@apply
                }
                setImageViewBitmap(android.R.id.icon, render.bitmap)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.layout.hasPhoto) {
                if (!hasTools) {
                    config.background?.let {
                        setColorStateList(
                            android.R.id.background,
                            "setBackgroundTintList",
                            ColorStateList.valueOf(it)
                        )
                    }
                }
                config.tint?.let {
                    setColorStateList(
                        android.R.id.progress,
                        "setIndeterminateTintList",
                        ColorStateList.valueOf(it)
                    )
                }
            }
        }

        val views = when {
            sizes.size <= 1 -> initialView(sizes.firstOrNull())
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> RemoteViews(
                sizes.associate { size ->
                    SizeF(size.width.value, size.height.value) to initialView(size)
                }
            )

            else -> RemoteViews(initialView(sizes.last()), initialView(sizes.first()))
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
    }

    override suspend fun onDelete(
        context: Context,
        glanceId: GlanceId
    ) {
        val storage = context.entryPoint<WidgetEntryPoint>().storage
        if (storage.getState(glanceId).config?.layout == WidgetLayout.Slideshow) {
            SlideshowWorker.schedule(
                context = context,
                id = glanceId,
                minutes = 0
            )
        }
        storage.delete(glanceId)
    }

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId
    ) {
        val manager = GlanceAppWidgetManager(context)
        val appWidgetId = manager.getAppWidgetId(id)
        val storage = context.entryPoint<WidgetEntryPoint>().storage
        val configure = actionStartActivity(
            Intent(context, WidgetConfigurationActivity::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
        )

        suspend fun renderFrame(
            state: WidgetState,
            size: DpSize,
            colors: WidgetColors,
            sizes: List<DpSize>
        ): WidgetRender? = withContext(Dispatchers.Default) {
            val config = state.config ?: return@withContext null
            val target = sizes.singleOrNull() ?: size
            val [width, height] = target.renderSize(
                context = context,
                appWidgetId = appWidgetId,
                variants = sizes.size
            ) ?: return@withContext null
            val photos = if (config.layout.hasPhoto) {
                val images = storage.loadPhotos(
                    config = config,
                    page = state.page,
                    size = (maxOf(width, height) * config.zoom).roundToInt()
                )
                if ((config.layout == WidgetLayout.Photo || config.layout == WidgetLayout.PhotoGrid) &&
                    images.none { it != null }
                ) {
                    return@withContext null
                }
                images
            } else emptyList()
            renderWidget(
                context = context,
                config = if (config.layout == WidgetLayout.PhotoTools && photos.firstOrNull() == null) {
                    config.copy(photoUri = null)
                } else config,
                width = width,
                height = height,
                colors = colors,
                photos = photos,
                page = state.page
            )
        }

        // A host may bind before configuration. Keep its loading view until the first save.
        val initialState = storage.awaitConfiguredState(id)
        val fallbackLayout = when (initialState.config?.layout) {
            WidgetLayout.Photo -> R.layout.photo_widget_preview
            WidgetLayout.PhotoGrid -> R.layout.photo_grid_widget_preview
            WidgetLayout.Slideshow -> R.layout.widget_loading
            else -> AppWidgetManager.getInstance(context)
                .getAppWidgetInfo(appWidgetId)?.initialLayout ?: R.layout.launcher_widget_loading
        }
        val initialColors = WidgetColors(context)
        val sizes = manager.getAppWidgetSizes(id).distinct()
        val frames = sizes.associateWith { size ->
            renderFrame(
                state = initialState,
                size = size,
                colors = initialColors,
                sizes = sizes
            )
        }

        provideContent {
            val colors = WidgetColors(context)
            val size = LocalSize.current
            var frame by remember {
                mutableStateOf(frames[size] ?: frames.values.firstOrNull())
            }
            val render = frame

            LaunchedEffect(LocalState.current, size, colors) {
                val state = storage.getState(id)
                frame = if (state == initialState && colors == initialColors && size in frames) {
                    frames[size]
                } else {
                    renderFrame(
                        state = state,
                        size = size,
                        colors = colors,
                        sizes = manager.getAppWidgetSizes(id).distinct()
                    )
                }
            }
            if (render == null) {
                AndroidRemoteViews(
                    remoteViews = RemoteViews(context.packageName, fallbackLayout),
                    modifier = GlanceModifier.fillMaxSize().clickable(configure)
                )
            } else {
                WidgetContent(
                    context = context,
                    size = size,
                    render = render,
                    configure = configure
                )
            }
        }
    }
}