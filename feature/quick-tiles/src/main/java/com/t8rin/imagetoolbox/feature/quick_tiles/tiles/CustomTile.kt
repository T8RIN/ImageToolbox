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

package com.t8rin.imagetoolbox.feature.quick_tiles.tiles

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.MainThread
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.getSystemService
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.image_vector.toImageBitmap
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.quick_tiles.di.QuickTileEntryPoint
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileAddResult
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileConfig
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileSource
import com.t8rin.imagetoolbox.feature.quick_tiles.tiles.QuickTile.Companion.launchTile

internal val tileServices = listOf(
    CustomTile1::class.java,
    CustomTile2::class.java,
    CustomTile3::class.java,
    CustomTile4::class.java,
    CustomTile5::class.java,
    CustomTile6::class.java,
    CustomTile7::class.java,
    CustomTile8::class.java,
    CustomTile9::class.java,
    CustomTile10::class.java,
    CustomTile11::class.java,
    CustomTile12::class.java
)

private fun Context.setTileEnabled(
    component: ComponentName,
    enabled: Boolean
) = runCatching {
    packageManager.setComponentEnabledSetting(
        component,
        if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
        PackageManager.DONT_KILL_APP
    )
}

@MainThread
fun Context.addQuickTile(
    screen: Screen,
    label: String,
    iconId: Int,
    source: TileSource,
    onResult: (TileAddResult) -> Unit
) {
    val storage = entryPoint<QuickTileEntryPoint>().tileStorage
    if (storage.isRequesting || source !in screen.tileSources()) {
        return onResult(TileAddResult.Failed)
    }
    val config = TileConfig(
        screenId = screen.id,
        label = label.trim(),
        iconId = iconId,
        source = source
    )
    val index = storage.reserve(config) ?: return onResult(TileAddResult.Full)
    val component = ComponentName(this, tileServices[index])

    fun finish(result: TileAddResult) {
        onResult(
            storage.finish(
                index = index,
                config = config,
                result = result
            )
        )
    }

    setTileEnabled(
        component = component,
        enabled = true
    ).onFailure {
        return finish(TileAddResult.Failed)
    }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return finish(TileAddResult.Manual)
    }

    val manager = getSystemService<StatusBarManager>() ?: return finish(TileAddResult.Manual)
    runCatching {
        manager.requestAddTileService(
            component,
            config.label.ifEmpty { getString(screen.title) },
            tileIcon(config),
            mainExecutor
        ) { result ->
            finish(
                when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED,
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> TileAddResult.Added

                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> TileAddResult.Cancelled
                    else -> TileAddResult.Manual
                }
            )
        }
    }.onFailure { finish(TileAddResult.Manual) }
}

private fun Context.tileIcon(config: TileConfig): Icon {
    val icon = Screen.entries.find { it.id == config.iconId }?.icon
        ?: Screen.entries.find { it.id == config.screenId }?.icon
        ?: return Icon.createWithResource(this, R.drawable.ic_launcher_monochrome_24)

    val bitmap = icon.toImageBitmap(
        context = this,
        width = 96,
        height = 96,
        tint = Color.White
    ).asAndroidBitmap()

    return Icon.createWithBitmap(bitmap)
}

internal sealed class CustomTile : TileService() {

    private val index = tileServices.indexOf(javaClass)
    private val storage by lazy { entryPoint<QuickTileEntryPoint>().tileStorage }

    override fun onTileAdded() {
        super.onTileAdded()
        storage.added(index)
    }

    override fun onTileRemoved() {
        storage.remove(index)
        setTileEnabled(
            component = ComponentName(this, javaClass),
            enabled = false
        )
        super.onTileRemoved()
    }

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val config = storage[index]
        val screen = Screen.entries.find { it.id == config?.screenId }
        if (config == null || screen == null) {
            tile.state = Tile.STATE_UNAVAILABLE
        } else {
            tile.label = config.label.ifEmpty { getString(screen.title) }
            tile.icon = tileIcon(config)
            tile.state = Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val config = storage[index] ?: return
        val screen = Screen.entries.find { it.id == config.screenId } ?: return
        val action = when (config.source) {
            TileSource.Tool -> TileAction.OpenScreen(screen)
            TileSource.Screenshot -> TileAction.ScreenshotAndOpenScreen(screen)
            TileSource.Clipboard -> TileAction.Clipboard(screen)
        }
        val launch = {
            launchTile(
                intent = action.toIntent(this).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                requestCode = index + 1
            )
        }
        if (isLocked) unlockAndRun(launch) else launch()
    }

}

internal class CustomTile1 : CustomTile()
internal class CustomTile2 : CustomTile()
internal class CustomTile3 : CustomTile()
internal class CustomTile4 : CustomTile()
internal class CustomTile5 : CustomTile()
internal class CustomTile6 : CustomTile()
internal class CustomTile7 : CustomTile()
internal class CustomTile8 : CustomTile()
internal class CustomTile9 : CustomTile()
internal class CustomTile10 : CustomTile()
internal class CustomTile11 : CustomTile()
internal class CustomTile12 : CustomTile()