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

import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.feature.settings.data.keys.FILENAME_PREFIX
import com.t8rin.imagetoolbox.feature.settings.data.keys.NIGHT_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SAVE_FOLDER_URI
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64

class SettingsBackupTest {

    @get:Rule
    val temporary = TemporaryFolder()

    // 4.2.0 exported the raw Preferences DataStore file with filename, nightMode and saveFolder.
    private val legacyBackup = Base64.getDecoder().decode(
        "ChUKCGZpbGVuYW1lEgkqB2VkaXRlZF8KDwoJbmlnaHRNb2RlEgIYAQokCgpzYXZlRm9sZGVyEhYqFGNvbnRlbnQ6Ly9vbGQtZm9sZGVy"
    )

    @Test
    fun restores420BackupAndResetsTheOldFolderUri() = runBlocking {
        val restored = SettingsBackup.read(legacyBackup.inputStream(), temporary.newFolder())

        assertEquals("edited_", restored[FILENAME_PREFIX])
        assertEquals(NightMode.Dark.ordinal, restored[NIGHT_MODE])
        assertEquals("", restored[SAVE_FOLDER_URI])
    }

    @Test
    fun fullBackupRestoresFilesAndLeavesTheLiveDataStoreToTheSettingsManager() = runBlocking {
        val source = temporary.newFolder()
        SettingsBackup.settingsFile(source).apply {
            parentFile!!.mkdirs()
            writeBytes(legacyBackup)
        }
        val assetPath = "fontPack/manifest.json"
        val manifest = """{"fonts":[]}"""
        File(source, assetPath).apply {
            parentFile!!.mkdirs()
            writeText(manifest)
        }
        val destination = temporary.newFolder()
        val liveSettings = SettingsBackup.settingsFile(destination).apply {
            parentFile!!.mkdirs()
            writeBytes(byteArrayOf())
        }
        val staged = temporary.newFolder()
        val backup = ByteArrayOutputStream()

        SettingsBackup.write(source, backup, fullBackup = true)
        val restored = SettingsBackup.read(backup.toByteArray().inputStream(), staged)
        SettingsBackup.restoreFiles(staged, destination)

        assertEquals(manifest, File(destination, assetPath).readText())
        assertArrayEquals(byteArrayOf(), liveSettings.readBytes())
        assertEquals("edited_", restored[FILENAME_PREFIX])
        assertEquals("", restored[SAVE_FOLDER_URI])
    }
}