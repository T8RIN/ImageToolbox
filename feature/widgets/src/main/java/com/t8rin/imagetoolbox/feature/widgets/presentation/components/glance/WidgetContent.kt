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

import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.DpSize
import androidx.core.net.toUri
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.Visibility
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.visibility
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppActivityClass
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.SHORTCUT_OPEN_ACTION
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.putScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.widgets.R
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetRender
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetTarget
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.pageSize

@Composable
internal fun WidgetContent(
    context: Context,
    size: DpSize,
    render: WidgetRender,
    configure: Action
) {
    val config = render.config
    val slideshow = config.layout == WidgetLayout.Slideshow && config.photos.size > 1
    val animated = slideshow || render.pageCount > 1
    val modifier = if (animated) {
        GlanceModifier.fillMaxSize()
    } else {
        GlanceModifier
            .fillMaxSize()
            .background(
                imageProvider = ImageProvider(render.bitmap),
                contentScale = ContentScale.FillBounds
            )
    }

    fun openPhoto(index: Int): Action {
        val uri = config.photoAt(index) ?: return configure
        if (!config.openPhoto) return configure
        return actionStartActivity(
            Intent(context, AppActivityClass).apply {
                action = Intent.ACTION_VIEW
                setDataAndType(uri.toUri(), "image/*")
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        )
    }

    if (config.layout == WidgetLayout.Photo || config.layout == WidgetLayout.Slideshow && !slideshow) {
        Box(modifier.clickable(openPhoto(0))) {}
        return
    }

    val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL

    Box(modifier) {
        if (animated) {
            val views = RemoteViews(context.packageName, R.layout.widget_pages).apply {
                val slot = render.page.mod(2)
                val image = if (slot == 0) R.id.widget_page_first else R.id.widget_page_second
                setImageViewBitmap(image, render.bitmap)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Keep the outgoing image above the new one in both directions.
                    setFloat(
                        R.id.widget_page_second,
                        "setTranslationZ",
                        if (slot == 0) 1f else -1f
                    )
                }
                setDisplayedChild(R.id.widget_pages, slot)
            }
            AndroidRemoteViews(
                remoteViews = views,
                modifier = GlanceModifier.fillMaxSize()
            )
        }
        if (slideshow) {
            Row(GlanceModifier.fillMaxSize()) {
                val zone = GlanceModifier.fillMaxHeight().defaultWeight()
                val previous = actionRunCallback<ChangePageAction>(actionParametersOf(Step to -1))
                val next = actionRunCallback<ChangePageAction>(actionParametersOf(Step to 1))
                Box(zone.clickable(previous)) {}
                Box(zone.clickable(openPhoto(render.page))) {}
                Box(zone.clickable(next)) {}
            }
        }

        val targets = if (render.pageCount > 1) {
            val missing = config.pageSize - render.targets.count { it.toolIndex != null }
            render.targets + List(missing) { WidgetTarget(Rect.Zero) }
        } else render.targets

        targets.chunked(9).forEach { group ->
            Box(GlanceModifier.fillMaxSize()) {
                group.forEach { target ->
                    val rect = target.bounds
                    val index = target.toolIndex
                    val action = when {
                        target.photoIndex != null -> openPhoto(target.photoIndex)
                        index != null -> {
                            val screen = Screen.entries.find { it.id == config.tools[index].id }
                            if (screen == null) configure
                            else actionStartActivity(
                                Intent(context, AppActivityClass).apply {
                                    action = SHORTCUT_OPEN_ACTION
                                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    putScreenExtra(screen)
                                }
                            )
                        }

                        render.pageCount > 1 -> actionRunCallback<ChangePageAction>()
                        else -> configure
                    }
                    Box(
                        GlanceModifier.fillMaxSize()
                            .visibility(if (rect.isEmpty) Visibility.Gone else Visibility.Visible)
                            .padding(
                                start = size.width * (if (rtl) 1f - rect.right else rect.left),
                                top = size.height * rect.top
                            )
                    ) {
                        Box(
                            GlanceModifier.size(
                                width = size.width * rect.width,
                                height = size.height * rect.height
                            ).clickable(action)
                        ) {}
                    }
                }
            }
        }
    }
}