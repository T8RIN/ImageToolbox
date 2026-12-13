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
package com.t8rin.imagetoolbox.feature.media_picker.presentation.screenLogic.helper

import com.t8rin.imagetoolbox.core.settings.domain.model.SemanticSearchSettings
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.feature.media_picker.domain.SemanticSearchRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Album
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.AllowedMedia
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaState
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchCategory
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchCategoryResult
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class MediaPickerCategories(
    private val repository: SemanticSearchRepository,
    private val settings: StateFlow<SettingsState>,
    private val enabled: StateFlow<Boolean>,
    private val source: StateFlow<MediaState>
) {
    private val scope = MutableStateFlow(Scope(Album.ALL_ID, AllowedMedia.Photos(null)))
    private var readyScope: Scope? = null

    private val _categories = MutableStateFlow<List<SemanticSearchCategoryResult>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    val selected = MutableStateFlow<String?>(null)
    val showPeopleGroups = MutableStateFlow(false)

    val selection = combine(selected, categories, isLoading) { id, categories, loading ->
        val result = categories.firstOrNull { it.category.id == id }
        Selection(
            id = id,
            result = result,
            isLoading = id != null && result == null && loading,
            namedPeople = categories.filter {
                val person = it.category as? SemanticSearchCategory.Person
                person != null && !person.hidden && person.name.isNotBlank()
            }
        )
    }.distinctUntilChanged()

    fun isCurrentAlbum(albumId: Long, allowedMedia: AllowedMedia): Boolean =
        scope.value.albumId == albumId && scope.value.allowedMedia == allowedMedia

    fun openAlbum(albumId: Long, allowedMedia: AllowedMedia) {
        val album = Scope(albumId, allowedMedia)
        scope.value = album
        if (albumId != Album.TRASH_ID && enabled.value && repository.state.value.hasCategories) {
            prepare(album, settings.value.categorySettings)
        }
    }

    suspend fun collect() {
        combine(
            source,
            enabled,
            repository.state.map {
                IndexState(it.hasCategories, it.indexRevision, it.faceModelsReady)
            }.distinctUntilChanged(),
            settings.map { it.categorySettings }.distinctUntilChanged(),
            scope,
            transform = ::Request
        ).collectLatest { request ->
            if (!request.isCurrent()) return@collectLatest
            val [media, enabled, index, settings, album] = request
            if (!enabled || album.albumId == Album.TRASH_ID || !index.available) {
                showPeopleGroups.value = false
                update(null, emptyList())
                return@collectLatest
            }

            if (!settings.groupPeople) showPeopleGroups.value = false
            prepare(album, settings)
            if (media.isLoading || media.isRefreshing) return@collectLatest
            if (media.error.isNotEmpty()) {
                _isLoading.value = false
                return@collectLatest
            }

            try {
                _isLoading.value = readyScope != album
                if (readyScope == album) delay(500)
                val results = repository.categories(media.media, settings)
                currentCoroutineContext().ensureActive()
                if (!request.isCurrent()) return@collectLatest
                repository.cacheCategories(
                    albumId = album.albumId,
                    allowedMedia = album.allowedMedia,
                    settings = settings,
                    categories = results
                )
                update(album, results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isLoading.value = false
                AppToastHost.showFailureToast(e)
            }
        }
    }

    private fun prepare(album: Scope, settings: SemanticSearchSettings) {
        if (readyScope == album) return
        val cached = repository.getCachedCategories(
            albumId = album.albumId,
            allowedMedia = album.allowedMedia,
            settings = settings
        )
        if (cached != null) {
            update(album, cached)
        } else {
            _isLoading.value = true
            _categories.value = emptyList()
            readyScope = null
        }
    }

    private fun update(album: Scope?, categories: List<SemanticSearchCategoryResult>) {
        _categories.value = categories
        readyScope = album
        _isLoading.value = false
        if (categories.none { it.category.id == selected.value }) selected.value = null
    }

    private fun Request.isCurrent() = album == scope.value && media === source.value &&
            enabled == this@MediaPickerCategories.enabled.value

    private val SemanticSearchState.hasCategories: Boolean
        get() = modelsReady && indexedImages > 0

    private val SettingsState.categorySettings: SemanticSearchSettings
        get() = semanticSearchSettings.copy(
            textThreshold = SemanticSearchSettings.DefaultTextThreshold,
            imageThreshold = SemanticSearchSettings.DefaultImageThreshold
        )

    data class Selection(
        val id: String?,
        val result: SemanticSearchCategoryResult?,
        val isLoading: Boolean,
        val namedPeople: List<SemanticSearchCategoryResult>
    )

    private data class Scope(val albumId: Long, val allowedMedia: AllowedMedia)

    private data class Request(
        val media: MediaState,
        val enabled: Boolean,
        val index: IndexState,
        val settings: SemanticSearchSettings,
        val album: Scope
    )

    private data class IndexState(
        val available: Boolean,
        val revision: Long,
        val faceModelsReady: Boolean
    )
}