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

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.core.domain.model.SystemBarsVisibility
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppAppearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Type

class AppearanceKeysTest {
    private val jsonParser = object : JsonParser {
        override fun <T> toJson(obj: T, type: Type): String? = null

        override fun <T> fromJson(json: String, type: Type): T? = null
    }

    @Test
    fun savedThemeRestoresTheAppIconByName() {
        val preferences = mutablePreferencesOf()
        val defaults = SettingsState.Default
        val legacy = preferences.toSettingsState(defaults, jsonParser)
        assertEquals(AppIcon.Default, legacy.appIcon)
        assertFalse(legacy.useThemedAppIcon)
        assertTrue(legacy.favoriteAppIcons.isEmpty())

        preferences[APP_ICON] = "unknown"
        assertEquals(
            AppIcon.Default,
            preferences.toSettingsState(defaults, jsonParser).appIcon
        )

        val favorites = setOf(AppIcon.Default.name, AppIcon.Signature.name)
        preferences[FAVORITE_APP_ICONS] = favorites
        AppIcon.entries.forEach { icon ->
            val appearance = AppAppearance.from(
                defaults.copy(
                    appIcon = icon,
                    useThemedAppIcon = true
                )
            )
            AppearanceKeys.write(preferences, appearance, jsonParser)

            assertEquals(icon.name, preferences[APP_ICON])
            val restored = preferences.toSettingsState(defaults, jsonParser)
            assertEquals(icon, restored.appIcon)
            assertTrue(restored.useThemedAppIcon)
            assertEquals(favorites, restored.favoriteAppIcons)
        }
    }

    @Test
    fun applyingThemePreservesOtherPreferences() {
        val existing = mutablePreferencesOf(
            GALLERY_COLUMNS to 7,
            VIBRATION_STRENGTH to 40,
            SYSTEM_BARS_VISIBILITY to 1,
            MAIN_SCREEN_TITLE to "Custom title",
            ALLOW_IMAGE_MONET to false,
            SHOW_TOOLS_HISTORY to true,
            ENABLE_SHEET_GESTURES to false
        )
        val before = existing.asMap().toMap()
        val appearance = AppAppearance.from(SettingsState.Default).copy(
            nightMode = NightMode.Dark,
            borderWidth = 0.8f,
            isDynamicColors = true,
            colorBlindType = 4,
            selectedEmoji = 8,
            useRandomEmojis = true,
            useAnimatedEmojis = false
        )

        AppearanceKeys.write(existing, appearance, jsonParser)

        assertEquals(before, existing.asMap().filterKeys { it in before })
        assertEquals(NightMode.Dark.ordinal, existing[NIGHT_MODE])
        assertEquals(0.8f, existing[BORDER_WIDTH])
        assertEquals(4, existing[COLOR_BLIND_TYPE])
        assertEquals(8, existing[SELECTED_EMOJI_INDEX])
        assertEquals(true, existing[USE_RANDOM_EMOJIS])
        assertEquals(false, existing[USE_ANIMATED_EMOJIS])
    }

    @Test
    fun changingOtherSettingsKeepsTheSameAppearance() {
        val settings = SettingsState.Default

        val changed = settings.copy(
            galleryColumns = 9,
            favoriteAppIcons = setOf(AppIcon.Signature.name),
            hapticsStrength = 30,
            mainScreenTitle = "Another title",
            systemBarsVisibility = SystemBarsVisibility.entries.first { it != settings.systemBarsVisibility },
            showToolsHistory = !settings.showToolsHistory,
            enableSheetGestures = !settings.enableSheetGestures
        )

        assertEquals(AppAppearance.from(settings), AppAppearance.from(changed))
    }

    @Test
    fun applyingThemeUsesItsEmojiAndColorBlindScheme() {
        val settings = SettingsState.Default.copy(
            selectedEmoji = 8,
            useRandomEmojis = true,
            useAnimatedEmojis = true,
            colorBlindType = 4
        )
        val appearance = AppAppearance.from(settings).copy(
            selectedEmoji = -1,
            useRandomEmojis = false,
            useAnimatedEmojis = false,
            colorBlindType = null
        )

        val applied = appearance.applyTo(settings)

        assertEquals(-1, applied.selectedEmoji)
        assertFalse(applied.useRandomEmojis)
        assertFalse(applied.useAnimatedEmojis)
        assertNull(applied.colorBlindType)
        assertEquals(appearance, AppAppearance.from(applied))
    }
}
