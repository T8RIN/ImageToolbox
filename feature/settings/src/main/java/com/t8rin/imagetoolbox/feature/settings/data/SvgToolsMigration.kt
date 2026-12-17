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

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.settings.data.keys.GROUPED_SCREEN_ORDER
import com.t8rin.imagetoolbox.feature.settings.data.keys.toScreenOrder
import javax.inject.Inject

internal class SvgToolsMigration @Inject constructor() : DataMigration<Preferences> {

    private val options = Screen.SvgTools.options.map { it.id }

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val order = currentData[GROUPED_SCREEN_ORDER].toScreenOrder()
        return order.any { it in options } ||
                (Screen.SvgTools.id !in order && Screen.ArchiveTools().id in order)
    }

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply {
            val order = this[GROUPED_SCREEN_ORDER].toScreenOrder().toMutableList()
            order.removeAll(options)
            val index = order.indexOf(Screen.ArchiveTools().id)
            if (index >= 0 && Screen.SvgTools.id !in order) {
                order.add(index, Screen.SvgTools.id)
            }
            this[GROUPED_SCREEN_ORDER] = order.joinToString("/")
        }

    override suspend fun cleanUp() = Unit
}