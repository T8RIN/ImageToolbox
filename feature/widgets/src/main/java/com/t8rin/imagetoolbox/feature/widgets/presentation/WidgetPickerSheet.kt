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
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.DashboardCustomize
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetPhoto
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers.WidgetType
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetColors
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.renderWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.t8rin.imagetoolbox.feature.widgets.R as WidgetR

fun Context.canPinWidgets(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported

@Composable
fun WidgetPickerSheet(
    visible: Boolean,
    onDismiss: (Boolean) -> Unit
) {
    val context = LocalContext.current
    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = {
            TitleItem(
                text = stringResource(R.string.widget),
                icon = Icons.Outlined.DashboardCustomize
            )
        },
        confirmButton = {
            EnhancedButton(
                onClick = { onDismiss(false) },
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fadingEdges(
                    scrollableState = scrollState,
                    isVertical = true
                )
                .enhancedVerticalScroll(scrollState)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WidgetType.entries.forEachIndexed { index, type ->
                PreferenceItemOverload(
                    title = stringResource(type.title),
                    startIcon = { WidgetThumbnail(type) },
                    drawStartIconContainer = false,
                    endIcon = {
                        Text(
                            text = "${type.columns} × ${type.rows}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = ShapeDefaults.byIndex(
                        index = index,
                        size = WidgetType.entries.size
                    ),
                    onClick = {
                        onDismiss(false)
                        context.startActivity(
                            Intent(context, WidgetConfigurationActivity::class.java).putExtra(
                                AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,
                                ComponentName(context, type.receiver)
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetThumbnail(type: WidgetType) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val colors = WidgetColors(context)
    val side = 52.dp
    val pixels = with(LocalDensity.current) { side.roundToPx() }
    val image by produceState<ImageBitmap?>(null, type, colors, pixels, resources) {
        value = withContext(Dispatchers.Default) {
            val field = R.drawable.filter_preview_source
            val sunset = R.drawable.filter_preview_source_2
            val mountains = R.drawable.filter_preview_source_3
            val sources = when (type) {
                WidgetType.Photo -> listOf(field)
                WidgetType.Slideshow -> listOf(sunset)
                WidgetType.PhotoGrid -> listOf(mountains, field, sunset)
                WidgetType.PhotoTools -> listOf(mountains)
                else -> emptyList()
            }
            val config = type.initialConfig()
            val options = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = 2
            }
            renderWidget(
                context = context,
                config = if (type == WidgetType.PhotoGrid) {
                    config.copy(
                        photos = sources.map {
                            WidgetPhoto(uri = "android.resource://${context.packageName}/$it")
                        }
                    )
                } else config,
                width = pixels,
                height = pixels * type.rows / type.columns,
                colors = colors,
                photos = sources.map { BitmapFactory.decodeResource(resources, it, options) },
                page = 0
            ).bitmap.asImageBitmap()
        }
    }
    Box(
        modifier = Modifier.size(side),
        contentAlignment = Alignment.Center
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.size(side)
            )
            if (type == WidgetType.Slideshow) {
                Image(
                    painter = painterResource(WidgetR.drawable.slideshow_widget_buttons),
                    contentDescription = null,
                    modifier = Modifier.size(side)
                )
            }
        }
    }
}