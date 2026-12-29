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

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.graphics.Bitmap
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.t8rin.imagetoolbox.core.data.utils.outputStream
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggle
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.canExportTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import kotlin.io.encoding.Base64

internal class AndroidVideoFilterProvider @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val jsonParser: JsonParser,
    dispatchersHolder: DispatchersHolder
) : VideoFilterProvider<Bitmap>, DispatchersHolder by dispatchersHolder {

    private val key = stringPreferencesKey("video_filter_library")

    override val library = dataStore.data
        .map { it[key] }
        .distinctUntilChanged()
        .map(::decode)
        .flowOn(defaultDispatcher)

    private fun decode(value: String?): VideoFilterLibrary =
        value?.let(jsonParser::decodeVideoFilterLibrary) ?: VideoFilterLibrary()

    override fun thumbnail(filter: VideoFilter) = VideoFilterThumbnail(filter)

    override suspend fun addRecent(types: List<VideoFilter.Type>) = update(
        transform = {
            copy(recent = (types.asReversed() + recent).distinct().take(20))
        }
    )

    override suspend fun toggleFavorite(type: VideoFilter.Type) = update(
        transform = {
            copy(favorites = favorites.toggle(type))
        }
    )

    override suspend fun reorderFavorites(order: List<VideoFilter.Type>) = update(
        transform = {
            copy(favorites = order.intersect(favorites).toList() + (favorites - order.toSet()))
        }
    )

    override suspend fun saveTemplate(
        name: String,
        layers: List<VideoFilter>,
        originalName: String?
    ) = update(
        transform = {
            require(name == originalName || name !in templates) {
                getString(R.string.video_filter_duplicate_template)
            }
            val renamed = if (originalName == null || name == originalName) templates
            else templates.mapKeys { if (it.key == originalName) name else it.key }
            copy(templates = renamed + (name to layers.map { it.forTemplate() }))
        }
    )

    override suspend fun deleteTemplates(names: List<String>) = update(
        transform = {
            copy(templates = templates - names.toSet())
        }
    )

    override suspend fun duplicateTemplate(name: String) = update(
        transform = {
            val layers = templates[name] ?: return@update this
            copy(templates = templates + (templates.availableName(name) to layers))
        }
    )

    private fun Map<String, *>.availableName(name: String): String {
        var result = name
        while (result in this) result = getString(R.string.template_copy_name, result)
        return result
    }

    override suspend fun templateString(
        name: String,
        layers: List<VideoFilter>
    ): String? = withContext(defaultDispatcher) {
        if (!layers.canExportTemplate || layers.any { it.lut != null }) return@withContext null
        runSuspendCatching {
            val output = ByteArrayOutputStream()
            jsonParser.writeVideoFilterTemplates(
                templates = mapOf(name to layers),
                output = output,
                openLut = ::openLut
            )
            val content = QR_PREFIX + Base64.encode(output.toByteArray())
            content.takeIf { it.length <= MAX_QR_LENGTH }
        }.getOrNull()
    }

    override suspend fun importTemplate(value: String): Int = withContext(ioDispatcher) {
        if (value.length > MAX_QR_LENGTH || !value.startsWith(QR_PREFIX)) return@withContext 0
        runSuspendCatching {
            val archive = Base64.decode(value.removePrefix(QR_PREFIX))
            importArchive(
                input = archive.inputStream(),
                fromQr = true
            )
        }.getOrDefault(0)
    }

    override suspend fun importTemplates(uris: List<String>): Int = withContext(ioDispatcher) {
        prepareLuts(library.first())
        uris.distinct().sumOf { uri ->
            runSuspendCatching {
                val input = requireNotNull(appContext.contentResolver.openInputStream(uri.toUri()))
                importArchive(input)
            }.getOrDefault(0)
        }
    }

    internal suspend fun importArchive(
        input: InputStream,
        fromQr: Boolean = false
    ): Int {
        val files = mutableListOf<File>()
        try {
            val imported = jsonParser.readVideoFilterTemplates(
                input = input,
                createLut = {
                    require(!fromQr)
                    File.createTempFile("lut_", ".$it", lutDirectory).also(files::add)
                }
            )
            if (fromQr) require(imported.size == 1)
            currentCoroutineContext().ensureActive()
            var publishing = false
            try {
                update {
                    val merged = templates.toMutableMap()
                    for ([name, layers] in imported) {
                        if (merged[name] != layers) merged[merged.availableName(name)] = layers
                    }
                    publishing = true
                    copy(templates = merged)
                }
            } catch (e: CancellationException) {
                // DataStore may have committed before resuming us. prepareLuts removes orphans.
                if (publishing) files.clear()
                throw e
            }
            files.clear()
            return imported.size
        } finally {
            files.forEach { it.delete() }
        }
    }

    override suspend fun exportTemplates(
        templates: Map<String, List<VideoFilter>>,
        destination: Writeable
    ) = withContext(ioDispatcher) {
        jsonParser.writeVideoFilterTemplates(
            templates = templates,
            output = destination.outputStream(),
            openLut = ::openLut
        )
    }

    private fun openLut(path: String): InputStream = requireNotNull(
        appContext.contentResolver.openInputStream(path.toUri())
    ) { getString(R.string.file_is_corrupted_or_unsupported) }

    private suspend fun update(
        transform: VideoFilterLibrary.() -> VideoFilterLibrary
    ): Unit = withContext(ioDispatcher) {
        dataStore.edit { preferences ->
            val current = decode(preferences[key])
            val updated = current.transform()
            if (updated == current) return@edit
            val json = jsonParser.encodeVideoFilterLibrary(updated)
            preferences[key] = requireNotNull(json) { getString(R.string.processing_failed) }
            if (current.templates !== updated.templates) prepareLuts(
                library = current,
                importing = false
            )
        }
    }

    private companion object {
        const val QR_PREFIX = "ImageToolbox:VideoFilter:"
        const val MAX_QR_LENGTH = 1273

        val lutDirectory by lazy { File(appContext.filesDir, "video_filter_luts") }
        var prepared = false

        @Synchronized
        fun prepareLuts(library: VideoFilterLibrary, importing: Boolean = true) {
            if (prepared) return
            val paths = library.templates.values
                .flatMap { layers -> layers.mapNotNull { it.lut?.path } }
                .filterTo(mutableSetOf()) { it.startsWith("file:") }
            if (!importing && paths.isEmpty()) return

            lutDirectory.mkdirs()
            lutDirectory.listFiles()?.forEach { file ->
                if (file.toUri().toString() !in paths) file.delete()
            }
            prepared = true
        }
    }
}