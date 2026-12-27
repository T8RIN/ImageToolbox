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

package com.t8rin.imagetoolbox.feature.settings.data

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.emoji.Emoji
import com.t8rin.imagetoolbox.core.resources.emoji.Emoji.initEmoji
import com.t8rin.imagetoolbox.core.settings.domain.model.DomainFontFamily
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppActivityClass
import com.t8rin.imagetoolbox.feature.settings.data.keys.AppearanceKeys
import com.t8rin.imagetoolbox.feature.settings.data.keys.toSettingsState
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPreferences
import com.t8rin.imagetoolbox.feature.settings.domain.AppThemeRepository
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppAppearance
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppTheme
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppThemeList
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

internal class AppThemeRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val jsonParser: JsonParser,
    private val appBackgroundPreferences: AppBackgroundPreferences,
    private val fileController: FileController,
    private val shareProvider: ShareProvider,
    @ApplicationContext private val context: Context,
    appScope: AppScope,
    dispatchersHolder: DispatchersHolder
) : AppThemeRepository, DispatchersHolder by dispatchersHolder {
    private var storedThemes: String? = null
    private var cachedThemes = emptyList<AppTheme>()

    override val themes: StateFlow<AppThemeList> = dataStore.data.map { preferences ->
        val saved = preferences[SavedThemes]
        if (saved != storedThemes) {
            storedThemes = saved
            cachedThemes = runCatching { readThemes(saved) }.getOrDefault(emptyList())
        }
        AppThemeList(
            themes = cachedThemes,
            selectedId = cachedThemes.selectedTheme(preferences)?.id
        )
    }.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = AppThemeList()
    )

    override suspend fun getTheme(id: String): AppTheme? = withContext(defaultDispatcher) {
        readThemes(dataStore.data.first()[SavedThemes]).firstOrNull { it.id == id }
    }

    override suspend fun save(id: String?, name: String, appearance: AppAppearance): AppTheme =
        withContext(defaultDispatcher) {
            val theme = AppTheme(id ?: UUID.randomUUID().toString(), name.trim(), appearance)
            require(theme.name.isNotEmpty())
            dataStore.edit { preferences ->
                val list = readThemes(preferences[SavedThemes]).toMutableList()
                if (id == null) {
                    list.add(theme)
                } else {
                    val index = list.indexOfFirst { it.id == id }
                    check(index >= 0)
                    val previous = list[index]
                    if (previous.appearance != appearance && previous.id == preferences[ActiveTheme] &&
                        previous.appearance == preferences.appearance()
                    ) {
                        preferences.activateTheme(theme)
                    }
                    list[index] = theme
                }
                preferences[SavedThemes] = list.toJson().toString()
            }
            theme
        }

    override suspend fun apply(id: String) {
        withContext(defaultDispatcher) {
            dataStore.edit { preferences ->
                val theme =
                    readThemes(preferences[SavedThemes]).firstOrNull { it.id == id } ?: return@edit
                if (preferences[ActiveTheme] == id && theme.appearance == preferences.appearance()) return@edit
                preferences.activateTheme(theme)
            }
        }
    }

    override suspend fun reorder(ids: List<String>) {
        withContext(defaultDispatcher) {
            dataStore.edit { preferences ->
                val themes = readThemes(preferences[SavedThemes])
                val remaining = themes.associateBy(AppTheme::id).toMutableMap()
                val ordered = ids.mapNotNull(remaining::remove).iterator()
                val updated = themes.map { if (it.id in remaining) it else ordered.next() }
                if (updated != themes) preferences[SavedThemes] = updated.toJson().toString()
            }
        }
    }

    override suspend fun delete(id: String) {
        withContext(defaultDispatcher) {
            dataStore.edit { preferences ->
                val remaining = readThemes(preferences[SavedThemes]).filterNot { it.id == id }
                preferences[SavedThemes] = remaining.toJson().toString()
                if (preferences[ActiveTheme] == id) preferences.remove(ActiveTheme)
            }
        }
    }

    override suspend fun export(id: String, uri: String): SaveResult =
        fileController.writeBytes(uri) { output ->
            output.use {
                val theme = checkNotNull(getTheme(id))
                it.writeBytes(encode(theme.name, theme.appearance))
            }
        }

    override suspend fun share(id: String) {
        val theme = checkNotNull(getTheme(id))
        val uri = shareProvider.cacheDataOrThrow(
            filename = theme.fileName,
            writeData = { it.writeBytes(encode(theme.name, theme.appearance)) }
        ).toUri()
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(theme.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, context.getString(R.string.share)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(
                Intent.EXTRA_EXCLUDE_COMPONENTS,
                arrayOf(ComponentName(context, AppActivityClass))
            )
        }
        context.startActivity(chooser)
    }

    private fun encode(name: String, appearance: AppAppearance): ByteArray {
        val font = appearance.font
        val portableAppearance = if (font is DomainFontFamily.Custom) {
            appearance.copy(font = DomainFontFamily.System)
        } else appearance
        val file = JSONObject()
            .put("version", FormatVersion)
            .put("name", name)
            .put("appearance", AppearanceKeys.toJson(portableAppearance, jsonParser))
        if (font is DomainFontFamily.Custom) file.put("fontName", font.name)
        return file.toString().encodeToByteArray()
    }

    override suspend fun importAndApply(uri: String) {
        withContext(ioDispatcher) {
            val input = checkNotNull(context.contentResolver.openInputStream(uri.toUri()))
            val json = input.source().buffer().use {
                require(!it.request(MaxFileSize + 1L))
                JSONObject(it.readUtf8())
            }
            require(json.getInt("version") == FormatVersion)
            val name = json.getString("name").trim()
            require(name.isNotEmpty())
            val appearance = AppearanceKeys.fromJson(json.getJSONObject("appearance"), jsonParser)
            appearance.selectedEmoji.takeUnless { it == -1 }?.let {
                context.initEmoji()
                require(it in Emoji.allIcons.indices)
            }
            val fontName = json.optString("fontName").takeIf { it.isNotBlank() }
            val font = when {
                fontName != null -> dataStore.data.first()
                    .toSettingsState(SettingsState.Default, jsonParser)
                    .customFonts.firstOrNull { it.name == fontName } ?: DomainFontFamily.System

                appearance.font is DomainFontFamily.Custom -> DomainFontFamily.System
                else -> appearance.font
            }
            val theme = AppTheme(UUID.randomUUID().toString(), name, appearance.copy(font = font))
            dataStore.edit { preferences ->
                val list = readThemes(preferences[SavedThemes]) + theme
                preferences[SavedThemes] = list.toJson().toString()
                preferences.activateTheme(theme)
            }
        }
    }

    private fun MutablePreferences.activateTheme(theme: AppTheme) {
        appBackgroundPreferences.cancelPendingPhoto()
        AppearanceKeys.write(this, theme.appearance, jsonParser)
        this[ActiveTheme] = theme.id
    }

    private fun readThemes(stored: String?): List<AppTheme> {
        if (stored == null) return emptyList()
        val array = JSONArray(stored)
        return List(array.length()) { index ->
            val json = array.getJSONObject(index)
            AppTheme(
                id = json.getString("id"),
                name = json.getString("name"),
                appearance = AppearanceKeys.fromJson(json.getJSONObject("appearance"), jsonParser)
            )
        }
    }

    private fun List<AppTheme>.toJson() = JSONArray().also { json ->
        forEach { json.put(it.toJson()) }
    }

    private fun AppTheme.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("appearance", AppearanceKeys.toJson(appearance, jsonParser))

    private fun List<AppTheme>.selectedTheme(preferences: Preferences): AppTheme? =
        firstOrNull { it.id == preferences[ActiveTheme] }
            ?.takeIf { it.appearance == preferences.appearance() }

    private fun Preferences.appearance(): AppAppearance =
        AppAppearance.from(toSettingsState(SettingsState.Default, jsonParser))

    private companion object {
        val SavedThemes = stringPreferencesKey("APP_THEMES")
        val ActiveTheme = stringPreferencesKey("ACTIVE_APP_THEME")
        const val FormatVersion = 1
        const val MaxFileSize = 24 * 1024 * 1024
    }
}
