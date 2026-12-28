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

package com.t8rin.imagetoolbox.app.presentation.components.functions

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.os.Build
import androidx.core.content.getSystemService
import com.t8rin.imagetoolbox.app.presentation.AppActivity
import com.t8rin.imagetoolbox.app.presentation.components.ImageToolboxApplication
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.logger.makeLog
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val SettingsState.launcherAlias: String
    get() = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        useThemedAppIcon && appIcon != AppIcon.Default
    ) "themed.${appIcon.name}" else appIcon.name

internal fun ImageToolboxApplication.observeAppIcon() {
    appScope.launch {
        settingsProvider.settingsState
            .map { it.launcherAlias }
            .distinctUntilChanged()
            .collect { icon ->
                runCatching {
                    updateAppIcon(icon)
                }.onFailure { error ->
                    error.makeLog()
                    AppToastHost.showFailureToast(error)
                    runSuspendCatching {
                        restoreAppIcon(icon)
                    }.onFailure { it.makeLog() }
                }
            }
    }
}

private suspend fun ImageToolboxApplication.restoreAppIcon(failed: String) {
    val active = enabledAppIcons()
    if (active.singleOrNull() == failed) return

    val previous = active.firstOrNull { it != failed } ?: AppIcon.Default.name
    if (active.size != 1) updateAppIcon(previous)
    val settings = settingsProvider.settingsState.value
    if (settings.launcherAlias != failed) return

    val icon = AppIcon.fromName(previous.substringAfterLast('.')) ?: AppIcon.Default
    if (settings.appIcon != icon) settingsProvider.setAppIcon(icon)
    if (icon != AppIcon.Default && settings.useThemedAppIcon != previous.startsWith("themed.")) {
        settingsProvider.toggleUseThemedAppIcon()
    }
}

private fun Context.enabledAppIcons(): List<String> {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setPackage(packageName)
    val prefix = "$packageName.launcher."
    return packageManager.queryIntentActivities(intent, 0).mapNotNull {
        it.activityInfo.name.takeIf { name -> name.startsWith(prefix) }?.removePrefix(prefix)
    }
}

private fun Context.updateAppIcon(icon: String) {
    fun component(item: String) = ComponentName(
        packageName,
        "$packageName.launcher.$item"
    )

    val active = enabledAppIcons()
    if (active.singleOrNull() == icon) {
        updatePinnedShortcuts(component(icon))
        return
    }

    val previous = active - icon
    val previousComponents = previous.map(::component)
    val tasks = getSystemService<ActivityManager>()?.appTasks.orEmpty()
    if (tasks.any { it.taskInfo?.baseIntent?.component in previousComponents }) {
        startActivity(
            Intent(this, AppActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    val changes = mutableListOf<PackageManager.ComponentEnabledSetting>()
    (listOf(icon) + previous).forEach { item ->
        val state = when {
            item == icon && item != AppIcon.Default.name -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            item != icon && item == AppIcon.Default.name -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            else -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            changes += PackageManager.ComponentEnabledSetting(
                component(item),
                state,
                PackageManager.DONT_KILL_APP
            )
        } else {
            packageManager.setComponentEnabledSetting(
                component(item),
                state,
                PackageManager.DONT_KILL_APP
            )
            if (item == icon) updatePinnedShortcuts(component(icon))
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.setComponentEnabledSettings(changes)
        updatePinnedShortcuts(component(icon))
    }
}

internal fun Context.updatePinnedShortcuts(activity: ComponentName) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

    runCatching {
        val manager = getSystemService<ShortcutManager>() ?: return
        val shortcuts = manager.pinnedShortcuts
            .filter { !it.isImmutable && it.activity != activity }
            .map {
                ShortcutInfo.Builder(this, it.id)
                    .setActivity(activity)
                    .build()
            }

        if (shortcuts.isNotEmpty()) check(manager.updateShortcuts(shortcuts))
    }.onFailure { it.makeLog() }
}
