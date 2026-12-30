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

package com.t8rin.imagetoolbox.feature.widgets.presentation

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.IntentCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.arkivanov.decompose.retainedComponent
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiState
import com.t8rin.imagetoolbox.core.ui.utils.ComposeActivity
import com.t8rin.imagetoolbox.core.ui.utils.provider.ImageToolboxCompositionLocals
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers.WidgetType
import com.t8rin.imagetoolbox.feature.widgets.presentation.screenLogic.WidgetComponent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class WidgetConfigurationActivity : ComposeActivity() {

    @Inject
    internal lateinit var componentFactory: WidgetComponent.Factory

    private val widgetId by lazy {
        intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
    }

    private val component by lazy {
        val pin = widgetId == AppWidgetManager.INVALID_APPWIDGET_ID
        val provider = if (pin) {
            IntentCompat.getParcelableExtra(
                intent,
                AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,
                ComponentName::class.java
            )
        } else AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider
        if (provider == null || provider.packageName != packageName) return@lazy null
        val type = WidgetType.fromProvider(provider.className) ?: return@lazy null
        val id = if (pin) null else GlanceAppWidgetManager(this).getGlanceIdBy(widgetId)
        retainedComponent(
            factory = { context ->
                componentFactory(
                    componentContext = context,
                    id = id,
                    type = type
                )
            }
        )
    }

    @Composable
    override fun Content() {
        val editor = component
        LaunchedEffect(editor?.isSaved) {
            if (editor == null || editor.isSaved) {
                if (editor != null && !editor.isPinning) {
                    setResult(
                        RESULT_OK,
                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    )
                }
                finish()
            }
        }

        if (editor != null) {
            ImageToolboxCompositionLocals(settingsState = settingsState.toUiState()) {
                WidgetConfigurationContent(
                    component = editor,
                    onBack = ::finish,
                    onSave = editor::save
                )
            }
        }
    }
}