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

@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")

package com.t8rin.imagetoolbox.instrumentation

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.data.testJsonParser
import com.t8rin.imagetoolbox.feature.quick_tiles.data.AndroidTileStorage
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.TileStorage
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileAddResult
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileConfig
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileSource
import com.t8rin.imagetoolbox.feature.quick_tiles.tiles.tileServices
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AndroidTileStorageTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences = context.getSharedPreferences(
        "android_tile_storage_test",
        Context.MODE_PRIVATE
    )
    private val isolatedContext = object : ContextWrapper(context) {
        override fun getSharedPreferences(
            name: String,
            mode: Int
        ): SharedPreferences = preferences
    }

    private val first = TileConfig(
        screenId = 5,
        label = "Crop",
        iconId = 14,
        source = TileSource.Screenshot
    )
    private val second = TileConfig(
        screenId = 27,
        label = "QR • Буфер",
        iconId = 27,
        source = TileSource.Clipboard
    )

    @Before
    @After
    fun clearPreferences() {
        preferences.edit { clear() }
    }

    private fun restore(): TileStorage = AndroidTileStorage(
        context = isolatedContext,
        jsonParser = testJsonParser()
    )

    @Test
    fun removingOneTileOnlyReleasesItsOwnSlot() {
        val storage = restore()
        repeat(tileServices.size) { index ->
            val config = first.copy(screenId = index)
            assertEquals(index, storage.reserve(config = config))
            storage.finish(
                index = index,
                config = config,
                result = TileAddResult.Added
            )
        }
        assertNull(storage.reserve(config = second))

        storage.remove(3)
        val restored = restore()
        assertEquals(3, restored.reserve(config = second))
        restored.finish(
            index = 3,
            config = second,
            result = TileAddResult.Added
        )
        assertEquals(second.copy(added = true), restore()[3])
        assertEquals(
            first.copy(
                screenId = 4,
                added = true
            ),
            restore()[4]
        )
        assertNull(restored.reserve(config = first))
    }

    @Test
    fun requestingAgainReusesTheUnpinnedTileEvenAfterRestart() {
        val storage = restore()
        storage.reserve(config = first)
        storage.finish(
            index = 0,
            config = first,
            result = TileAddResult.Added
        )
        storage.reserve(config = second)
        storage.finish(
            index = 1,
            config = second,
            result = TileAddResult.Cancelled
        )
        storage.remove(0)

        val restored = restore()
        assertEquals(1, restored.reserve(config = first))
        restored.finish(
            index = 1,
            config = first,
            result = TileAddResult.Manual
        )
        assertNull(restored[0])
        assertEquals(first, restored[1])
        restored.added(index = 1)
        assertEquals(0, restore().reserve(config = second))
        assertEquals(first.copy(added = true), restore()[1])
    }

    @Test
    fun aSecondRequestCannotReplaceAnOpenDialog() {
        val storage = restore()
        storage.reserve(config = first)
        assertTrue(storage.isRequesting)
        assertNull(storage.reserve(config = second))
        assertEquals(first, storage[0])
        storage.finish(
            index = 0,
            config = first,
            result = TileAddResult.Failed
        )
        assertFalse(storage.isRequesting)
        assertNull(restore()[0])
        assertEquals(0, storage.reserve(config = second))
    }

    @Test
    fun tileAddedTakesPriorityOverALateRequestResult() {
        val storage = restore()
        storage.reserve(config = first)
        storage.added(index = 0)
        val result = storage.finish(
            index = 0,
            config = first,
            result = TileAddResult.Cancelled
        )
        assertEquals(TileAddResult.Added, result)
        assertEquals(1, storage.reserve(config = second))
        assertEquals(first.copy(added = true), restore()[0])
    }

    @Test
    fun staleResultDoesNotPinOrRemoveAReplacement() {
        val storage = restore()
        storage.reserve(config = first)
        storage.added(index = 0)
        storage.remove(0)
        val replacement = first.copy()
        assertEquals(0, storage.reserve(config = replacement))
        storage.finish(
            index = 0,
            config = first,
            result = TileAddResult.Failed
        )
        assertTrue(storage.isRequesting)
        assertEquals(replacement, storage[0])
        storage.finish(
            index = 0,
            config = replacement,
            result = TileAddResult.Added
        )
        assertEquals(replacement.copy(added = true), restore()[0])
    }

    @Test
    fun defaultLabelAndIconIdSurviveRestart() {
        val storage = restore()
        val config = TileConfig(
            screenId = 12,
            label = "",
            iconId = 5,
            source = TileSource.Tool
        )
        storage.reserve(config = config)
        storage.finish(
            index = 0,
            config = config,
            result = TileAddResult.Manual
        )
        assertEquals(config, restore()[0])
    }

}