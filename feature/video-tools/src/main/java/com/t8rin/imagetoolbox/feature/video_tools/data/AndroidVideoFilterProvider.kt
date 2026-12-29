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
import com.t8rin.imagetoolbox.core.domain.TEMPLATE_EXT
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.model.ifVisible
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.transformation.EmptyTransformation
import com.t8rin.imagetoolbox.core.domain.transformation.Transformation
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.replaceAt
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggleByClass
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog.serializeTemplateFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.InputStream
import javax.inject.Inject

internal class AndroidVideoFilterProvider @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    dispatchersHolder: DispatchersHolder
) : VideoFilterProvider<Bitmap>, DispatchersHolder by dispatchersHolder {

    override fun getFavoriteFilters(): Flow<List<VideoFilter<*>>> = getFilters(FAVORITE_FILTERS)

    override fun getRecentFilters(): Flow<List<VideoFilter<*>>> = getFilters(RECENT_FILTERS)

    override fun getTemplateFilters(): Flow<List<TemplateFilter>> =
        dataStore.data
            .map { it[TEMPLATE_FILTERS] }
            .distinctUntilChanged()
            .map { value ->
                value?.let { GeneratedVideoFilterCatalog.decodeTemplates(it, skipInvalid = true) }
                    .orEmpty()
            }
            .flowOn(defaultDispatcher)

    private fun getFilters(key: Preferences.Key<String>) = dataStore.data
        .map { it[key] }
        .distinctUntilChanged()
        .map { value ->
            value?.let { GeneratedVideoFilterCatalog.decodeFilters(it, false) }.orEmpty()
        }
        .flowOn(defaultDispatcher)

    override fun thumbnail(filter: VideoFilter<*>): Transformation<Bitmap> = filter.ifVisible {
        VideoFilterThumbnail(this)
    } ?: EmptyTransformation()

    override suspend fun addRecent(filters: List<VideoFilter<*>>) = updateFilters(RECENT_FILTERS) {
        (filters.asReversed() + it).distinctBy(GeneratedVideoFilterCatalog::key).take(20)
    }

    override suspend fun toggleFavorite(filter: VideoFilter<*>) = updateFilters(FAVORITE_FILTERS) {
        it.toggleByClass(filter.toUiFilter())
    }

    override suspend fun reorderFavorites(order: List<VideoFilter<*>>) =
        updateFilters(FAVORITE_FILTERS) { favorites ->
            val current = favorites.associateByTo(mutableMapOf(), GeneratedVideoFilterCatalog::key)
            order.mapNotNull { current.remove(GeneratedVideoFilterCatalog.key(it)) } + current.values
        }

    override suspend fun saveTemplate(
        template: TemplateFilter,
        originalName: String?
    ) = updateTemplates { templates ->
        val existing = templates.find { it.name == template.name }
        if (existing != null && originalName == null &&
            serializeTemplateFilter(existing) == serializeTemplateFilter(template)
        ) return@updateTemplates templates

        require(existing == null || template.name == originalName) {
            getString(R.string.video_filter_duplicate_template)
        }
        val index = templates.indexOfFirst { it.name == originalName }
        if (index < 0) templates + template
        else templates.replaceAt(index) { template }
    }

    override suspend fun deleteTemplates(names: List<String>) = updateTemplates { templates ->
        val selected = names.toSet()
        templates.filterNot { it.name in selected }
    }

    override suspend fun duplicateTemplate(name: String) = updateTemplates { templates ->
        val template = templates.find { it.name == name } ?: return@updateTemplates templates
        val names = templates.mapTo(mutableSetOf()) { it.name }
        templates + template.copy(name = names.availableName(name))
    }

    private fun Set<String>.availableName(name: String): String {
        var result = name
        while (result in this) result = getString(R.string.template_copy_name, result)
        return result
    }

    override suspend fun templateString(
        template: TemplateFilter
    ): String? = withContext(defaultDispatcher) {
        if (!template.canExportTemplate) return@withContext null
        runSuspendCatching {
            GeneratedVideoFilterCatalog.encodeTemplateFilter(template)
                .takeIf { it.length <= MAX_QR_LENGTH }
        }.getOrNull()
    }

    override suspend fun importTemplate(value: String): Int = withContext(ioDispatcher) {
        if (value.length > MAX_QR_LENGTH) return@withContext 0
        runSuspendCatching {
            addTemplates(listOf(GeneratedVideoFilterCatalog.decodeTemplateFilter(value)))
        }.getOrDefault(0)
    }

    override suspend fun importTemplates(uris: List<String>): Int = withContext(ioDispatcher) {
        uris.distinct().sumOf { source ->
            runSuspendCatching {
                val uri = source.toUri()
                val single = uri.filename()?.endsWith(".$TEMPLATE_EXT") == true
                val input = requireNotNull(appContext.contentResolver.openInputStream(uri))
                if (single) {
                    val content = input.use { it.readTemplateContent().decodeToString() }
                    addTemplates(listOf(GeneratedVideoFilterCatalog.decodeTemplateFilter(content)))
                } else importArchive(input)
            }.getOrDefault(0)
        }
    }

    internal suspend fun importArchive(input: InputStream): Int =
        addTemplates(readVideoFilterTemplates(input))

    private suspend fun addTemplates(imported: List<TemplateFilter>): Int {
        require(imported.all { it.name.isNotBlank() && it.canExportTemplate })
        currentCoroutineContext().ensureActive()
        updateTemplates { templates ->
            val merged = templates.associateByTo(mutableMapOf()) { it.name }
            for (template in imported) {
                val content = merged[template.name]?.let(::serializeTemplateFilter)
                if (content != null && content == serializeTemplateFilter(template)) continue
                val name = merged.keys.availableName(template.name)
                merged[name] = template.copy(name = name)
            }
            merged.values.toList()
        }
        return imported.size
    }

    override suspend fun exportTemplates(
        templates: List<TemplateFilter>,
        destination: Writeable
    ) = withContext(ioDispatcher) {
        writeVideoFilterTemplates(
            templates = templates,
            output = destination.outputStream()
        )
    }

    private suspend fun updateFilters(
        key: Preferences.Key<String>,
        transform: (List<VideoFilter<*>>) -> List<VideoFilter<*>>
    ) {
        dataStore.edit { preferences ->
            val filters =
                preferences[key]?.let { GeneratedVideoFilterCatalog.decodeFilters(it, false) }
                    .orEmpty()
            preferences[key] = GeneratedVideoFilterCatalog.encodeFilters(transform(filters))
        }
    }

    private suspend fun updateTemplates(
        transform: (List<TemplateFilter>) -> List<TemplateFilter>
    ): Unit = withContext(ioDispatcher) {
        dataStore.edit { preferences ->
            val current = preferences[TEMPLATE_FILTERS]
                ?.let { GeneratedVideoFilterCatalog.decodeTemplates(it, skipInvalid = true) }
                .orEmpty()
            preferences[TEMPLATE_FILTERS] =
                GeneratedVideoFilterCatalog.encodeTemplates(transform(current))
        }
    }

    private companion object {
        const val MAX_QR_LENGTH = 1273
    }
}

private val FAVORITE_FILTERS = stringPreferencesKey("FAVORITE_VIDEO_FILTERS")
private val RECENT_FILTERS = stringPreferencesKey("RECENT_VIDEO_FILTERS")
private val TEMPLATE_FILTERS = stringPreferencesKey("VIDEO_FILTER_TEMPLATES")