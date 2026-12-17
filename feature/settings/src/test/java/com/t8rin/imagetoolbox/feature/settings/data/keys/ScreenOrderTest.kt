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
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.settings.data.SvgToolsMigration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenOrderTest {

    private val migration = SvgToolsMigration()

    @Test
    fun svgToolsUsesItsDefaultPositionAndPreservesCustomOrder() = runBlocking {
        val preferences = mutablePreferencesOf(
            SCREEN_ORDER to "7/89/4/24/5",
            GROUPED_SCREEN_ORDER to "24/6/89/36/22/2"
        )

        assertTrue(migration.shouldMigrate(preferences))
        val migrated = migration.migrate(preferences)

        assertEquals(preferences[SCREEN_ORDER], migrated[SCREEN_ORDER])
        assertEquals("6/36/91/22/2", migrated[GROUPED_SCREEN_ORDER])
        assertFalse(migration.shouldMigrate(migrated))
    }

    @Test
    fun savedToolsGroupGetsSvgToolsEvenIfOtherGroupsWereNeverReordered() = runBlocking {
        val tools = Screen.typedEntries.first { Screen.SvgTools in it.entries }.entries
        val preferences = mutablePreferencesOf(
            GROUPED_SCREEN_ORDER to (tools - Screen.SvgTools).joinToString("/") { it.id.toString() }
        )

        assertTrue(migration.shouldMigrate(preferences))
        val migrated = migration.migrate(preferences)

        assertEquals(tools.map { it.id }, migrated[GROUPED_SCREEN_ORDER].toScreenOrder())
        assertFalse(migration.shouldMigrate(migrated))
    }

    @Test
    fun existingSvgToolsKeepsItsPosition() = runBlocking {
        val preferences = mutablePreferencesOf(GROUPED_SCREEN_ORDER to "91/24/36/22/89")

        val migrated = migration.migrate(preferences)

        assertEquals("91/36/22", migrated[GROUPED_SCREEN_ORDER])
        assertFalse(migration.shouldMigrate(migrated))
    }

    @Test
    fun ungroupedOrderDoesNotRequireMigration() = runBlocking {
        val preferences = mutablePreferencesOf(SCREEN_ORDER to "7/89/4/24/5")

        assertFalse(migration.shouldMigrate(preferences))
    }
}