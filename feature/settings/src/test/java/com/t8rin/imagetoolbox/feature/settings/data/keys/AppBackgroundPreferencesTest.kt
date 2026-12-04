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

package com.t8rin.imagetoolbox.feature.settings.data.keys

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.GradientFill
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.GradientType
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.feature.settings.data.SettingsBackup
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPhotoImporter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.buffer
import okio.sink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.util.Base64

class AppBackgroundPreferencesTest {

    @get:Rule
    val temporary = TemporaryFolder()

    private val default = AppBackground()

    @Test
    fun newerSelectionWinsWhenTwoScreensImportPhotos() = withDataStore { store ->
        val reading = CompletableDeferred<Unit>()
        val replacement = CompletableDeferred<ByteArray>()
        val importer = AppBackgroundPhotoImporter { uri ->
            if (uri == "first") {
                reading.complete(Unit)
                awaitCancellation()
            }
            replacement.await().toAppBackgroundPhotoData()
        }
        val background = AppBackgroundPreferencesImpl(store) { importer }
        val first = launch { background.setPhoto("first") }
        reading.await()
        assertTrue(background.isImportingPhoto.first())

        val second = launch { background.setPhoto("second") }
        first.join()
        assertFalse(first.isCancelled)
        assertTrue(background.isImportingPhoto.first())

        replacement.complete(byteArrayOf(1, 2, 3))
        second.join()
        assertFalse(background.isImportingPhoto.first())
        val saved = store.data.first().toAppBackground(default)
        assertEquals(AppBackground.Photo.Custom, saved.photo)
        assertEquals("data:image/webp;base64,AQID", saved.customPhoto)
    }

    @Test
    fun pickingAPresetDuringImportKeepsThePreset() = withDataStore { store ->
        val reading = CompletableDeferred<Unit>()
        val background = AppBackgroundPreferencesImpl(store) {
            AppBackgroundPhotoImporter {
                reading.complete(Unit)
                awaitCancellation()
            }
        }
        val pending = launch { background.setPhoto("slow") }
        reading.await()
        background.update {
            it.copy(
                mode = AppBackground.Mode.Photo,
                photo = AppBackground.Photo.Forest
            )
        }
        pending.join()

        assertFalse(pending.isCancelled)
        assertFalse(background.isImportingPhoto.first())
        val saved = store.data.first().toAppBackground(default)
        assertEquals(AppBackground.Photo.Forest, saved.photo)
        assertNull(saved.customPhoto)
    }

    @Test
    fun appearanceChangesDuringPhotoImportSurviveTheSelection() = withDataStore { store ->
        val reading = CompletableDeferred<Unit>()
        val result = CompletableDeferred<ByteArray>()
        val background = AppBackgroundPreferencesImpl(store) {
            AppBackgroundPhotoImporter {
                reading.complete(Unit)
                result.await().toAppBackgroundPhotoData()
            }
        }
        val pending = launch { background.setPhoto("slow") }
        reading.await()
        background.setTransparency(0.3f)
        background.setBlurRadius(16)
        background.setUseBackgroundColors(true)
        result.complete(byteArrayOf(7))
        pending.join()

        val saved = store.data.first().toAppBackground(default)
        assertEquals(0.3f, saved.transparency, 0f)
        assertEquals(16, saved.blurRadius)
        assertTrue(saved.hasBackgroundColors)
        assertEquals(false, store.data.first()[DYNAMIC_COLORS])
        assertEquals(AppBackground.Photo.Custom, saved.photo)
    }

    @Test
    fun resetClearsTheLiveStoreAndSubsequentEditsStartFromDefaults() = withDataStore { store ->
        store.edit {
            it.setAppBackgroundPhoto(byteArrayOf(1).toAppBackgroundPhotoData())
            it[APP_OPEN_COUNT] = 15
        }
        SettingsBackup.reset(store)
        val reset = store.data.first()
        assertEquals(setOf(APP_OPEN_COUNT), reset.asMap().keys)
        assertEquals(1, reset[APP_OPEN_COUNT])
        store.edit { it[APP_BACKGROUND_ENABLED] = false }
        assertEquals(default, store.data.first().toAppBackground(default))
    }

    @Test
    fun settingsAndFullBackupsRestoreCustomPhotoAndGradient() = runBlocking {
        val webp = "UklGRh4AAABXRUJQVlA4TBEAAAAvAAAAAAdQssrUsv+BiOh/AAA="
        val expected = AppBackground(
            isEnabled = true,
            mode = AppBackground.Mode.Photo,
            photo = AppBackground.Photo.Custom,
            customPhoto = "data:image/webp;base64,$webp",
            gradient = GradientFill(
                palette = GradientPalette.Custom(
                    listOf(ColorModel(0x55AA1133), ColorModel(0xFF223344.toInt()))
                ),
                type = GradientType.Radial,
                angle = 72f,
                centerX = 0.3f,
                centerY = 0.6f,
                radius = 1.4f
            ),
            transparency = 0.75f,
            blurRadius = 12,
            useBackgroundColors = true
        )
        val preferences = mutablePreferencesOf().apply {
            setAppBackgroundPhoto(Base64.getDecoder().decode(webp).toAppBackgroundPhotoData())
            updateAppBackground(default) { expected }
        }
        val filesDir = temporary.newFolder()
        val settingsFile = SettingsBackup.settingsFile(filesDir)
        settingsFile.parentFile!!.mkdirs()
        settingsFile.sink().buffer().use { PreferencesSerializer.writeTo(preferences, it) }

        for (fullBackup in listOf(false, true)) {
            val backup = ByteArrayOutputStream()
            SettingsBackup.write(filesDir, backup, fullBackup)
            val restored = backup.toByteArray().inputStream().use {
                SettingsBackup.read(it, temporary.newFolder())
            }
            assertEquals("fullBackup=$fullBackup", expected, restored.toAppBackground(default))
            assertEquals(false, restored[DYNAMIC_COLORS])
        }
    }

    @Test
    fun backgroundAndSystemColorsHonorTheLatestSelection() = withDataStore { store ->
        val background = AppBackgroundPreferencesImpl(store) { AppBackgroundPhotoImporter { null } }
        background.update { it.copy(isEnabled = true) }
        background.setUseBackgroundColors(true)
        assertEquals(false, store.data.first()[DYNAMIC_COLORS])
        assertTrue(store.data.first().toAppBackground(default).hasBackgroundColors)

        background.setTransparency(0f)
        assertTrue(store.data.first().toAppBackground(default).hasBackgroundColors)
        background.update { it.copy(isEnabled = false) }
        assertFalse(store.data.first().toAppBackground(default).hasBackgroundColors)
        assertTrue(store.data.first().toAppBackground(default).useBackgroundColors)
        store.edit { it.setDynamicColors(true) }
        background.update { it.copy(isEnabled = true, transparency = 1f) }

        val prefs = store.data.first()
        assertEquals(true, prefs[DYNAMIC_COLORS])
        assertFalse(prefs.toAppBackground(default).useBackgroundColors)
    }

    @Test
    fun blurRadiusIsBoundedForSavedAndRestoredValues() = withDataStore { store ->
        val background = AppBackgroundPreferencesImpl(store) { AppBackgroundPhotoImporter { null } }
        background.setBlurRadius(Int.MAX_VALUE)
        assertEquals(
            AppBackground.BlurRadiusRange.last,
            store.data.first()[APP_BACKGROUND_BLUR_RADIUS]
        )
        store.edit { it[APP_BACKGROUND_BLUR_RADIUS] = -1 }
        assertEquals(0, store.data.first().toAppBackground(default).blurRadius)
    }

    @Test
    fun disablingBackgroundKeepsPhotoAndTransparency() {
        val prefs = mutablePreferencesOf(APP_BACKGROUND_TRANSPARENCY to 0.8f)
        prefs.setAppBackgroundPhoto(byteArrayOf(1, 2, 3).toAppBackgroundPhotoData())
        val before = prefs.toAppBackground(default)
        prefs.updateAppBackground(default) { it.copy(isEnabled = false) }

        val disabled = prefs.toAppBackground(default)
        assertEquals(before.copy(isEnabled = false), disabled)
        prefs.updateAppBackground(default) { it.copy(isEnabled = true) }
        assertEquals(before, prefs.toAppBackground(default))
    }

    @Test
    fun removingCustomPhotoClearsItsStoredData() {
        val prefs = mutablePreferencesOf()
        prefs.setAppBackgroundPhoto(byteArrayOf(1, 2, 3).toAppBackgroundPhotoData())

        prefs.updateAppBackground(default) { it.copy(photo = default.photo, customPhoto = null) }

        assertNull(prefs[APP_BACKGROUND_PHOTO_DATA])
        assertEquals(
            default.copy(isEnabled = true, mode = AppBackground.Mode.Photo),
            prefs.toAppBackground(default)
        )
    }

    @Test
    fun missingBackgroundSettingsUseDefaults() {
        assertEquals(default, mutablePreferencesOf().toAppBackground(default))
    }

    private fun withDataStore(
        block: suspend CoroutineScope.(DataStore<Preferences>) -> Unit
    ) = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + Job())
        val store = PreferenceDataStoreFactory.create(scope = scope) {
            temporary.root.resolve("settings.preferences_pb")
        }
        try {
            withTimeout(10_000) { block(store) }
        } finally {
            scope.cancel()
        }
    }
}