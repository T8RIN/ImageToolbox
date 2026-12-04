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
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.t8rin.imagetoolbox.core.domain.model.GradientFill
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.GradientType
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPhotoImporter
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPreferences
import dagger.Lazy
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okio.ByteString.Companion.toByteString
import javax.inject.Inject

private const val WEBP_DATA_URI_PREFIX = "data:image/webp;base64,"

internal class AppBackgroundPreferencesImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val photoImporter: Lazy<AppBackgroundPhotoImporter>
) : AppBackgroundPreferences {
    private val pendingPhoto = MutableStateFlow<Job?>(null)
    override val isImportingPhoto = pendingPhoto.map { it != null }

    override suspend fun setPhoto(uri: String): Unit = coroutineScope {
        val job = launch(start = CoroutineStart.LAZY) {
            val photo = photoImporter.get().importPhoto(uri) ?: return@launch
            dataStore.edit {
                this@launch.ensureActive()
                it.setAppBackgroundPhoto(photo)
            }
        }
        pendingPhoto.getAndUpdate { job }?.cancel()
        try {
            job.join()
        } finally {
            pendingPhoto.compareAndSet(job, null)
        }
    }

    override suspend fun update(transform: (AppBackground) -> AppBackground) {
        cancelPendingPhoto()
        dataStore.edit { it.updateAppBackground(SettingsState.Default.appBackground, transform) }
    }

    override suspend fun setTransparency(value: Float) {
        dataStore.edit {
            it[APP_BACKGROUND_TRANSPARENCY] =
                value.toTransparency(SettingsState.Default.appBackground)
        }
    }

    override suspend fun setBlurRadius(value: Int) {
        dataStore.edit {
            it[APP_BACKGROUND_BLUR_RADIUS] = value.coerceIn(AppBackground.BlurRadiusRange)
        }
    }

    override suspend fun setUseBackgroundColors(value: Boolean) {
        dataStore.edit {
            it[APP_BACKGROUND_USE_COLORS] = value
            it.applyAppBackgroundColors()
        }
    }

    override fun cancelPendingPhoto() {
        pendingPhoto.getAndUpdate { null }?.cancel()
    }
}

internal fun Preferences.toAppBackground(default: AppBackground): AppBackground {
    val mode = AppBackground.Mode.entries.firstOrNull { it.name == this[APP_BACKGROUND_MODE] }
    val customPhoto = this[APP_BACKGROUND_PHOTO_DATA]?.takeIf {
        it.startsWith(WEBP_DATA_URI_PREFIX) && it.length > WEBP_DATA_URI_PREFIX.length
    }
    val photo = AppBackground.Photo.entries.firstOrNull { it.name == this[APP_BACKGROUND_PHOTO] }
        ?.takeUnless { it == AppBackground.Photo.Custom && customPhoto == null }

    return AppBackground(
        isEnabled = this[APP_BACKGROUND_ENABLED] ?: default.isEnabled,
        mode = mode ?: default.mode,
        gradient = this[APP_BACKGROUND_GRADIENT]?.toGradientFill() ?: default.gradient,
        photo = photo ?: default.photo,
        customPhoto = customPhoto,
        transparency = this[APP_BACKGROUND_TRANSPARENCY].toTransparency(default),
        blurRadius = this[APP_BACKGROUND_BLUR_RADIUS]?.coerceIn(AppBackground.BlurRadiusRange)
            ?: default.blurRadius,
        useBackgroundColors = this[APP_BACKGROUND_USE_COLORS] ?: default.useBackgroundColors
    )
}

internal fun MutablePreferences.updateAppBackground(
    default: AppBackground,
    transform: (AppBackground) -> AppBackground
) {
    val value = transform(toAppBackground(default))
    this[APP_BACKGROUND_ENABLED] = value.isEnabled
    this[APP_BACKGROUND_MODE] = value.mode.name
    this[APP_BACKGROUND_GRADIENT] = with(value.gradient) {
        "$type,$angle,$centerX,$centerY,$radius,${palette.toSerializedString()}"
    }
    this[APP_BACKGROUND_PHOTO] = value.photo.name
    val customPhoto = value.customPhoto
    if (customPhoto == null) {
        remove(APP_BACKGROUND_PHOTO_DATA)
    } else {
        this[APP_BACKGROUND_PHOTO_DATA] = customPhoto
    }
    this[APP_BACKGROUND_TRANSPARENCY] = value.transparency.toTransparency(default)
    this[APP_BACKGROUND_BLUR_RADIUS] = value.blurRadius.coerceIn(AppBackground.BlurRadiusRange)
    this[APP_BACKGROUND_USE_COLORS] = value.useBackgroundColors
    applyAppBackgroundColors()
}

internal fun MutablePreferences.setDynamicColors(enabled: Boolean) {
    this[DYNAMIC_COLORS] = enabled
    if (enabled) {
        this[ALLOW_IMAGE_MONET] = false
        this[APP_BACKGROUND_USE_COLORS] = false
    }
}

private fun MutablePreferences.applyAppBackgroundColors() {
    if (this[APP_BACKGROUND_ENABLED] == true && this[APP_BACKGROUND_USE_COLORS] == true) {
        this[DYNAMIC_COLORS] = false
    }
}

internal fun ByteArray.toAppBackgroundPhotoData(): String {
    require(isNotEmpty())
    return WEBP_DATA_URI_PREFIX + toByteString().base64()
}

internal fun MutablePreferences.setAppBackgroundPhoto(photo: String) {
    this[APP_BACKGROUND_PHOTO_DATA] = photo
    this[APP_BACKGROUND_PHOTO] = AppBackground.Photo.Custom.name
    this[APP_BACKGROUND_ENABLED] = true
    this[APP_BACKGROUND_MODE] = AppBackground.Mode.Photo.name
    applyAppBackgroundColors()
}

private fun Float?.toTransparency(default: AppBackground): Float =
    this?.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: default.transparency

private fun String.toGradientFill(): GradientFill? {
    val parts = split(',', limit = 6)
    if (parts.size != 6) return null

    return GradientFill(
        type = GradientType.entries.firstOrNull { it.name == parts[0] } ?: return null,
        angle = parts[1].toFloatOrNull()?.takeIf { it in 0f..360f } ?: return null,
        centerX = parts[2].toFloatOrNull()?.takeIf { it in 0f..1f } ?: return null,
        centerY = parts[3].toFloatOrNull()?.takeIf { it in 0f..1f } ?: return null,
        radius = parts[4].toFloatOrNull()?.takeIf { it in 0.05f..2f } ?: return null,
        palette = GradientPalette.fromSerializedString(parts[5]) ?: return null
    )
}