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
package com.t8rin.imagetoolbox.feature.media_picker.presentation.screenLogic

import android.content.IntentSender
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.domain.model.CustomSemanticSearchCategory
import com.t8rin.imagetoolbox.core.settings.domain.model.SemanticSearchSettings
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.media_picker.data.utils.MediaDateLabels
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryIndexScheduler
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryOcrRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.MediaActionsManager
import com.t8rin.imagetoolbox.feature.media_picker.domain.MediaRetriever
import com.t8rin.imagetoolbox.feature.media_picker.domain.SemanticSearchRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Album
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.AlbumState
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.AllowedMedia
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Media
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaAction
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaActionRequest
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaDateGroup
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaDisplaySettings
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaItem
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaOrder
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaState
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchCategory
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchCategoryResult
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.groupMedia
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.isFilenameOnlyQuery
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.mergeMediaSearchResults
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.searchByName
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.searchByPeople
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.updateMedia
import com.t8rin.imagetoolbox.feature.media_picker.presentation.screenLogic.helper.MediaPickerCategories
import com.t8rin.logger.makeLog
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class MediaPickerComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: (() -> Unit)?,
    @Assisted val onPicked: (List<Uri>) -> Unit,
    @Assisted val isGalleryMode: Boolean,
    private val settingsManager: SettingsManager,
    private val mediaRetriever: MediaRetriever,
    private val mediaActionsManager: MediaActionsManager,
    private val semanticSearchRepository: SemanticSearchRepository,
    private val galleryOcrRepository: GalleryOcrRepository,
    private val galleryIndexScheduler: GalleryIndexScheduler,
    private val appScope: AppScope,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext) {

    private val _settingsState = mutableStateOf(settingsManager.settingsState.value)
    val settingsState: SettingsState by _settingsState

    val selectedMedia = mutableStateListOf<Media>()

    private val sourceMediaState = MutableStateFlow(MediaState())
    private val searchKeyword = MutableStateFlow("")
    private val _isSemanticSearchEnabled = MutableStateFlow(false)
    val isSemanticSearchEnabled = _isSemanticSearchEnabled.asStateFlow()

    val galleryOcrState = galleryOcrRepository.state
    val semanticSearchState = semanticSearchRepository.state
    private val _isSearchingContent = MutableStateFlow(false)
    val isSearchingContent = _isSearchingContent.asStateFlow()
    private val semanticSearchRevision = MutableStateFlow(0)
    private var semanticSearchJob: Job? by smartJob()
    private val categoryState = MediaPickerCategories(
        repository = semanticSearchRepository,
        settings = settingsManager.settingsState,
        enabled = isSemanticSearchEnabled,
        source = sourceMediaState
    )
    val semanticSearchCategories = categoryState.categories
    val isSemanticSearchCategoriesLoading = categoryState.isLoading
    val selectedSemanticCategory = categoryState.selected.asStateFlow()
    val showPeopleGroups = categoryState.showPeopleGroups.asStateFlow()

    val semanticSearchPreviewMedia = mediaRetriever.getMediaByType(AllowedMedia.Photos(null))
        .map { result ->
            MediaState(
                media = result.getOrNull().orEmpty(),
                error = result.exceptionOrNull()?.message.orEmpty(),
                isLoading = false
            )
        }
        .flowOn(ioDispatcher)
        .stateIn(
            scope = componentScope,
            started = SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0),
            initialValue = MediaState()
        )

    fun showPeopleGroups(show: Boolean) {
        categoryState.showPeopleGroups.value = show
        if (show) {
            searchKeyword.value = ""
            clearSearchImage()
            selectSemanticCategory(null)
        }
    }

    private var faceDownloadJob: Job? by smartJob()

    fun setFaceGrouping(enabled: Boolean) {
        faceDownloadJob = componentScope.launch {
            try {
                if (enabled) semanticSearchRepository.downloadFaceModels()
                if (saveSemanticSearchSettings { it.copy(groupPeople = enabled) } && !enabled) {
                    categoryState.showPeopleGroups.value = false
                    if (categoryState.selected.value?.startsWith("person:") == true) {
                        selectSemanticCategory(null)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppToastHost.showFailureToast(e)
            }
        }
    }

    private val _editingPersonId = mutableStateOf<String?>(null)
    val editingPersonId: String? by _editingPersonId
    private val _isSavingPersonSettings = mutableStateOf(false)
    val isSavingPersonSettings: Boolean by _isSavingPersonSettings

    fun showPersonSettings(id: String?) {
        if (!isSavingPersonSettings) _editingPersonId.value = id
    }

    fun savePersonSettings(action: suspend () -> Boolean) {
        if (isSavingPersonSettings) return
        _isSavingPersonSettings.value = true
        componentScope.launch {
            try {
                if (action()) _editingPersonId.value = null
            } finally {
                _isSavingPersonSettings.value = false
            }
        }
    }

    private val _resolvingPeoplePair = mutableStateOf<Pair<Long, Long>?>(null)
    val resolvingPeoplePair: Pair<Long, Long>? by _resolvingPeoplePair
    private val _resolvedPeoplePairs = mutableStateOf<Set<Pair<Long, Long>>>(emptySet())
    val resolvedPeoplePairs: Set<Pair<Long, Long>> by _resolvedPeoplePairs

    fun resolvePeoplePair(first: Long, second: Long, samePerson: Boolean) {
        if (resolvingPeoplePair != null || first == second) return
        _resolvingPeoplePair.value = first to second
        componentScope.launch {
            try {
                val saved = editPerson {
                    if (samePerson) semanticSearchRepository.mergePeople(setOf(second), first)
                    else semanticSearchRepository.rejectPeoplePair(first, second)
                }
                if (saved) {
                    val others = if (samePerson) {
                        semanticSearchCategories.value.mapNotNull {
                            (it.category as? SemanticSearchCategory.Person)?.personId
                        }
                    } else listOf(first)
                    _resolvedPeoplePairs.value += others.filter { it != second }.map {
                        minOf(it, second) to maxOf(it, second)
                    }
                }
            } finally {
                _resolvingPeoplePair.value = null
            }
        }
    }

    suspend fun savePerson(
        id: Long,
        name: String,
        threshold: Float,
        cover: String? = null,
        excludedUris: Set<String> = emptySet(),
        restoreExcluded: Boolean = false,
        excludedFaces: Set<String> = emptySet(),
        coverFaceId: String? = null
    ): Boolean = editPerson {
        semanticSearchRepository.updatePerson(
            id,
            name,
            threshold,
            cover,
            excludedUris,
            restoreExcluded,
            excludedFaces,
            coverFaceId
        )
    }

    suspend fun mergePeople(from: Set<Long>, into: Long): Boolean =
        editPerson { semanticSearchRepository.mergePeople(from, into) }

    suspend fun setPersonHidden(id: Long, hidden: Boolean): Boolean =
        editPerson { semanticSearchRepository.setPersonHidden(id, hidden) }

    private suspend fun editPerson(action: suspend () -> Unit): Boolean = try {
        action()
        semanticSearchRevision.value++
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppToastHost.showFailureToast(e)
        false
    }

    private val _semanticSearchImage = MutableStateFlow<String?>(null)
    val semanticSearchImage = _semanticSearchImage.asStateFlow()

    fun searchSimilarImages(uri: String) {
        if (!_isSemanticSearchEnabled.value || !semanticSearchState.value.modelsReady) return
        searchKeyword.value = ""
        _semanticSearchImage.value = uri
    }

    fun clearSearchImage() {
        _semanticSearchImage.value = null
    }

    fun selectSemanticCategory(category: String?) {
        if (categoryState.selected.value == category) return
        _filteredMediaState.update { it.copy(mediaState = it.mediaState.copy(isLoading = true)) }
        categoryState.selected.value = category
        if (category?.startsWith("person:") == true) categoryState.showPeopleGroups.value = false
    }

    fun updateSemanticSearchSettings(
        transform: (SemanticSearchSettings) -> SemanticSearchSettings
    ) {
        componentScope.launch { saveSemanticSearchSettings(transform) }
    }

    suspend fun saveSemanticSearchSettings(
        transform: (SemanticSearchSettings) -> SemanticSearchSettings
    ): Boolean = try {
        semanticSearchSettingsMutex.withLock {
            val settings = settingsManager.getSettingsState().semanticSearchSettings
            try {
                val prepared = semanticSearchRepository.prepareCategoryReferences(
                    settings = transform(settings).normalized()
                )
                if (prepared != settings) {
                    settingsManager.setSemanticSearchSettings(prepared)
                }
            } finally {
                cleanupCategoryReferences()
            }
        }
        true
    } catch (e: CancellationException) {
        appScope.launch(ioDispatcher) {
            semanticSearchSettingsMutex.withLock { cleanupCategoryReferences() }
        }
        throw e
    } catch (e: Exception) {
        AppToastHost.showFailureToast(e)
        false
    }

    private suspend fun cleanupCategoryReferences() {
        runSuspendCatching {
            semanticSearchRepository.cleanupCategoryReferences(
                settingsManager.getSettingsState().semanticSearchSettings
            )
        }.onFailure { it.makeLog("SemanticSearchReferences") }
    }

    suspend fun previewSemanticSearchCategory(
        categoryId: String,
        category: CustomSemanticSearchCategory?,
        threshold: Float
    ): SemanticSearchCategoryResult? {
        val source = semanticSearchPreviewMedia.value
        if (!_isSemanticSearchEnabled.value || !semanticSearchState.value.modelsReady ||
            source.isLoading
        ) return null
        if (source.error.isNotEmpty()) {
            AppToastHost.showFailureToast(source.error)
            return null
        }
        val settings = settingsState.semanticSearchSettings
        val previewSettings = if (category == null) {
            settings.copy(categoryThresholds = settings.categoryThresholds + (categoryId to threshold))
        } else {
            settings.copy(
                customCategories = settings.customCategories.filterNot { it.id == categoryId } +
                        category.copy(name = category.name.ifBlank { categoryId })
            )
        }
        return try {
            semanticSearchRepository.previewCategory(source.media, previewSettings, categoryId)
                .takeIf { source == semanticSearchPreviewMedia.value && _isSemanticSearchEnabled.value }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppToastHost.showFailureToast(e)
            null
        }
    }

    fun setGalleryOcrEnabled(enabled: Boolean) {
        componentScope.launch {
            runSuspendCatching { settingsManager.setGalleryOcrEnabled(enabled) }
                .onFailure(AppToastHost::showFailureToast)
        }
    }

    internal suspend fun getRecognizedText(media: Media): String? =
        runSuspendCatching { galleryOcrRepository.getRecognizedText(media) }.getOrNull()

    fun setSemanticSearchAutoIndexing(enabled: Boolean) = runSemanticSearchOperation {
        if (!enabled) faceDownloadJob?.cancel()
        settingsManager.setSemanticSearchEnabled(enabled)
        if (!enabled) {
            clearSearchImage()
            _isSemanticSearchEnabled.value = false
            galleryIndexScheduler.stopSemanticSearch()
        }
    }

    fun clearSemanticSearch() = runSemanticSearchOperation {
        faceDownloadJob?.cancel()
        saveSemanticSearchSettings { it.copy(groupPeople = false) }
        clearSearchImage()
        settingsManager.setSemanticSearchEnabled(false)
        _isSemanticSearchEnabled.value = false
        galleryIndexScheduler.stopSemanticSearch()
        semanticSearchRepository.clear()
        _resolvedPeoplePairs.value = emptySet()
    }

    private fun runSemanticSearchOperation(action: suspend () -> Unit) {
        semanticSearchJob = componentScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppToastHost.showFailureToast(e)
            } finally {
                semanticSearchRevision.value++
            }
        }
    }

    private val _displaySettings = MutableStateFlow(MediaDisplaySettings())
    val displaySettings = _displaySettings.asStateFlow()

    fun updateDisplaySettings(settings: MediaDisplaySettings) {
        _displaySettings.value = settings
        if (settingsState.rememberGalleryDisplaySettings) {
            componentScope.launch {
                settingsManager.setGalleryDisplaySettings(settings.asString())
            }
        }
    }

    private val _mediaState = MutableStateFlow(MediaState())
    val mediaState = _mediaState.asStateFlow()

    private val _filteredMediaState = MutableStateFlow(FilteredMediaState())
    internal val filteredMediaState = _filteredMediaState.asStateFlow()

    private val _albumsState = MutableStateFlow(AlbumState())
    val albumsState = _albumsState.asStateFlow()

    fun init(allowedMedia: AllowedMedia) {
        this.allowedMedia = allowedMedia
        if (allowedMedia is AllowedMedia.Videos) {
            _isSemanticSearchEnabled.value = false
            categoryState.showPeopleGroups.value = false
        }
        getMedia(selectedAlbumId, allowedMedia)
        getAlbums(allowedMedia)
    }

    fun getAlbum(albumId: Long) {
        if ((albumId == Album.TRASH_ID) != (selectedAlbumId == Album.TRASH_ID)) {
            selectedMedia.clear()
        }
        categoryState.showPeopleGroups.value = false
        categoryState.selected.value = null
        this.selectedAlbumId = albumId
        getMedia(albumId, allowedMedia)
    }

    private var allowedMedia: AllowedMedia = AllowedMedia.Photos(null)

    var selectedAlbumId by mutableLongStateOf(Album.ALL_ID)
        private set

    val areMediaActionsAvailable: Boolean
        get() = mediaActionsManager.isAvailable

    var isMediaActionRunning by mutableStateOf(false)
        private set

    var pendingMediaPermission by mutableStateOf<IntentSender?>(null)
        private set

    var mediaActionConfirmation by mutableStateOf<MediaActionRequest?>(null)
        private set

    private var mediaPermissionResult: CompletableDeferred<Boolean>? = null

    fun requestMediaAction(action: MediaAction, media: Media) {
        requestMediaActions(action, listOf(media))
    }

    fun toggleSelectedFavorites() {
        val items = selectedMedia.filterNot { it.isTrashed }
        val favorite = items.any { !it.isFavorite }
        requestMediaActions(
            if (favorite) MediaAction.Favorite else MediaAction.Unfavorite,
            items.filter { it.isFavorite != favorite }
        )
    }

    fun requestMediaActions(action: MediaAction, media: List<Media>) {
        if (!areMediaActionsAvailable || isMediaActionRunning) return
        val items = media.distinctBy(Media::uri)
        if (items.isEmpty()) return
        val request = MediaActionRequest(action, items)
        if (action == MediaAction.Trash || action == MediaAction.Restore || action == MediaAction.Delete) {
            mediaActionConfirmation = request
        } else performMediaAction(request)
    }

    fun dismissMediaAction() {
        mediaActionConfirmation = null
    }

    fun confirmMediaAction() {
        val request = mediaActionConfirmation ?: return
        mediaActionConfirmation = null
        performMediaAction(request)
    }

    private fun performMediaAction(request: MediaActionRequest) {
        if (!areMediaActionsAvailable || isMediaActionRunning) return
        isMediaActionRunning = true
        componentScope.launch {
            try {
                var hasFailures = false
                for (items in request.media.chunked(MediaActionsManager.BATCH_SIZE)) {
                    val result = mediaActionsManager.perform(items, request.action)
                    applyMediaAction(
                        request.action,
                        items.filter { it.uri in result.successfulUris })
                    hasFailures = hasFailures || result.failedUris.isNotEmpty()
                    val sender = result.permissionRequest
                    if (sender != null) {
                        val response = CompletableDeferred<Boolean>()
                        mediaPermissionResult = response
                        pendingMediaPermission = sender
                        if (!response.await()) break
                        applyMediaAction(
                            request.action,
                            items.filter { it.uri in result.permissionUris })
                    }
                }
                if (hasFailures) {
                    AppToastHost.showFailureToast(R.string.gallery_media_action_failed)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                AppToastHost.showFailureToast(exception)
            } finally {
                mediaPermissionResult = null
                pendingMediaPermission = null
                isMediaActionRunning = false
                mediaRetriever.invalidate()
            }
        }
    }

    fun onMediaPermissionResult(granted: Boolean) {
        if (pendingMediaPermission == null) return
        pendingMediaPermission = null
        mediaPermissionResult?.complete(granted)
    }

    private fun applyMediaAction(action: MediaAction, media: List<Media>) {
        if (media.isEmpty()) return
        val uris = media.mapTo(hashSetOf(), Media::uri)
        val transform: (Media) -> Media? = {
            when (action) {
                MediaAction.Favorite -> it.copy(isFavorite = true)
                MediaAction.Unfavorite -> if (selectedAlbumId == Album.FAVORITES_ID) null
                else it.copy(isFavorite = false)

                MediaAction.Trash, MediaAction.Restore, MediaAction.Delete -> null
            }
        }
        sourceMediaState.value = sourceMediaState.value.updateMedia(uris, transform)
        val previous = _mediaState.value
        val updated = previous.updateMedia(uris, transform)
        _mediaState.value = updated
        _filteredMediaState.update {
            val filtered = if (it.mediaState === previous) updated
            else it.mediaState.updateMedia(uris, transform)
            it.copy(mediaState = filtered)
        }
        if (action == MediaAction.Favorite || action == MediaAction.Unfavorite) {
            selectedMedia.indices.forEach { index ->
                if (selectedMedia[index].uri in uris) {
                    selectedMedia[index] =
                        selectedMedia[index].copy(isFavorite = action == MediaAction.Favorite)
                }
            }
        } else selectedMedia.removeAll { it.uri in uris }

        val albums = _albumsState.value.albums.toMutableList()
        fun updateAlbum(album: Album, delta: Int) {
            if (delta == 0) return
            val index = albums.indexOfFirst { it.id == album.id }
            val current = albums.getOrNull(index) ?: album
            val count = (current.count + delta).coerceAtLeast(0)
            if (count == 0L) {
                if (index >= 0) albums.removeAt(index)
            } else {
                val updated = current.copy(count = count)
                if (index >= 0) albums[index] = updated
                else if (album.id == Album.FAVORITES_ID) albums.add(minOf(1, albums.size), updated)
                else albums.add(updated)
            }
        }

        val favoriteCount = media.count { it.isFavorite && !it.isTrashed }
        val favoriteMedia = media.firstOrNull { it.isFavorite || action == MediaAction.Favorite }
        updateAlbum(
            Album.Favorites.copy(
                uri = favoriteMedia?.uri.orEmpty(),
                pathToThumbnail = favoriteMedia?.path.orEmpty(),
                timestamp = favoriteMedia?.timestamp ?: 0
            ),
            when (action) {
                MediaAction.Favorite -> media.count { !it.isFavorite && !it.isTrashed }
                MediaAction.Unfavorite, MediaAction.Trash -> -favoriteCount
                MediaAction.Restore -> media.count { it.isFavorite && it.isTrashed }
                MediaAction.Delete -> 0
            }
        )
        updateAlbum(
            Album.Trash,
            when (action) {
                MediaAction.Trash -> media.count { !it.isTrashed }
                MediaAction.Restore, MediaAction.Delete -> -media.count { it.isTrashed }
                else -> 0
            }
        )
        _albumsState.value = _albumsState.value.copy(albums = albums)
        if (selectedAlbumId != Album.ALL_ID && !sourceMediaState.value.isLoading &&
            sourceMediaState.value.media.isEmpty()
        ) {
            getAlbum(Album.ALL_ID)
        }
    }

    private val emptyAlbum = Album(
        id = -1,
        label = "All",
        uri = "",
        pathToThumbnail = "",
        timestamp = 0,
        relativePath = ""
    )

    private var albumJob: Job? by smartJob()

    private fun getAlbums(allowedMedia: AllowedMedia) {
        albumJob = componentScope.launch {
            mediaRetriever.getAlbumsWithType(allowedMedia)
                .flowOn(defaultDispatcher)
                .collectLatest { result ->
                    if (isMediaActionRunning) return@collectLatest
                    val data = result.getOrNull().orEmpty()
                    val error = if (result.isFailure) result.exceptionOrNull()?.message
                        ?: "An error occurred" else ""
                    val albums = listOf(emptyAlbum) + data
                    _albumsState.emit(AlbumState(albums = albums, error = error))
                    if (result.isSuccess &&
                        (selectedAlbumId == Album.FAVORITES_ID || selectedAlbumId == Album.TRASH_ID) &&
                        albums.none { it.id == selectedAlbumId && it.count > 0 }
                    ) {
                        getAlbum(Album.ALL_ID)
                    }
                }
        }
    }

    private var mediaGettingJob: Job? by smartJob()

    private fun getMedia(
        albumId: Long,
        allowedMedia: AllowedMedia
    ) {
        val current = sourceMediaState.value
        val isRefreshing = categoryState.isCurrentAlbum(albumId, allowedMedia) && !current.isLoading
        sourceMediaState.value = if (isRefreshing) current.copy(isRefreshing = true)
        else MediaState()
        if (!isRefreshing) _filteredMediaState.value = FilteredMediaState()
        categoryState.openAlbum(albumId, allowedMedia)
        mediaGettingJob = componentScope.launch {
            mediaRetriever.mediaFlowWithType(albumId, allowedMedia)
                .flowOn(defaultDispatcher)
                .collectLatest { result ->
                    if (isMediaActionRunning) return@collectLatest
                    val data = result.getOrNull().orEmpty()
                    if (selectedMedia.isNotEmpty()) {
                        val updatedMedia =
                            withContext(defaultDispatcher) { data.associateBy(Media::uri) }
                        if (isMediaActionRunning) return@collectLatest
                        selectedMedia.indices.forEach { index ->
                            updatedMedia[selectedMedia[index].uri]?.let {
                                selectedMedia[index] = it
                            }
                        }
                    }

                    val error = if (result.isFailure) result.exceptionOrNull()?.message
                        ?: "An error occurred" else ""
                    sourceMediaState.emit(
                        MediaState(media = data, error = error, isLoading = false)
                    )
                    if (result.isSuccess && (semanticSearchState.value.isWaitingForPermission ||
                                galleryOcrState.value.isWaitingForPermission)
                    ) {
                        galleryIndexScheduler.refresh()
                    }
                }
        }
    }

    fun filterMedia(
        searchKeyword: String,
        isForceReset: Boolean
    ) {
        val keyword = if (isForceReset) "" else searchKeyword
        if (keyword.isNotBlank()) clearSearchImage()
        this.searchKeyword.value = keyword
    }

    private suspend fun SearchRequest.searchByText(
        media: List<Media>,
        includeOcr: Boolean
    ): List<Media> {
        val [keyword, image] = input
        if (image != null) return emptyList()

        var matches = media.searchByName(keyword)
        if (includeOcr) {
            val recognized = runSuspendCatching {
                galleryOcrRepository.search(keyword, media)
            }.onFailure(AppToastHost::showFailureToast).getOrDefault(emptyList())

            matches = mergeMediaSearchResults(matches, recognized)
        }
        if (semantic.enabled && !keyword.isFilenameOnlyQuery() && semantic.settings.groupPeople) {
            matches = mergeMediaSearchResults(
                nameMatches = media.searchByPeople(keyword, category.namedPeople),
                contentMatches = matches
            )
        }
        return matches
    }

    private suspend fun SearchRequest.searchByContent(media: List<Media>): List<Media> {
        val [keyword, image] = input
        val settings = semantic.settings
        return if (image == null) {
            semanticSearchRepository.search(
                query = keyword,
                media = media,
                minimumSimilarity = settings.textThreshold
            )
        } else {
            semanticSearchRepository.searchByImage(
                uri = image,
                media = media,
                minimumSimilarity = settings.imageThreshold,
                groupPeople = settings.groupPeople
            )
        }
    }

    private fun MediaState.withMappedMedia(
        settings: MediaDisplaySettings
    ): MediaState {
        val labels by lazy(LazyThreadSafetyMode.NONE) {
            MediaDateLabels(getString(R.string.header_today), getString(R.string.header_yesterday))
        }
        val mapped = media.groupMedia(settings) { date, group -> labels.format(date, group) }
        return copy(
            media = if (settings.dateGroup == MediaDateGroup.None) media else {
                mapped.mapNotNullTo(ArrayList(media.size)) { (it as? MediaItem.MediaViewItem)?.media }
            },
            mappedMedia = mapped
        )
    }

    private fun displayedMedia(): Flow<DisplayedMedia> {
        val sortedMediaState = combine(
            sourceMediaState,
            _displaySettings.map { it.mediaOrder }.distinctUntilChanged()
        ) { state, order -> state to order }
            .mapLatest { [state, order] ->
                withContext(ioDispatcher) {
                    SortedMedia(state, state.copy(media = order.sortMedia(state.media)), order)
                }
            }
        return combine(sortedMediaState, _displaySettings) { sorted, settings ->
            sorted to settings
        }.mapLatest { [sorted, settings] ->
            if (sorted.order != settings.mediaOrder) return@mapLatest null
            val mapped =
                withContext(defaultDispatcher) { sorted.state.withMappedMedia(settings) }
            if (sorted.source !== sourceMediaState.value) return@mapLatest null
            _mediaState.value = mapped
            DisplayedMedia(sorted.source, sorted.state, mapped, settings)
        }.filterNotNull()
    }

    private suspend fun collectSearchResults() {
        val semanticRequest = combine(
            _isSemanticSearchEnabled,
            semanticSearchState,
            semanticSearchRevision,
            settingsManager.settingsState.map {
                it.semanticSearchSettings.copy(
                    categoryThresholds = emptyMap(),
                    customCategories = emptyList()
                )
            }.distinctUntilChanged()
        ) { enabled, state, revision, settings ->
            SemanticSearchRequest(
                enabled = enabled,
                modelsReady = state.modelsReady,
                isDownloading = state.isDownloading,
                revision = revision,
                indexedBatch = state.processedImages / 32,
                isIndexing = state.isIndexing,
                settings = settings
            )
        }.distinctUntilChanged()
        val ocrSearch = combine(
            settingsManager.settingsState.map { it.isGalleryOcrEnabled }.distinctUntilChanged(),
            galleryOcrRepository.state.map { it.indexRevision }.distinctUntilChanged()
        ) { enabled, revision -> revision.takeIf { enabled } }.distinctUntilChanged()
        val searchInput = combine(
            searchKeyword,
            _semanticSearchImage,
            ocrSearch
        ) { keyword, image, revision ->
            SearchInput(
                keyword = keyword,
                image = image,
                ocrRevision = revision.takeIf { image == null && !keyword.isFilenameOnlyQuery() }
            )
        }.distinctUntilChanged()

        combine(
            displayedMedia(),
            searchInput,
            semanticRequest,
            categoryState.selection,
            transform = ::SearchRequest
        ).collectLatest(::applySearch)
    }

    private suspend fun applySearch(request: SearchRequest) {
        val [display, input, semantic, selection] = request
        val [keyword, image, ocrRevision] = input
        val [source, state, mapped, settings] = display
        fun isCurrentFilter() = source === sourceMediaState.value &&
                settings == _displaySettings.value &&
                keyword == searchKeyword.value &&
                image == _semanticSearchImage.value &&
                selection.id == categoryState.selected.value

        fun publishResults(results: MediaState) {
            if (isCurrentFilter()) {
                _filteredMediaState.value =
                    FilteredMediaState(results, keyword, image, selection.id)
            }
        }

        val category = selection.result
        val [enabled, modelsReady, isDownloading] = semantic
        val inTrash = selectedAlbumId == Album.TRASH_ID
        val canSearchSemantic = !inTrash && enabled && modelsReady && !isDownloading &&
                (image != null || !keyword.isFilenameOnlyQuery()) && state.error.isEmpty()
        val canSearchOcr = !inTrash && ocrRevision != null && allowedMedia != AllowedMedia.Videos
        if (!isCurrentFilter()) return
        if (enabled && selection.id != null && category == null) {
            if (selection.isLoading) {
                _filteredMediaState.update {
                    it.copy(mediaState = it.mediaState.copy(isLoading = true))
                }
            } else {
                categoryState.selected.value = null
            }
            return
        }
        if ((canSearchSemantic || canSearchOcr) && state.isLoading) return
        if (image == null && keyword.isBlank() && category == null) {
            publishResults(mapped)
            return
        }
        val searchState = if (category != null && enabled) {
            withContext(defaultDispatcher) {
                val categoryUris = category.media.mapTo(hashSetOf(), Media::uri)
                state.copy(media = state.media.filter { it.uri in categoryUris })
            }
        } else state
        _isSearchingContent.value = canSearchSemantic || canSearchOcr
        try {
            val textMatches = withContext(ioDispatcher) {
                request.searchByText(searchState.media, canSearchOcr)
            }
            val displaySettings = if (canSearchSemantic) {
                settings.copy(dateGroup = MediaDateGroup.None)
            } else settings
            val contentMatches = if (canSearchSemantic) {
                delay(350)
                try {
                    request.searchByContent(searchState.media)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isCurrentFilter()) return
                    AppToastHost.showFailureToast(e)
                    null
                }
            } else null

            val filtered = withContext(ioDispatcher) {
                val matches = if (contentMatches == null) textMatches
                else mergeMediaSearchResults(textMatches, contentMatches)
                searchState.copy(media = matches).withMappedMedia(displaySettings)
            }
            if (canSearchSemantic && !_isSemanticSearchEnabled.value) return
            publishResults(filtered)
        } finally {
            _isSearchingContent.value = false
        }
    }

    init {
        componentScope.launch { categoryState.collect() }
        componentScope.launch { collectSearchResults() }
        runSemanticSearchOperation(semanticSearchRepository::refresh)
        if (settingsState.rememberGalleryDisplaySettings) {
            _displaySettings.value = MediaDisplaySettings.fromString(
                settingsState.galleryDisplaySettings
            ) ?: MediaDisplaySettings()
        }
        _isSemanticSearchEnabled.value = settingsState.isSemanticSearchEnabled
        settingsManager.settingsState.onEach {
            if (settingsState.isSemanticSearchEnabled != it.isSemanticSearchEnabled) {
                if (!it.isSemanticSearchEnabled) clearSearchImage()
                _isSemanticSearchEnabled.value = it.isSemanticSearchEnabled &&
                        allowedMedia !is AllowedMedia.Videos
            }
            _settingsState.value = it
        }.launchIn(componentScope)
    }

    internal data class FilteredMediaState(
        val mediaState: MediaState = MediaState(),
        val keyword: String = "",
        val image: String? = null,
        val category: String? = null
    )

    private data class SortedMedia(
        val source: MediaState,
        val state: MediaState,
        val order: MediaOrder
    )

    private data class DisplayedMedia(
        val source: MediaState,
        val state: MediaState,
        val mapped: MediaState,
        val settings: MediaDisplaySettings
    )

    private data class SearchInput(
        val keyword: String,
        val image: String?,
        val ocrRevision: Long?
    )

    private data class SearchRequest(
        val display: DisplayedMedia,
        val input: SearchInput,
        val semantic: SemanticSearchRequest,
        val category: MediaPickerCategories.Selection
    )

    private data class SemanticSearchRequest(
        val enabled: Boolean,
        val modelsReady: Boolean,
        val isDownloading: Boolean,
        val revision: Int,
        val indexedBatch: Int,
        val isIndexing: Boolean,
        val settings: SemanticSearchSettings
    )

    @AssistedFactory
    interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            onGoBack: (() -> Unit)? = null,
            onPicked: (List<Uri>) -> Unit = {},
            isGalleryMode: Boolean = false
        ): MediaPickerComponent
    }

    private companion object {
        val semanticSearchSettingsMutex = Mutex()
    }

}