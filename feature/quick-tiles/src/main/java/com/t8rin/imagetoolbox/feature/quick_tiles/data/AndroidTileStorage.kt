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

package com.t8rin.imagetoolbox.feature.quick_tiles.data

import android.content.Context
import androidx.core.content.edit
import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.TileStorage
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileAddResult
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileConfig
import com.t8rin.imagetoolbox.feature.quick_tiles.tiles.tileServices
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal class AndroidTileStorage @Inject constructor(
    @ApplicationContext context: Context,
    private val jsonParser: JsonParser
) : TileStorage {

    private val preferences = context.getSharedPreferences("quick_tiles", Context.MODE_PRIVATE)

    private val items = MutableList<TileConfig?>(tileServices.size) { index ->
        preferences.getString(index.toString(), null)?.let { json ->
            jsonParser.fromJson(
                json = json,
                type = TileConfig::class.java
            )
        }
    }

    private var request: Pair<Int, TileConfig>? = null

    override val isRequesting: Boolean get() = request != null

    override fun get(index: Int): TileConfig? = items[index]

    override fun reserve(config: TileConfig): Int? {
        if (isRequesting) return null

        // Only one unpinned tile should be visible in the system editor.
        val index = items.indexOfFirst { it?.added == false }.takeIf { it >= 0 }
            ?: items.indexOf(null).takeIf { it >= 0 }
            ?: return null

        request = index to config
        update(
            index = index,
            config = config
        )
        return index
    }

    override fun finish(
        index: Int,
        config: TileConfig,
        result: TileAddResult
    ): TileAddResult {
        if (request?.second !== config) return TileAddResult.Cancelled
        request = null

        // onTileAdded can arrive before the result of requestAddTileService.
        if (items[index]?.added == true) return TileAddResult.Added
        when (result) {
            TileAddResult.Added -> added(index)
            TileAddResult.Failed -> remove(index)
            else -> Unit
        }
        return result
    }

    override fun added(index: Int) {
        val config = items[index] ?: return
        if (!config.added) {
            update(
                index = index,
                config = config.copy(added = true)
            )
        }
    }

    override fun remove(index: Int) {
        if (request?.first == index) request = null
        update(
            index = index,
            config = null
        )
    }

    private fun update(
        index: Int,
        config: TileConfig?
    ) {
        items[index] = config
        val json = config?.let {
            jsonParser.toJson(
                obj = it,
                type = TileConfig::class.java
            )
        }
        preferences.edit {
            putString(index.toString(), json)
        }
    }

}