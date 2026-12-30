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

import android.app.PendingIntent
import android.content.Intent
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat

sealed class QuickTile(
    private val tileAction: TileAction
) : TileService() {

    override fun onClick() {
        super.onClick()
        launchTile(
            intent = tileAction.toIntent(this),
            requestCode = 0
        )
    }

    internal companion object {
        fun TileService.launchTile(
            intent: Intent,
            requestCode: Int
        ) {
            runCatching {
                TileServiceCompat.startActivityAndCollapse(
                    this,
                    PendingIntentActivityWrapper(
                        applicationContext,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT,
                        false
                    )
                )
            }
        }
    }
}
