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

package com.t8rin.imagetoolbox.feature.widgets.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.net.toUri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.takePersistablePermission
import com.t8rin.imagetoolbox.feature.widgets.domain.WidgetStorage
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal class AndroidWidgetStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val imageGetter: ImageGetter<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : WidgetStorage, DispatchersHolder by dispatchersHolder {

    private val savedWidgets = MutableSharedFlow<GlanceId>()

    override suspend fun awaitConfiguredState(id: GlanceId): WidgetState = savedWidgets
        .onSubscription { emit(id) }
        .filter { it == id }
        .map { getState(it) }
        .first { it.config != null }

    override suspend fun getState(id: GlanceId): WidgetState = getAppWidgetState(
        context = context,
        definition = PreferencesGlanceStateDefinition,
        glanceId = id
    ).toWidgetState()

    override suspend fun loadPhotos(
        config: WidgetConfig,
        page: Int,
        size: Int
    ): List<Bitmap?> {
        val grid = config.layout == WidgetLayout.PhotoGrid
        val count = if (grid) config.photos.size else 1
        return List(count) { index ->
            val uri = config.photoAt(if (grid) index else page) ?: return@List null
            val featured = grid && index == 0
            val ratio = if (featured) 1f else 1f / sqrt(count.toFloat())
            imageGetter.getImage(
                data = uri.toUri(),
                size = (size.coerceAtMost(2048) * ratio).roundToInt()
            )
        }
    }

    override suspend fun save(
        id: GlanceId,
        config: WidgetConfig
    ) = withContext(ioDispatcher) {
        val directory = photoDirectory(id)
        val files = directory.listFiles().orEmpty().associateBy { it.toUri() }.toMutableMap()
        val copies = mutableListOf<File>()

        suspend fun persist(value: String): String {
            val uri = value.toUri()
            if (files.remove(uri) != null) return value
            if (
                uri.authority != context.getString(R.string.file_provider)
                && hasPersistentAccess(uri)
            ) {
                return value
            }

            directory.mkdirs()
            val extension = imageGetter.getExtension(value) ?: "img"
            val file = File.createTempFile("photo", ".$extension", directory)
            copies.add(file)

            checkNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        this@withContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                }
            }
            check(file.length() > 0)
            return file.toUri().toString()
        }

        try {
            val stored = config.copy(
                photoUri = config.photoUri?.let { persist(it) },
                photos = config.photos.map { it.copy(uri = persist(it.uri)) }
            )
            updateAppWidgetState(
                context = context,
                glanceId = id
            ) {
                it[Config] = Json.encodeToString(stored)
                it.remove(Page)
            }
            copies.clear()
            files.values.forEach { it.delete() }
            savedWidgets.emit(id)
        } finally {
            copies.forEach { it.delete() }
        }
    }

    private fun hasPersistentAccess(uri: Uri): Boolean {
        uri.takePersistablePermission(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission
        }
    }

    override suspend fun changePage(
        id: GlanceId,
        step: Int
    ) {
        updateAppWidgetState(
            context = context,
            glanceId = id
        ) { state ->
            val widget = state.toWidgetState()
            val config = widget.config ?: return@updateAppWidgetState
            if (config.layout == WidgetLayout.Slideshow && config.photos.isEmpty()) {
                return@updateAppWidgetState
            }
            state[Page] = widget.page + step
        }
    }

    override suspend fun delete(id: GlanceId) {
        withContext(ioDispatcher) {
            photoDirectory(id).deleteRecursively()
        }
    }

    private fun photoDirectory(id: GlanceId): File {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        return File(context.noBackupFilesDir, "widgets/$widgetId")
    }
}

private val Config = stringPreferencesKey("config")
private val Page = intPreferencesKey("page")

private fun Preferences.toWidgetState() = WidgetState(
    config = get(Config)?.let { Json.decodeFromString<WidgetConfig>(it) },
    page = get(Page) ?: 0
)