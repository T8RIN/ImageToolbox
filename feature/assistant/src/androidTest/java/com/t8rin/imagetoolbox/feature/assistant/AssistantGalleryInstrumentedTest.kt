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

package com.t8rin.imagetoolbox.feature.assistant

import android.content.ContentValues
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.snapshotFlow
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.domain.saving.StorageItem
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.di.SettingsStateEntryPoint
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.model.Setting
import com.t8rin.imagetoolbox.core.settings.presentation.model.key
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.assistant.data.AndroidAssistantGallerySearch
import com.t8rin.imagetoolbox.feature.assistant.di.AssistantEntryPoint
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGalleryQuery
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGalleryResult.Companion.PREVIEW_COUNT
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGallerySearch.Mode
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantPhotoPlan
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantScreenContext
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantSetting
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantTool
import com.t8rin.imagetoolbox.feature.assistant.presentation.AssistantScreen
import com.t8rin.imagetoolbox.feature.crop.presentation.CropScreen
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryIndexScheduler
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryOcrRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.MediaRetriever
import com.t8rin.imagetoolbox.feature.media_picker.domain.SemanticSearchRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Album
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.AllowedMedia
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.GalleryOcrState
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Media
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchCategory
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchCategoryResult
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.SemanticSearchState
import com.t8rin.imagetoolbox.feature.media_picker.presentation.GalleryScreen
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsScreen
import com.t8rin.neural_tools.assistant.AssistantModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AssistantGalleryInstrumentedTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val services = app.entryPoint<AssistantEntryPoint>()
    private val resources = services.resources
    private val settings = MutableStateFlow(SettingsState.Default)
    private val state = MutableStateFlow(
        SemanticSearchState(
            modelsReady = true,
            faceModelsReady = true, indexedImages = 30
        )
    )
    private var permission = true
    private var photos = (1..30).map(::photo)
    private var groups = emptyList<SemanticSearchCategoryResult>()
    private var ranked = emptyList<Media>()
    private var searches = 0
    private var searchedQuery: String? = null
    private var noExactMatches = false
    private val thresholds = mutableListOf<Float>()
    private var afterSearch: () -> Unit = {}
    private var refresh: suspend () -> Unit = {}
    private var ocrPending = false
    private var ocrText = emptyMap<Media, String>()

    private fun search(retriever: MediaRetriever? = null) = AndroidAssistantGallerySearch(
        context = object : ContextWrapper(app) {
            override fun checkPermission(permissionName: String, pid: Int, uid: Int): Int =
                if (permission) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
        },
        settings = object : SettingsProvider {
            override val settingsState = settings
            override suspend fun getSettingsState() = settings.value
        },
        mediaRetriever = retriever ?: object : MediaRetriever {
            override fun getAlbumsWithType(allowedMedia: AllowedMedia) =
                flowOf(Result.success(emptyList<Album>()))

            override fun mediaFlowWithType(albumId: Long, allowedMedia: AllowedMedia) =
                getMediaByType(allowedMedia)

            override fun getMediaByAlbumIdWithType(albumId: Long, allowedMedia: AllowedMedia) =
                getMediaByType(allowedMedia)

            override fun getMediaByType(allowedMedia: AllowedMedia) = flowOf(Result.success(photos))
        },
        semantic = object : SemanticSearchRepository by services.semanticSearch {
            override val state = this@AssistantGalleryInstrumentedTest.state
            override suspend fun refresh() = refresh.invoke()
            override suspend fun people(media: List<Media>) = groups
            override suspend fun search(
                query: String,
                media: List<Media>,
                minimumSimilarity: Float
            ): List<Media> {
                searches++
                searchedQuery = query
                thresholds.add(minimumSimilarity)
                ranked = media
                afterSearch()
                return if (noExactMatches && minimumSimilarity > 0f) emptyList() else media
            }
        },
        ocr = object : GalleryOcrRepository {
            override val state = MutableStateFlow(GalleryOcrState())
            override suspend fun getStorageItems() = emptyList<StorageItem>()
            override fun updateWorkState(isQueued: Boolean?, isWaitingForPermission: Boolean?) =
                Unit

            override suspend fun downloadModels() = Unit

            override suspend fun index(
                media: List<Media>,
                pruneMissing: Boolean,
                shouldYield: () -> Boolean
            ) = false

            override suspend fun search(query: String?, media: List<Media>) =
                media.filter { photo -> ocrText[photo]?.let { query == null || it.contains(query) } == true }

            override suspend fun getRecognizedText(media: Media) = ocrText[media]

            override suspend fun hasPending(media: List<Media>) = ocrPending
        },
        scheduler = object : GalleryIndexScheduler {
            override fun start() = Unit
            override fun refresh() = Unit
            override suspend fun stopSemanticSearch() = Unit
        },
        resources = resources,
        dispatchers = object : DispatchersHolder {
            override val uiDispatcher = Dispatchers.Default
            override val ioDispatcher = Dispatchers.IO
            override val defaultDispatcher = Dispatchers.Default
            override val decodingDispatcher = Dispatchers.Default
            override val encodingDispatcher = Dispatchers.Default
        }
    )

    @Test
    fun anyTextAndLiteralTextSearchWorkWithSemanticSearchDisabled() = runBlocking {
        settings.value =
            settings.value.copy(isGalleryOcrEnabled = true, isSemanticSearchEnabled = false)
        ocrText = mapOf(photos[0] to "Station", photos[1] to "Exit")
        val search = search()
        val anyText = search.search(AssistantGalleryQuery(ocrText = ""), Mode.New, 1)
        assertEquals(
            setOf(photos[0].uri, photos[1].uri),
            anyText.gallery!!.photos.map { it.uri }.toSet()
        )
        val literal = search.search(AssistantGalleryQuery(ocrText = "Exit"), Mode.Narrow, 2)
        assertEquals(listOf(photos[1].uri), literal.gallery!!.photos.map { it.uri })
        assertEquals(0, searches)
    }

    @Test
    fun ocrDistinguishesDisabledPendingAndCompletedEmptySearches() = runBlocking {
        val search = search()
        val query = AssistantGalleryQuery(ocrText = "")
        val disabled = search.search(query, Mode.New, 1)
        assertEquals(resources.getString(R.string.gallery_ocr_disabled), disabled.text)

        settings.value = settings.value.copy(isGalleryOcrEnabled = true)
        ocrPending = true
        val pending = search.retry(1)
        assertEquals(resources.getString(R.string.gallery_ocr_pending), pending.text)
        assertFalse(pending.gallery!!.state.complete)

        ocrPending = false
        val empty = search.retry(1)
        assertEquals(resources.getString(R.string.assistant_gallery_empty), empty.text)
        assertTrue(empty.gallery!!.state.complete)
    }

    @Test
    fun capabilitySnapshotDoesNotWaitForBackgroundIndexing() = runBlocking {
        refresh = { awaitCancellation() }
        val capabilities = withTimeout(1_000) { search().catalog() }
        assertTrue(capabilities.people.isEmpty())
    }

    @Test
    fun galleryRepliesKeepTheRequestLanguageAfterRestoreAndPagination() = runBlocking {
        val first = search().search(AssistantGalleryQuery(), Mode.New, 1, language = "fr")
        assertEquals(
            resources.getStringLocalized(
                R.string.assistant_gallery_found,
                "fr",
                photos.size
            ), first.text
        )
        val gallery = requireNotNull(first.gallery)
        assertEquals("fr", gallery.state.language)
        val restored = search()
        restored.restore(listOf(gallery))
        assertEquals(first.text, restored.more(1).text)
        val changed = restored.more(1, language = "de")
        assertEquals(
            resources.getStringLocalized(
                R.string.assistant_gallery_found,
                "de",
                photos.size
            ), changed.text
        )
        assertEquals("de", changed.gallery!!.state.language)
        val disabled = search().search(
            AssistantGalleryQuery(semantic = "bicycle"),
            Mode.New,
            2,
            language = "fr"
        )
        assertEquals(
            resources.getStringLocalized(R.string.assistant_gallery_disabled, "fr"),
            disabled.text
        )
    }

    @Test
    fun disabledSearchKeepsOriginalConditionsAndRetryReadsChangedSettings() = runBlocking {
        val search = search()
        val query = AssistantGalleryQuery(semantic = "a beach", people = listOf("Саша"))
        val disabled = search.search(query, Mode.New, 1)
        assertEquals(Setting.SemanticSearch.key(), disabled.settings.single().key)
        assertTrue(disabled.gallery!!.photos.isEmpty())
        assertEquals(query, search.currentQuery())
        settings.value = settings.value.copy(isSemanticSearchEnabled = true)
        val peopleDisabled = search.retry(1)
        assertEquals(
            resources.getString(R.string.assistant_gallery_people_disabled),
            peopleDisabled.text
        )
        assertEquals(GalleryScreen.simpleName, peopleDisabled.tools.single().key)
        assertEquals(0, searches)
        enablePeople()
        groups = listOf(person(1, "Саша", photos.take(2)))
        assertEquals(2, search.retry(1).gallery!!.total)
        assertEquals(query, search.currentQuery())
    }

    @Test
    fun allPeopleAndMetadataAreAppliedBeforeSemanticRankingAndHiddenGroupsAreIgnored() =
        runBlocking {
            enablePeople()
            groups = listOf(
                person(1, "Саша", photos.take(20)), person(2, "Маша", photos.drop(15)),
                person(3, "Саша", photos, hidden = true)
            )
            val search = search()
            val result = search.search(
                AssistantGalleryQuery(
                    semantic = "a beach", people = listOf("Саша", "Маша"),
                    from = "2026-07-01", to = "2026-07-31", album = "Vacation", filename = "IMG*"
                ), Mode.New, 1
            )
            assertEquals(photos.subList(15, 20), ranked)
            assertEquals(5, result.gallery!!.total)
            assertTrue(result.gallery.people.isEmpty())
            assertFalse(search.catalog().people.any { it == "hidden" })
        }

    @Test
    fun duplicateNamesRequireSelectionAndHiddenIdentityCannotBeSelected() = runBlocking {
        enablePeople()
        groups = listOf(
            person(1, "Саша", photos.take(3)), person(2, "Саша", photos.drop(3).take(4)),
            person(3, "Саша", photos, hidden = true)
        )
        val search = search()
        val result =
            search.search(AssistantGalleryQuery(people = listOf("Саша")), Mode.New, 1).gallery!!
        assertEquals(listOf(1L, 2L), result.people.map { it.id })
        assertEquals(0, searches)
        assertTrue(runCatching { search.choosePerson(1, 3) }.isFailure)
        assertEquals(4, search.choosePerson(1, 2).gallery!!.total)
    }

    @Test
    fun nextPageUsesAllResultsAndRefinementIncludesPhotosOutsideShownPage() = runBlocking {
        val search = search()
        val first = search.search(AssistantGalleryQuery(album = "Vacation"), Mode.New, 1).gallery!!
        assertEquals(30, first.total)
        assertEquals(30, first.photos.size)
        val second = search.more(1).gallery!!
        assertEquals(first.photos.drop(PREVIEW_COUNT), second.photos)
        val refined =
            search.search(first.query.copy(filename = "IMG_1.jpg"), Mode.Narrow, 2).gallery!!
        assertEquals(1, refined.total)
        assertEquals(photos.first().uri, refined.photos.single().uri)
        assertFalse(search.isCurrent(1))
        assertEquals(0, searches)
        val fresh = search.search(AssistantGalleryQuery(), Mode.New, 3).gallery!!
        assertEquals(30, fresh.total)
    }

    @Test
    fun restoredSearchKeepsPaginationAndTheWholePreviousSelection() = runBlocking {
        val firstSearch = search()
        val first =
            firstSearch.search(AssistantGalleryQuery(album = "Vacation"), Mode.New, 1).gallery!!
        val second = firstSearch.more(1).gallery!!
        val restored = search()
        restored.restore(listOf(first, second))
        assertTrue(restored.isCurrent(1))
        assertEquals(first.query, restored.currentQuery())
        val lastPage = restored.more(1).gallery!!
        assertEquals(photos.drop(PREVIEW_COUNT * 2).map { it.uri }, lastPage.photos.map { it.uri })
        val narrowed = restored.search(
            checkNotNull(restored.currentQuery()).copy(filename = photos.first().label),
            Mode.Narrow,
            2
        ).gallery!!
        assertEquals(listOf(photos.first().uri), narrowed.photos.map { it.uri })
    }

    @Test
    fun restoredRefinementKeepsItsOriginalResultSubsetOnRetry() = runBlocking {
        val initial = search()
        val first = initial.search(
            AssistantGalleryQuery(filename = photos.first().label),
            Mode.New,
            1
        ).gallery!!
        val narrowed =
            initial.search(AssistantGalleryQuery(filename = "*"), Mode.Narrow, 2).gallery!!
        val restored = search()
        restored.restore(listOf(first, narrowed))
        assertEquals(listOf(photos.first().uri), restored.retry(2).gallery!!.photos.map { it.uri })
    }

    @Test
    fun updatingFiltersKeepsAnExplicitResultSubsetUntilANewSearch() = runBlocking {
        val initial = search()
        initial.search(AssistantGalleryQuery(filename = photos.first().label), Mode.New, 1)
        val narrowed =
            initial.search(AssistantGalleryQuery(filename = "*"), Mode.Narrow, 2).gallery!!
        val restored = search()
        restored.restore(listOf(narrowed))
        val updated =
            restored.search(AssistantGalleryQuery(album = "Vacation"), Mode.Update, 3).gallery!!
        assertEquals(listOf(photos.first().uri), updated.photos.map { it.uri })
        val fresh =
            restored.search(AssistantGalleryQuery(album = "Vacation"), Mode.New, 4).gallery!!
        assertEquals(30, fresh.total)
    }

    @Test
    fun restoredPersonClarificationCanBeAnsweredAndTheChoiceSurvivesRetry() = runBlocking {
        enablePeople()
        groups =
            listOf(person(1, "Саша", photos.take(3)), person(2, "Саша", photos.drop(3).take(4)))
        val choices =
            search().search(AssistantGalleryQuery(people = listOf("Саша")), Mode.New, 1).gallery!!
        val reopened = search()
        reopened.restore(listOf(choices))
        val selected = reopened.choosePerson(1, 2).gallery!!
        assertEquals(4, selected.total)
        val restored = search()
        restored.restore(listOf(selected))
        assertEquals(selected.photos, restored.retry(1).gallery!!.photos)
    }

    @Test
    fun removingAPersonAlsoForgetsTheirPreviousDisambiguation() = runBlocking {
        enablePeople()
        groups =
            listOf(person(1, "Саша", photos.take(3)), person(2, "Саша", photos.drop(3).take(4)))
        val backend = search()
        val query = AssistantGalleryQuery(people = listOf("Саша"))
        backend.search(query, Mode.New, 1)
        assertEquals(4, backend.choosePerson(1, 2).gallery!!.total)
        val cleared = backend.search(AssistantGalleryQuery(), Mode.Update, 2).gallery!!
        assertTrue(cleared.state.chosenPeople.isEmpty())
        val requestedAgain = backend.search(query, Mode.Update, 3)
        assertEquals(2, requestedAgain.gallery!!.people.size)
    }

    @Test
    fun changingDateFiltersSearchesTheWholeLibraryAndDoesNotWaitForIndexing() = runBlocking {
        enablePeople()
        val august =
            LocalDate.of(2026, 8, 15).atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond()
        photos =
            photos.mapIndexed { index, media -> if (index >= 15) media.copy(timestamp = august) else media }
        groups = listOf(person(1, "Саша", photos))
        refresh = { awaitCancellation() }
        val search = search()
        val july =
            AssistantGalleryQuery(people = listOf("Саша"), from = "2026-07-01", to = "2026-07-31")
        assertEquals(15, withTimeout(2_000) { search.search(july, Mode.New, 1) }.gallery!!.total)
        val updated = withTimeout(2_000) {
            search.search(
                july.copy(from = "2026-08-01", to = "2026-08-31"),
                Mode.Update,
                2
            )
        }
        assertEquals(15, updated.gallery!!.total)
        assertEquals(
            photos.drop(15).map { it.uri }.toSet(),
            updated.gallery.photos.map { it.uri }.toSet()
        )
        assertEquals(listOf("Саша"), updated.gallery.query.people)
    }

    @Test
    fun revokedPermissionAndDisabledFeatureNeverReturnPhotos() = runBlocking {
        enablePeople()
        val search = search()
        afterSearch = { settings.value = settings.value.copy(isSemanticSearchEnabled = false) }
        val disabled = search.search(AssistantGalleryQuery(semantic = "a cat"), Mode.New, 1)
        assertEquals(resources.getString(R.string.assistant_gallery_disabled), disabled.text)
        assertTrue(disabled.gallery!!.photos.isEmpty())
    }

    @Test
    fun noPhotoPermissionDoesNotLookLikeEmptyResults() = runBlocking {
        assumeFalse(Environment.isExternalStorageManager())
        val search = search()
        permission = false
        val denied = search.search(AssistantGalleryQuery(filename = "IMG"), Mode.New, 2)
        assertEquals(resources.getString(R.string.assistant_gallery_permission), denied.text)
        assertTrue(denied.gallery!!.photos.isEmpty())
    }

    @Test
    fun indexedPeopleRemainSearchableWhenIndexingIsStopped() = runBlocking {
        enablePeople()
        groups = listOf(person(1, "Саша", photos.take(2)))
        state.value = state.value.copy(isIndexing = false, isQueued = false)
        val result = search().search(AssistantGalleryQuery(people = listOf("Саша")), Mode.New, 1)
        assertEquals(2, result.gallery!!.total)
        assertEquals(resources.getString(R.string.assistant_gallery_found, 2), result.text)
    }

    @Test
    fun unindexedPhotosAreDifferentFromAnEmptyLibrary() = runBlocking {
        enablePeople()
        state.value = state.value.copy(indexedImages = 0)
        val search = search()
        val pending = search.search(AssistantGalleryQuery(semantic = "a cat"), Mode.New, 1)
        assertEquals(resources.getString(R.string.assistant_gallery_index_pending), pending.text)
        photos = emptyList()
        assertEquals(resources.getString(R.string.assistant_gallery_empty), search.retry(1).text)
    }

    @Test
    fun indexingDoesNotAddStatusTextToSearchResults() = runBlocking {
        enablePeople()
        state.value = state.value.copy(isIndexing = true)
        val search = search()
        val result = search.search(AssistantGalleryQuery(semantic = "a cat"), Mode.New, 1)
        assertEquals(30, result.gallery!!.photos.size)
        assertEquals(resources.getString(R.string.assistant_gallery_found, 30), result.text)
    }

    @Test
    fun metadataSearchReturnsARealReadablePhotoWithoutAiSearch() = runBlocking {
        val name = "assistant-gallery-${System.nanoTime()}.png"
        val resolver = app.contentResolver
        val uri = checkNotNull(
            resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AssistantGalleryTest/")
                })
        )
        try {
            val bitmap = createBitmap(32, 32)
            try {
                resolver.openOutputStream(uri)!!
                    .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } finally {
                bitmap.recycle()
            }
            val result = search(services.mediaRetriever).search(
                AssistantGalleryQuery(filename = name, album = "AssistantGalleryTest"), Mode.New, 1
            ).gallery!!
            assertEquals(1, result.total)
            assertEquals(name, result.photos.single().name)
            resolver.openInputStream(result.photos.single().uri.toUri())!!
                .use { assertTrue(it.read() >= 0) }
        } finally {
            resolver.delete(uri, null, null)
        }
    }

    @Test
    fun previewsAllGalleryPhotosWithoutNavigationAndOpensTools() = runBlocking {
        val appSettings = app.entryPoint<SettingsStateEntryPoint>().settingsManager
        val wasEnabled = appSettings.getSettingsState().isAiAssistantEnabled
        val lifecycle = LifecycleRegistry()
        val destinations = Channel<Screen>(Channel.UNLIMITED)
        appSettings.setAiAssistantEnabled(true)
        try {
            appSettings.settingsState.first { it.isAiAssistantEnabled }
            val component = withContext(Dispatchers.Main) {
                services.assistantFactory(
                    componentContext = DefaultComponentContext(lifecycle),
                    screen = AssistantScreen(),
                    onGoBack = {},
                    onNavigate = { destinations.trySend(it) }
                )
            }
            photos = (1..125).map(::photo)
            enablePeople()
            state.value = state.value.copy(indexedImages = photos.size)
            val result = search().search(AssistantGalleryQuery("a beach"), Mode.New, 1).gallery!!
            assertEquals(photos.size, result.total)
            val previews = result.photos
            val uri = previews[PREVIEW_COUNT].uri
            withContext(Dispatchers.Main) { component.openGalleryPhoto(uri, previews) }
            assertEquals(uri, component.galleryPreviewUri)
            assertEquals(photos.map { it.uri }, component.galleryPreviewUris)
            assertTrue(destinations.tryReceive().isFailure)
            withContext(Dispatchers.Main) {
                component.updateGalleryPreviewUri(previews.last().uri)
            }
            assertEquals(previews.last().uri, component.galleryPreviewUri)
            withContext(Dispatchers.Main) { component.updateGalleryPreviewUri(null) }
            assertEquals(null, component.galleryPreviewUri)
            withContext(Dispatchers.Main) { component.openGalleryTool(CropScreen(uri.toUri())) }
            assertEquals(CropScreen(uri.toUri()), destinations.receive())
            withContext(Dispatchers.Main) {
                component.openSetting(AssistantSetting(Setting.SemanticSearch.key(), "", ""))
            }
            assertEquals(
                SettingsScreen(targetSetting = Setting.SemanticSearch),
                destinations.receive()
            )
            withContext(Dispatchers.Main) {
                component.openTool(
                    AssistantTool(GalleryScreen.simpleName, "", ""),
                    AssistantScreenContext()
                )
            }
            assertEquals(GalleryScreen, withTimeout(5_000) { destinations.receive() })
        } finally {
            withContext(Dispatchers.Main) { lifecycle.destroy() }
            appSettings.setAiAssistantEnabled(wasEnabled)
            destinations.close()
        }
    }

    @Test
    fun assistantFindsAndRefinesARealPhotoAfterReopeningTheChat() = runBlocking {
        assumeTrue(
            AssistantModels().installations()
                .any { it.variant == AssistantModel.Advanced && it.installed })
        val appSettings = app.entryPoint<SettingsStateEntryPoint>().settingsManager
        val previousSettings = appSettings.getSettingsState()
        val store = services.assistantStore
        val previousMessages = store.load()
        var lifecycle = LifecycleRegistry()
        val destinations = Channel<Screen>(Channel.UNLIMITED)
        val name = "assistant_gallery_${System.nanoTime()}.png"
        val resolver = app.contentResolver
        val uri = checkNotNull(
            resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AssistantGalleryTest/")
                })
        )
        try {
            val bitmap = createBitmap(32, 32)
            try {
                resolver.openOutputStream(uri)!!
                    .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } finally {
                bitmap.recycle()
            }
            appSettings.setAiAssistantEnabled(true)
            appSettings.setAiAssistantModel(AssistantModel.Advanced)
            appSettings.settingsState.first { it.isAiAssistantEnabled && it.aiAssistantModel == AssistantModel.Advanced }
            services.gallerySearch.clear()
            val catalog = services.gallerySearch.catalog(name)
            assertTrue(catalog.toString(), name in catalog.files)
            assertTrue(catalog.toString(), "AssistantGalleryTest" in catalog.albums)
            var component = withContext(Dispatchers.Main) {
                services.assistantFactory(
                    DefaultComponentContext(lifecycle), AssistantScreen(), {},
                    { destinations.trySend(it) })
            }
            withContext(Dispatchers.Main) {
                withTimeout(30_000) {
                    snapshotFlow { component.isLoading || component.isCheckingModels }.first { !it }
                }
                assertTrue(component.send("Найди файл $name"))
                lifecycle.destroy()
                lifecycle = LifecycleRegistry()
                component = services.assistantFactory(
                    DefaultComponentContext(lifecycle), AssistantScreen(), {},
                    { destinations.trySend(it) })
                assertTrue(component.isGenerating)
                withTimeout(60_000) { snapshotFlow { component.isGenerating }.first { !it } }
                val first = component.messages.last()
                assertEquals(first.toString(), 1, first.answer.gallery?.total)
                assertEquals(name, first.answer.gallery!!.photos.single().name)
                assertTrue(component.send("Из этих только из альбома AssistantGalleryTest"))
                withTimeout(60_000) { snapshotFlow { component.isGenerating }.first { !it } }
                val refined = component.messages.last()
                assertEquals(refined.toString(), 1, refined.answer.gallery?.total)
                assertEquals(name, refined.answer.gallery!!.query.filename)
                val found = refined.answer.gallery.photos.single().uri
                component.openGalleryPhoto(found, refined.answer.gallery.photos)
                assertEquals(found, component.galleryPreviewUri)
                assertEquals(listOf(found), component.galleryPreviewUris)
            }
            assertTrue(destinations.tryReceive().isFailure)
        } finally {
            withContext(Dispatchers.Main) { lifecycle.destroy() }
            appSettings.setAiAssistantModel(previousSettings.aiAssistantModel)
            appSettings.setAiAssistantEnabled(previousSettings.isAiAssistantEnabled)
            services.gallerySearch.clear()
            store.update { previousMessages }
            store.save()
            resolver.delete(uri, null, null)
            destinations.close()
        }
    }

    @Test
    fun structuredGalleryCommandsSeparateVisualDetailsFromOtherConditions() = runBlocking {
        val previous = AssistantGalleryQuery(
            "закаты",
            listOf("Alex"),
            "2026-07-01",
            "2026-07-31",
            "Vacation",
            "IMG*"
        )
        val plan =
            AssistantPhotoPlan.parse("""{"withinResults":true,"scene":"en la playa"}""")
        assertEquals(
            previous.copy(semantic = "закаты, en la playa"),
            plan.gallery(previous)
        )
        enablePeople()
        search().search(AssistantGalleryQuery(semantic = "закаты", album = "Vacation"), Mode.New, 1)
        assertEquals("закаты", searchedQuery)
    }

    @Test
    fun closestMatchesKeepMetadataFiltersAndAreClearlyMarked() = runBlocking {
        enablePeople()
        noExactMatches = true
        val backend = search()
        val query = AssistantGalleryQuery("кот на пляже", album = "Vacation", filename = "IMG_1*")
        val answer = backend.search(query, Mode.New, 1)
        assertEquals(
            listOf(
                1L,
                10L,
                11L,
                12L,
                13L,
                14L,
                15L,
                16L,
                17L,
                18L,
                19L
            ).map { "content://media/$it" }.toSet(), ranked.map { it.uri }.toSet()
        )
        assertTrue(checkNotNull(answer.gallery).state.approximate)
        assertEquals(query, answer.gallery.query)
        assertEquals(resources.getString(R.string.assistant_gallery_closest), answer.text)
        assertEquals(2, thresholds.size)
        assertEquals(0f, thresholds.last())
        val reopened = search()
        reopened.restore(listOf(answer.gallery))
        assertEquals(query, reopened.currentQuery())
    }

    @Test
    fun emptyMatchesDuringIndexingDoNotPretendThePhotosAreMissing() = runBlocking {
        enablePeople()
        noExactMatches = true
        refresh = { state.value = state.value.copy(isIndexing = true) }
        val answer = search().search(AssistantGalleryQuery("кот"), Mode.New, 1)
        assertEquals(resources.getString(R.string.assistant_gallery_index_pending), answer.text)
        assertEquals(1, searches)
    }

    @Test
    fun emptyMatchesRecheckStaleModelReadinessBeforeReportingNoPhotos() = runBlocking {
        enablePeople()
        noExactMatches = true
        refresh = { state.value = state.value.copy(modelsReady = false) }
        val answer = search().search(AssistantGalleryQuery("кот"), Mode.New, 1)
        assertEquals(resources.getString(R.string.assistant_gallery_models_missing), answer.text)
        assertEquals(1, searches)
    }

    @Test
    fun excludingNamedPeopleKeepsAllOtherFiltersWithoutSemanticRanking() = runBlocking {
        enablePeople()
        groups = listOf(person(1, "Alex", photos.take(10)))
        val query = AssistantGalleryQuery(album = "Vacation", excludedPeople = listOf("Alex"))
        val answer = search().search(query, Mode.New, 1)
        assertEquals(20, answer.gallery!!.total)
        assertTrue(answer.gallery.photos.none { photo ->
            photos.take(10).any { it.uri == photo.uri }
        })
        assertEquals(query, answer.gallery.query)
        assertEquals(0, searches)
    }

    private fun enablePeople() {
        settings.value = settings.value.copy(
            isSemanticSearchEnabled = true,
            semanticSearchSettings = settings.value.semanticSearchSettings.copy(groupPeople = true)
        )
    }

    private fun person(id: Long, name: String, media: List<Media>, hidden: Boolean = false) =
        SemanticSearchCategoryResult(
            SemanticSearchCategory.Person(
                id,
                name,
                "thumbnail:$id",
                hidden = hidden
            ), media
        )

    private fun photo(id: Int) = Media(
        id = id.toLong(),
        label = "IMG_$id.jpg",
        uri = "content://media/$id",
        path = "/Pictures/IMG_$id.jpg",
        relativePath = "Pictures/",
        albumID = 1,
        albumLabel = "Vacation",
        timestamp = 1_784_073_600,
        mimeType = "image/jpeg"
    )
}
