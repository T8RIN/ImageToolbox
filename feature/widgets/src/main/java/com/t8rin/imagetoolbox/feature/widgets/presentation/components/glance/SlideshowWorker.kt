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
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.workDataOf
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers.SlideshowWidgetReceiver
import java.util.concurrent.TimeUnit

internal class SlideshowWorker(
    context: Context,
    parameters: WorkerParameters
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val widgetId = inputData.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val provider = AppWidgetManager.getInstance(applicationContext).getAppWidgetInfo(widgetId)
        if (provider?.provider?.className != SlideshowWidgetReceiver::class.java.name) {
            return Result.success()
        }
        val id = GlanceAppWidgetManager(applicationContext).getGlanceIdBy(widgetId)
        applicationContext.changePage(
            id = id,
            step = 1
        )
        return Result.success()
    }

    companion object {
        suspend fun schedule(
            context: Context,
            id: GlanceId,
            minutes: Int
        ) {
            val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
            val name = "widget-slideshow-$widgetId"
            val workManager = WorkManager.getInstance(context)
            if (minutes == 0) {
                workManager.cancelUniqueWork(name).await()
                return
            }

            val interval = minutes.toLong()
            workManager.enqueueUniquePeriodicWork(
                uniqueWorkName = name,
                existingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                request = PeriodicWorkRequestBuilder<SlideshowWorker>(
                    repeatInterval = interval,
                    repeatIntervalTimeUnit = TimeUnit.MINUTES
                ).setInitialDelay(
                    duration = interval,
                    timeUnit = TimeUnit.MINUTES
                ).setInputData(
                    workDataOf(AppWidgetManager.EXTRA_APPWIDGET_ID to widgetId)
                ).build()
            ).await()
        }
    }
}