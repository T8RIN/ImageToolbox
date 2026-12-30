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

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.app.PendingIntentCompat
import androidx.core.content.IntentCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.feature.widgets.R
import com.t8rin.imagetoolbox.feature.widgets.di.WidgetEntryPoint
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers.WidgetType
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetColors
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.renderWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

private const val CONFIG = "widget_config"

internal suspend fun Context.requestWidgetPin(
    type: WidgetType,
    config: WidgetConfig,
    photos: List<Bitmap?>,
    requestId: String
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) throw UnsupportedOperationException()

    val preview = withContext(Dispatchers.Default) {
        val cell = (72 * resources.displayMetrics.density).roundToInt()
        val render = renderWidget(
            context = this@requestWidgetPin,
            config = config,
            width = cell * type.columns,
            height = cell * type.rows,
            colors = WidgetColors(this@requestWidgetPin),
            photos = photos,
            page = 0
        )
        RemoteViews(packageName, R.layout.widget_photo).apply {
            setImageViewBitmap(R.id.widget_photo, render.bitmap)
            if (type == WidgetType.Slideshow && config.photos.size > 1) {
                setImageViewResource(R.id.widget_controls, R.drawable.slideshow_widget_buttons)
            }
        }
    }
    val provider = ComponentName(this, type.receiver)
    val intent = Intent(this, WidgetPinnedReceiver::class.java).apply {
        action = requestId
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        putExtra(CONFIG, Json.encodeToString(config))
    }
    // The launcher supplies EXTRA_APPWIDGET_ID only after confirmation.
    val callback = checkNotNull(
        PendingIntentCompat.getBroadcast(
            this,
            0,
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_CANCEL_CURRENT,
            true
        )
    )
    val requested = AppWidgetManager.getInstance(this).requestPinAppWidget(
        provider,
        Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, preview)
        },
        callback
    )
    if (!requested) {
        callback.cancel()
        throw UnsupportedOperationException()
    }
}

internal class WidgetPinnedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val requestId = intent.action ?: return
        val app = context.applicationContext
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val provider = AppWidgetManager.getInstance(app).getAppWidgetInfo(widgetId)?.provider
            ?: return
        val requested = IntentCompat.getParcelableExtra(
            intent,
            AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,
            ComponentName::class.java
        )
        if (provider.packageName != app.packageName || provider != requested) return
        val config = intent.getStringExtra(CONFIG) ?: return
        val entry = app.entryPoint<WidgetEntryPoint>()
        val result = goAsync()
        entry.appScope.launch {
            try {
                runSuspendCatching {
                    val id = GlanceAppWidgetManager(app).getGlanceIdBy(widgetId)
                    if (entry.storage.getState(id).config != null) return@runSuspendCatching
                    ToolboxWidget().save(
                        context = app,
                        id = id,
                        config = Json.decodeFromString(config),
                        isNewWidget = true
                    )
                    pinned.emit(requestId)
                }.onFailure(AppToastHost::showFailureToast)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        val pinned = MutableSharedFlow<String>()
    }
}