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

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppAppearance
import org.json.JSONObject

internal object AppearanceKeys {
    private val booleans = listOf(
        DYNAMIC_COLORS,
        AMOLED_MODE,
        AMOLED_MODE_EXTENDED,
        INVERT_THEME,
        USE_EMOJI_AS_PRIMARY_COLOR,
        USE_RANDOM_EMOJIS,
        USE_ANIMATED_EMOJIS,
        USE_THEMED_APP_ICON,
        APP_BACKGROUND_ENABLED,
        APP_BACKGROUND_USE_COLORS,
        DRAW_CONTAINER_SHADOWS,
        DRAW_APPBAR_SHADOWS,
        DRAW_BUTTON_SHADOWS,
        DRAW_FAB_SHADOWS,
        DRAW_SWITCH_SHADOWS,
        DRAW_SLIDER_SHADOWS
    )
    private val ints = listOf(
        NIGHT_MODE, THEME_STYLE, COLOR_BLIND_TYPE, ICON_SHAPE, SELECTED_EMOJI_INDEX,
        APP_BACKGROUND_BLUR_RADIUS, SWITCH_TYPE, SLIDER_TYPE
    )
    private val floats = listOf(BORDER_WIDTH, FONT_SCALE, APP_BACKGROUND_TRANSPARENCY)
    private val strings = listOf(
        APP_COLOR_TUPLE, APP_BACKGROUND_MODE, APP_BACKGROUND_GRADIENT,
        APP_BACKGROUND_PHOTO, APP_BACKGROUND_PHOTO_DATA, SELECTED_FONT, SHAPES_TYPE, APP_ICON
    )

    fun write(
        preferences: MutablePreferences,
        appearance: AppAppearance,
        jsonParser: JsonParser
    ) = with(appearance) {
        preferences[NIGHT_MODE] = nightMode.ordinal
        preferences[DYNAMIC_COLORS] = isDynamicColors
        preferences[AMOLED_MODE] = isAmoledMode
        preferences[AMOLED_MODE_EXTENDED] = isAmoledModeExtended
        preferences[APP_COLOR_TUPLE] = appColorTuple
        preferences[THEME_CONTRAST_LEVEL] = themeContrastLevel
        preferences[THEME_STYLE] = themeStyle
        preferences[COLOR_BLIND_TYPE] = colorBlindType ?: -1
        preferences[INVERT_THEME] = isInvertThemeColors
        preferences[USE_EMOJI_AS_PRIMARY_COLOR] = useEmojiAsPrimaryColor
        preferences[SELECTED_EMOJI_INDEX] = selectedEmoji
        preferences[USE_RANDOM_EMOJIS] = useRandomEmojis
        preferences[USE_ANIMATED_EMOJIS] = useAnimatedEmojis
        preferences[SELECTED_FONT] = font.asString()
        preferences[FONT_SCALE] = fontScale ?: 0f
        preferences[BORDER_WIDTH] = borderWidth
        preferences.setOrRemove(ICON_SHAPE, iconShape)
        preferences[APP_ICON] = appIcon.name
        preferences[USE_THEMED_APP_ICON] = useThemedAppIcon
        preferences[SWITCH_TYPE] = switchType.ordinal
        preferences[SLIDER_TYPE] = sliderType.ordinal
        preferences[DRAW_CONTAINER_SHADOWS] = drawContainerShadows
        preferences[DRAW_APPBAR_SHADOWS] = drawAppBarShadows
        preferences[DRAW_BUTTON_SHADOWS] = drawButtonShadows
        preferences[DRAW_FAB_SHADOWS] = drawFabShadows
        preferences[DRAW_SWITCH_SHADOWS] = drawSwitchShadows
        preferences[DRAW_SLIDER_SHADOWS] = drawSliderShadows
        preferences.updateAppBackground(SettingsState.Default.appBackground) { appBackground }
        preferences.setOrRemove(SHAPES_TYPE, jsonParser.toJson(shape, ShapeType::class.java))
    }

    fun toJson(appearance: AppAppearance, jsonParser: JsonParser): JSONObject {
        val preferences = mutablePreferencesOf()
        write(preferences, appearance, jsonParser)
        return JSONObject().apply {
            preferences.asMap().forEach { [key, value] -> put(key.name, value) }
        }
    }

    fun fromJson(json: JSONObject, jsonParser: JsonParser): AppAppearance =
        AppAppearance.from(readPreferences(json).toSettingsState(SettingsState.Default, jsonParser))

    private fun readPreferences(json: JSONObject): Preferences = mutablePreferencesOf().apply {
        read(json, booleans) { json.get(it) as Boolean }
        read(json, ints) { name ->
            val number = json.get(name) as Number
            number.toInt().also { require(it.toDouble() == number.toDouble()) }
        }
        read(json, floats) {
            (json.get(it) as Number).toFloat().also { value -> require(value.isFinite()) }
        }
        read(json, strings) { json.get(it) as String }
        read(json, listOf(THEME_CONTRAST_LEVEL)) {
            (json.get(it) as Number).toDouble().also { value -> require(value.isFinite()) }
        }
    }.toPreferences()

    private fun <T> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private fun <T> MutablePreferences.read(
        json: JSONObject,
        keys: List<Preferences.Key<T>>,
        readValue: (String) -> T
    ) {
        keys.forEach { key ->
            if (json.has(key.name)) this[key] = readValue(key.name)
        }
    }
}
